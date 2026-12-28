package com.gabrielrbro.brisa

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.service.quicksettings.TileService
import com.gabrielrbro.brisa.ir.Comando
import com.gabrielrbro.brisa.ir.Eixo
import com.gabrielrbro.brisa.ir.Emissor
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ir.Nec
import com.gabrielrbro.brisa.ir.Velocidade
import com.gabrielrbro.brisa.widget.BrisaWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Dona do estado e da fila de transmissão. App, modal e widgets passam todos por aqui,
 * então nunca há dois sinais no ar ao mesmo tempo e todo mundo mostra a mesma coisa.
 */
@SuppressLint("StaticFieldLeak") // guarda só o contexto da aplicação
object Central {
    const val INTERVALO_MIN = 0
    const val INTERVALO_MAX = 240
    private const val INTERVALO_PADRAO = 60

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val acordar = Channel<Unit>(Channel.CONFLATED)
    private val _estado = MutableStateFlow(Estado())
    private val _intervalo = MutableStateFlow(INTERVALO_PADRAO)

    val estado: StateFlow<Estado> = _estado.asStateFlow()

    /** Pausa entre dois toques, em milissegundos. */
    val intervalo: StateFlow<Int> = _intervalo.asStateFlow()

    lateinit var emissor: Emissor
        private set
    private lateinit var contexto: Context
    private lateinit var memoria: SharedPreferences

    fun iniciar(app: Context) {
        contexto = app.applicationContext
        memoria = contexto.getSharedPreferences("ventilador", Context.MODE_PRIVATE)
        emissor = Emissor(contexto)
        _estado.value = ler()
        _intervalo.value = memoria.getInt("intervalo", INTERVALO_PADRAO)
        escopo.launch { transmitirFila() }
        escopo.launch { avisarWidgetsEAtalho() }
    }

    fun mudar(transformar: Estado.() -> Estado) {
        _estado.update(transformar)
        salvar()
        acordar.trySend(Unit)
    }

    fun mudarIntervalo(ms: Int) {
        _intervalo.value = ms.coerceIn(INTERVALO_MIN, INTERVALO_MAX)
        memoria.edit().putInt("intervalo", _intervalo.value).apply()
    }

    /** Espera a fila esvaziar; os widgets usam isto para o Android não encerrar o app no meio. */
    suspend fun esperarFila(limiteMs: Long) {
        withTimeoutOrNull(limiteMs) { estado.first { !it.ocupado } }
    }

    private suspend fun transmitirFila() {
        while (true) {
            val comando = tirarProximo()
            if (comando == null) {
                acordar.receive()
                continue
            }
            val inicio = SystemClock.elapsedRealtime()
            emissor.transmitir(comando)
            salvar()
            // Alguns celulares voltam antes de o sinal terminar, então a conta é pelo relógio.
            val fim = inicio + Nec.DURACAO_US / 1000 + 1 + _intervalo.value + comando.pausaExtraMs
            delay(fim - SystemClock.elapsedRealtime())
        }
    }

    private fun tirarProximo(): Comando? {
        while (true) {
            val atual = _estado.value
            val (comando, novo) = atual.proximo() ?: return null
            if (_estado.compareAndSet(atual, novo)) return comando
        }
    }

    private suspend fun avisarWidgetsEAtalho() {
        estado.map { Aparencia(it) }.distinctUntilChanged().collect {
            BrisaWidget.atualizarTodos(contexto)
            TileService.requestListeningState(contexto, ComponentName(contexto, AtalhoTile::class.java))
            delay(120) // arrastar o slider não precisa redesenhar o widget a cada passo
        }
    }

    private data class Aparencia(
        val luz: Boolean, val vento: Boolean, val velocidade: Velocidade, val brilho: Int, val cor: Int,
    ) {
        constructor(e: Estado) : this(e.luzAcesa, e.ventando, e.velocidade, e.brilho.alvo, e.cor.alvo)
    }

    private fun salvar() {
        val e = _estado.value
        memoria.edit()
            .putBoolean("ligado", e.ligado)
            .putBoolean("luz", e.luz)
            .putBoolean("vento", e.vento)
            .putString("velocidade", e.velocidade.name)
            .putInt("brilho", e.brilho.atual)
            .putBoolean("brilhoCerto", e.brilho.certo)
            .putInt("cor", e.cor.atual)
            .putBoolean("corCerta", e.cor.certo)
            .apply()
    }

    private fun ler(): Estado {
        val m = memoria
        // Na primeira vez ninguém sabe onde a luz está: o primeiro ajuste já recalibra.
        return Estado(
            ligado = m.getBoolean("ligado", true),
            luz = m.getBoolean("luz", true),
            vento = m.getBoolean("vento", false),
            velocidade = Velocidade.entries.firstOrNull { it.name == m.getString("velocidade", null) }
                ?: Velocidade.FRACO,
            brilho = Eixo(m.getInt("brilho", NIVEL_MAX), certo = m.getBoolean("brilhoCerto", false)),
            cor = Eixo(m.getInt("cor", NIVEL_MAX / 2), certo = m.getBoolean("corCerta", false)),
        )
    }
}
