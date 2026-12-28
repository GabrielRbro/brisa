package com.gabrielrbro.brisa.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.gabrielrbro.brisa.Central
import com.gabrielrbro.brisa.PainelActivity
import com.gabrielrbro.brisa.R
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ir.Velocidade
import com.gabrielrbro.brisa.nomeDaCor
import com.gabrielrbro.brisa.porcento
import com.gabrielrbro.brisa.ui.corDaLuz
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class Parte(val rotulo: String, val explicacao: String) {
    BOTOES("Botões", "Liga e desliga, modo de luz e abrir o painel"),
    BRILHO("Brilho", "Toque direto no nível"),
    COR("Cor da luz", "Do quente ao frio"),
    VENTO("Vento", "Três velocidades"),
}

data class AparenciaWidget(val partes: Set<Parte> = Parte.entries.toSet(), val opacidade: Int = 90) {
    fun salvar(contexto: Context, id: Int) {
        memoria(contexto).edit()
            .putString("partes_$id", partes.joinToString(",") { it.name })
            .putInt("opacidade_$id", opacidade)
            .apply()
    }

    companion object {
        private fun memoria(c: Context) = c.getSharedPreferences("widgets", Context.MODE_PRIVATE)

        fun ler(contexto: Context, id: Int): AparenciaWidget {
            val m = memoria(contexto)
            val nomes = m.getString("partes_$id", null)?.split(",") ?: return AparenciaWidget()
            return AparenciaWidget(
                partes = Parte.entries.filter { it.name in nomes }.toSet(),
                opacidade = m.getInt("opacidade_$id", 90),
            )
        }

        fun esquecer(contexto: Context, id: Int) {
            memoria(contexto).edit().remove("partes_$id").remove("opacidade_$id").apply()
        }
    }
}

class BrisaWidget : AppWidgetProvider() {
    override fun onUpdate(contexto: Context, gerente: AppWidgetManager, ids: IntArray) {
        ids.forEach { atualizar(contexto, gerente, it) }
    }

    override fun onDeleted(contexto: Context, ids: IntArray) {
        ids.forEach { AparenciaWidget.esquecer(contexto, it) }
    }

    companion object {
        fun atualizarTodos(contexto: Context) {
            val gerente = AppWidgetManager.getInstance(contexto) ?: return
            gerente.getAppWidgetIds(ComponentName(contexto, BrisaWidget::class.java))
                .forEach { atualizar(contexto, gerente, it) }
        }

        fun atualizar(contexto: Context, gerente: AppWidgetManager, id: Int) {
            val desenho = DesenhoWidget(contexto, Central.estado.value, AparenciaWidget.ler(contexto, id))
            gerente.updateAppWidget(id, desenho.paraTodosOsTamanhos())
        }
    }
}

/** Monta o widget. Quanto mais espaço, mais linhas aparecem, na ordem de [Parte]. */
class DesenhoWidget(
    private val contexto: Context,
    private val estado: Estado,
    private val aparencia: AparenciaWidget,
) {
    private val partes = Parte.entries.filter { it in aparencia.partes }.ifEmpty { listOf(Parte.BOTOES) }
    private val apagado = Color.argb(30, 255, 255, 255)
    private val claro = Color.rgb(0xF3, 0xEF, 0xE8)
    private val escuro = Color.rgb(0x10, 0x15, 0x1D)
    private val luz = corDaLuz(estado.cor.alvo.toFloat()).toArgb()
    private val arVento = Color.rgb(0x9F, 0xC9, 0xD9)

    fun paraTodosOsTamanhos(): RemoteViews {
        val tamanhos = LinkedHashMap<SizeF, RemoteViews>()
        for (largo in listOf(false, true)) {
            for (n in 1..partes.size) {
                tamanhos[SizeF(if (largo) 210f else 100f, 36f + (n - 1) * 48f)] = montar(n, largo)
            }
        }
        return RemoteViews(tamanhos)
    }

    fun montar(linhas: Int, largo: Boolean): RemoteViews {
        val raiz = vista(R.layout.widget_raiz)
        raiz.setInt(R.id.base, "setImageAlpha", aparencia.opacidade * 255 / 100)
        raiz.setOnClickPendingIntent(android.R.id.background, abrirPainel())
        raiz.removeAllViews(R.id.linhas)
        partes.take(linhas).forEach { parte ->
            val linha = vista(R.layout.widget_linha)
            linha.removeAllViews(R.id.linha)
            when (parte) {
                Parte.BOTOES -> botoes(linha, largo)
                Parte.BRILHO -> brilho(linha, largo)
                Parte.COR -> cor(linha, largo)
                Parte.VENTO -> vento(linha, largo)
            }
            raiz.addView(R.id.linhas, linha)
        }
        return raiz
    }

    private fun botoes(linha: RemoteViews, largo: Boolean) {
        linha.botao(R.drawable.ic_power, "Ligar ou desligar tudo", estado.algoLigado, claro, acao("tudo"))
        linha.botao(R.drawable.ic_luz, "Luz", estado.luzAcesa, luz, acao("luz"))
        linha.botao(R.drawable.ic_vento, "Vento", estado.ventando, arVento, acao("vento"))
        if (largo) {
            linha.botao(R.drawable.ic_modo, "Trocar o modo da luz", false, claro, acao("modo"))
            linha.botao(R.drawable.ic_painel, "Abrir o painel", false, claro, abrirPainel())
        }
    }

    private fun brilho(linha: RemoteViews, largo: Boolean) {
        val alvo = estado.brilho.alvo
        if (!largo) return maisEMenos(linha, "brilho", alvo, porcento(alvo))
        linha.icone(R.drawable.ic_brilho)
        for (i in 0 until SEGMENTOS) {
            val nivel = nivelDoSegmento(i)
            val cor = if (estado.luzAcesa && nivel <= alvo) luz else apagado
            linha.segmento(cor, "Brilho em ${porcento(nivel)}", acao("brilho", nivel))
        }
    }

    private fun cor(linha: RemoteViews, largo: Boolean) {
        val alvo = estado.cor.alvo
        if (!largo) return maisEMenos(linha, "cor", alvo, nomeDaCor(alvo))
        linha.icone(R.drawable.ic_cor)
        val escolhido = (0 until SEGMENTOS).minBy { kotlin.math.abs(nivelDoSegmento(it) - alvo) }
        for (i in 0 until SEGMENTOS) {
            val nivel = nivelDoSegmento(i)
            val base = corDaLuz(nivel.toFloat())
            val cor = base.copy(alpha = if (i == escolhido && estado.luzAcesa) 1f else 0.32f).toArgb()
            linha.segmento(cor, "Luz ${nomeDaCor(nivel).lowercase()}", acao("cor", nivel))
        }
    }

    private fun vento(linha: RemoteViews, largo: Boolean) {
        if (largo) linha.icone(R.drawable.ic_vento)
        Velocidade.entries.forEach { v ->
            linha.texto(
                if (largo) v.rotulo else "${v.ordinal + 1}",
                "Vento ${v.rotulo.lowercase()}",
                estado.ventando && estado.velocidade == v,
                arVento,
                acao("velocidade", v.ordinal),
            )
        }
    }

    private fun maisEMenos(linha: RemoteViews, eixo: String, alvo: Int, valor: String) {
        linha.botao(R.drawable.ic_menos, "Diminuir $eixo", false, claro, acao(eixo, maxOf(0, alvo - 2)))
        linha.texto(valor, valor, false, claro, abrirPainel())
        linha.botao(R.drawable.ic_mais, "Aumentar $eixo", false, claro, acao(eixo, minOf(NIVEL_MAX, alvo + 2)))
    }

    private fun vista(layout: Int) = RemoteViews(contexto.packageName, layout)

    private fun RemoteViews.botao(icone: Int, descricao: String, ativo: Boolean, cor: Int, ao: PendingIntent) {
        addView(R.id.linha, vista(R.layout.widget_botao).apply {
            setViewVisibility(R.id.texto, View.GONE)
            setImageViewResource(R.id.icone, icone)
            setInt(R.id.icone, "setColorFilter", if (ativo) escuro else claro)
            pintarFundo(if (ativo) cor else apagado)
            setContentDescription(R.id.botao, descricao)
            setOnClickPendingIntent(R.id.botao, ao)
        })
    }

    private fun RemoteViews.texto(texto: String, descricao: String, ativo: Boolean, cor: Int, ao: PendingIntent) {
        addView(R.id.linha, vista(R.layout.widget_botao).apply {
            setViewVisibility(R.id.icone, View.GONE)
            setTextViewText(R.id.texto, texto)
            setTextColor(R.id.texto, if (ativo) escuro else claro)
            pintarFundo(if (ativo) cor else apagado)
            setContentDescription(R.id.botao, descricao)
            setOnClickPendingIntent(R.id.botao, ao)
        })
    }

    private fun RemoteViews.icone(icone: Int) {
        addView(R.id.linha, vista(R.layout.widget_icone).apply {
            setImageViewResource(R.id.icone, icone)
            setInt(R.id.icone, "setColorFilter", claro)
        })
    }

    private fun RemoteViews.segmento(cor: Int, descricao: String, ao: PendingIntent) {
        addView(R.id.linha, vista(R.layout.widget_segmento).apply {
            pintarFundo(cor)
            setContentDescription(R.id.botao, descricao)
            setOnClickPendingIntent(R.id.botao, ao)
        })
    }

    /** O filtro usa a cor sem transparência; a transparência vai à parte. */
    private fun RemoteViews.pintarFundo(cor: Int) {
        setInt(R.id.fundo, "setColorFilter", cor or 0xFF000000.toInt())
        setInt(R.id.fundo, "setImageAlpha", Color.alpha(cor))
    }

    private fun acao(nome: String, valor: Int = 0): PendingIntent = PendingIntent.getBroadcast(
        contexto, 0,
        Intent(contexto, AcaoReceiver::class.java).setData(Uri.parse("brisa://$nome/$valor")),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun abrirPainel(): PendingIntent = PendingIntent.getActivity(
        contexto, 0,
        Intent(contexto, PainelActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val SEGMENTOS = 7
        fun nivelDoSegmento(i: Int): Int = (i * NIVEL_MAX / (SEGMENTOS - 1f)).roundToInt()
    }
}

/** Recebe os toques nos widgets. */
class AcaoReceiver : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        val acao = intent.data ?: return
        val valor = acao.lastPathSegment?.toIntOrNull() ?: 0
        Central.mudar {
            when (acao.host) {
                "tudo" -> alternarTudo()
                "luz" -> alternarLuz()
                "vento" -> alternarVento()
                "modo" -> trocarModo()
                "brilho" -> pedirBrilho(valor)
                "cor" -> pedirCor(valor)
                "velocidade" -> pedirVelocidade(Velocidade.entries[valor.coerceIn(0, 2)])
                else -> this
            }
        }
        val pendente = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                Central.esperarFila(9_000)
            } finally {
                pendente.finish()
            }
        }
    }
}
