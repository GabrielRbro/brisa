package com.gabrielrbro.brisa.atualizacao

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.provider.Settings
import android.util.Log
import com.gabrielrbro.brisa.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class Versao(val numero: Int, val nome: String, val notas: String, val apk: String, val sha256: String)

sealed interface SituacaoAtualizacao {
    data object Parada : SituacaoAtualizacao
    data object Procurando : SituacaoAtualizacao
    data object EmDia : SituacaoAtualizacao
    data class Disponivel(val versao: Versao) : SituacaoAtualizacao
    data class Baixando(val versao: Versao, val progresso: Float) : SituacaoAtualizacao
    data class Instalando(val versao: Versao) : SituacaoAtualizacao
    data class Erro(val mensagem: String, val versao: Versao?) : SituacaoAtualizacao
}

/** Lê o JSON de uma release do GitHub. Devolve null se ela não tiver um APK utilizável. */
fun lerRelease(json: String): Versao? {
    val r = JSONObject(json)
    val tag = r.getString("tag_name")
    val numero = tag.substringAfterLast('.').toIntOrNull() ?: return null
    val arquivos = r.getJSONArray("assets")
    for (i in 0 until arquivos.length()) {
        val a = arquivos.getJSONObject(i)
        val digest = a.optString("digest")
        if (a.getString("name").endsWith(".apk") && digest.startsWith("sha256:")) {
            return Versao(
                numero = numero,
                nome = tag.removePrefix("v"),
                notas = r.optString("body").trim(),
                apk = a.getString("browser_download_url"),
                sha256 = digest.removePrefix("sha256:"),
            )
        }
    }
    return null
}

/** Procura versões novas nas releases do GitHub, baixa, confere e entrega ao instalador do Android. */
object Atualizador {
    private const val API = "https://api.github.com/repos/${BuildConfig.REPOSITORIO}/releases/latest"
    private const val DE_NOVO_APOS_MS = 60 * 60 * 1000L

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _situacao = MutableStateFlow<SituacaoAtualizacao>(SituacaoAtualizacao.Parada)
    val situacao: StateFlow<SituacaoAtualizacao> = _situacao.asStateFlow()
    private var ultimaBusca = 0L

    /** Ao abrir o app procura em silêncio; pelo botão, conta também o que deu errado. */
    fun procurar(pedidoPeloUsuario: Boolean) {
        val agora = System.currentTimeMillis()
        if (!pedidoPeloUsuario && agora - ultimaBusca < DE_NOVO_APOS_MS) return
        when (_situacao.value) {
            is SituacaoAtualizacao.Procurando,
            is SituacaoAtualizacao.Baixando,
            is SituacaoAtualizacao.Instalando -> return
            else -> Unit
        }
        ultimaBusca = agora
        _situacao.value = SituacaoAtualizacao.Procurando
        escopo.launch {
            _situacao.value = try {
                val versao = lerRelease(baixarTexto(API))
                if (versao != null && versao.numero > BuildConfig.VERSION_CODE) {
                    SituacaoAtualizacao.Disponivel(versao)
                } else {
                    SituacaoAtualizacao.EmDia
                }
            } catch (e: Exception) {
                Log.w("Brisa", "Falha ao procurar atualização", e)
                if (pedidoPeloUsuario) {
                    SituacaoAtualizacao.Erro("Não consegui falar com o GitHub. Confira a internet e tente de novo.", null)
                } else {
                    ultimaBusca = 0
                    SituacaoAtualizacao.Parada
                }
            }
        }
    }

    fun podeInstalar(contexto: Context): Boolean = contexto.packageManager.canRequestPackageInstalls()

    fun abrirPermissao(contexto: Context) {
        contexto.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${contexto.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun instalar(contexto: Context, versao: Versao) {
        val app = contexto.applicationContext
        _situacao.value = SituacaoAtualizacao.Baixando(versao, 0f)
        escopo.launch {
            try {
                val apk = baixarApk(app, versao)
                _situacao.value = SituacaoAtualizacao.Instalando(versao)
                entregarAoAndroid(app, apk)
            } catch (e: Exception) {
                Log.w("Brisa", "Falha ao atualizar", e)
                falhou("O download não terminou direito. Tente de novo.")
            }
        }
    }

    internal fun falhou(mensagem: String) {
        val versao = when (val s = _situacao.value) {
            is SituacaoAtualizacao.Baixando -> s.versao
            is SituacaoAtualizacao.Instalando -> s.versao
            else -> null
        }
        _situacao.value = SituacaoAtualizacao.Erro(mensagem, versao)
    }

    internal fun cancelou() {
        (_situacao.value as? SituacaoAtualizacao.Instalando)?.let {
            _situacao.value = SituacaoAtualizacao.Disponivel(it.versao)
        }
    }

    private fun conectar(endereco: String): HttpURLConnection {
        val c = URL(endereco).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 30_000
        c.setRequestProperty("User-Agent", "Brisa/${BuildConfig.VERSION_NAME}")
        if (c.responseCode != 200) {
            c.disconnect()
            throw IOException("HTTP ${c.responseCode}")
        }
        return c
    }

    private fun baixarTexto(endereco: String): String {
        val c = conectar(endereco)
        return try {
            c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    private fun baixarApk(app: Context, versao: Versao): File {
        val arquivo = File(app.cacheDir, "atualizacao.apk")
        val resumo = MessageDigest.getInstance("SHA-256")
        val c = conectar(versao.apk)
        try {
            val total = c.contentLengthLong
            var lido = 0L
            c.inputStream.use { entrada ->
                arquivo.outputStream().use { saida ->
                    val bloco = ByteArray(64 * 1024)
                    while (true) {
                        val n = entrada.read(bloco)
                        if (n < 0) break
                        saida.write(bloco, 0, n)
                        resumo.update(bloco, 0, n)
                        lido += n
                        if (total > 0) {
                            _situacao.value = SituacaoAtualizacao.Baixando(versao, lido.toFloat() / total)
                        }
                    }
                }
            }
        } finally {
            c.disconnect()
        }
        val conferido = resumo.digest().joinToString("") { "%02x".format(it) }
        if (!conferido.equals(versao.sha256, ignoreCase = true)) {
            arquivo.delete()
            throw IOException("O arquivo baixado não bate com o publicado")
        }
        return arquivo
    }

    @SuppressLint("RequestInstallPackagesPolicy")
    private fun entregarAoAndroid(app: Context, apk: File) {
        val instalador = app.packageManager.packageInstaller
        val parametros = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            setSize(apk.length())
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = instalador.createSession(parametros)
        instalador.openSession(id).use { sessao ->
            sessao.openWrite("brisa", 0, apk.length()).use { saida ->
                apk.inputStream().use { it.copyTo(saida) }
                sessao.fsync(saida)
            }
            val retorno = PendingIntent.getBroadcast(
                app, id, Intent(app, InstalacaoReceiver::class.java),
                // Precisa ser mutável: é o Android que preenche o resultado.
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            sessao.commit(retorno.intentSender)
        }
    }
}
