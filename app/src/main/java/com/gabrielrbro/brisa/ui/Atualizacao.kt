package com.gabrielrbro.brisa.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielrbro.brisa.BuildConfig
import com.gabrielrbro.brisa.atualizacao.Atualizador
import com.gabrielrbro.brisa.atualizacao.SituacaoAtualizacao
import com.gabrielrbro.brisa.atualizacao.Versao

private fun abrirSite(contexto: Context, endereco: String) {
    contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(endereco)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Aparece sozinho quando há versão nova; some quando está tudo em dia. */
@Composable
fun AvisoDeAtualizacao(situacao: SituacaoAtualizacao, modifier: Modifier = Modifier) {
    when (situacao) {
        is SituacaoAtualizacao.Disponivel -> Cartao(modifier) {
            Text("Versão ${situacao.versao.nome} disponível", style = MaterialTheme.typography.titleMedium)
            if (situacao.versao.notas.isNotBlank()) {
                Text(situacao.versao.notas, style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
            }
            BotaoInstalar("Atualizar agora", situacao.versao)
        }

        is SituacaoAtualizacao.Baixando -> Cartao(modifier) {
            Text("Baixando a versão ${situacao.versao.nome}", style = MaterialTheme.typography.titleMedium)
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Cores.Vidro)) {
                Box(Modifier.fillMaxWidth(situacao.progresso).fillMaxHeight().background(Cores.Texto))
            }
        }

        is SituacaoAtualizacao.Instalando -> Cartao(modifier) {
            Text("Instalando a versão ${situacao.versao.nome}", style = MaterialTheme.typography.titleMedium)
            Text(
                "O app fecha sozinho quando terminar. É só abrir de novo.",
                style = MaterialTheme.typography.bodyMedium, color = Cores.Suave,
            )
        }

        is SituacaoAtualizacao.Erro -> Cartao(modifier) {
            val contexto = LocalContext.current
            Text("Não deu para atualizar", style = MaterialTheme.typography.titleMedium)
            Text(situacao.mensagem, style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
            val versao = situacao.versao
            if (versao != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotaoInstalar("Tentar de novo", versao)
                    BotaoTexto("Baixar no navegador", { abrirSite(contexto, versao.apk) })
                }
            }
        }

        else -> Unit
    }
}

@Composable
private fun BotaoInstalar(texto: String, versao: Versao) {
    val contexto = LocalContext.current
    var pediuPermissao by remember { mutableStateOf(false) }
    if (pediuPermissao) {
        Text(
            "Permita que o Brisa instale apps, volte aqui e toque de novo.",
            style = MaterialTheme.typography.bodyMedium, color = Cores.Suave,
        )
    }
    BotaoTexto(texto, destaque = true, aoTocar = {
        if (Atualizador.podeInstalar(contexto)) {
            Atualizador.instalar(contexto, versao)
        } else {
            pediuPermissao = true
            Atualizador.abrirPermissao(contexto)
        }
    })
}

@Composable
fun SecaoAtualizacao(situacao: SituacaoAtualizacao) {
    val contexto = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Você está na versão ${BuildConfig.VERSION_NAME}.", style = MaterialTheme.typography.bodyLarge)
        AvisoDeAtualizacao(situacao)
        if (situacao is SituacaoAtualizacao.EmDia) {
            Text("Não há versão mais nova.", style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val procurando = situacao is SituacaoAtualizacao.Procurando
            BotaoTexto(
                if (procurando) "Procurando…" else "Procurar atualização",
                { Atualizador.procurar(pedidoPeloUsuario = true) },
                ativo = !procurando,
            )
            BotaoTexto("Ver no GitHub", {
                abrirSite(contexto, "https://github.com/${BuildConfig.REPOSITORIO}/releases")
            })
        }
    }
}

@Composable
fun Cartao(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Cores.Vidro).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { conteudo() }
}
