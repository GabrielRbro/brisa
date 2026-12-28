package com.gabrielrbro.brisa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gabrielrbro.brisa.atualizacao.Atualizador
import com.gabrielrbro.brisa.atualizacao.SituacaoAtualizacao
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ui.Ajustes
import com.gabrielrbro.brisa.ui.AvisoDeAtualizacao
import com.gabrielrbro.brisa.ui.BotaoRedondo
import com.gabrielrbro.brisa.ui.BotaoTexto
import com.gabrielrbro.brisa.ui.Cartao
import com.gabrielrbro.brisa.ui.Controles
import com.gabrielrbro.brisa.ui.Cores
import com.gabrielrbro.brisa.ui.Luminaria
import com.gabrielrbro.brisa.ui.TemaBrisa
import com.gabrielrbro.brisa.ui.corDaLuz

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparente = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(transparente, transparente)
        setContent { TemaBrisa { Brisa() } }
    }

    override fun onStart() {
        super.onStart()
        Atualizador.procurar(pedidoPeloUsuario = false)
    }
}

@Composable
private fun Brisa() {
    val estado by Central.estado.collectAsState()
    val situacao by Atualizador.situacao.collectAsState()
    var nosAjustes by rememberSaveable { mutableStateOf(false) }
    BackHandler(nosAjustes) { nosAjustes = false }

    val claridade by animateColorAsState(
        if (estado.luzAcesa) {
            corDaLuz(estado.cor.alvo.toFloat()).copy(alpha = 0.10f + 0.20f * estado.brilho.alvo / NIVEL_MAX)
        } else {
            Color.Transparent
        },
        label = "claridade",
    )
    CompositionLocalProvider(LocalContentColor provides Cores.Texto) {
        Box(
            Modifier.fillMaxSize().background(Cores.Noite).drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(claridade, Color.Transparent),
                        center = Offset(size.width / 2, size.height * 0.22f),
                        radius = size.height * 0.62f,
                    ),
                )
            },
        ) {
            AnimatedContent(nosAjustes, label = "tela") { ajustes ->
                if (ajustes) {
                    Ajustes(situacao) { nosAjustes = false }
                } else {
                    TelaPrincipal(estado, situacao) { nosAjustes = true }
                }
            }
        }
    }
}

@Composable
private fun TelaPrincipal(estado: Estado, situacao: SituacaoAtualizacao, abrirAjustes: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text("Brisa", style = MaterialTheme.typography.headlineMedium)
                Text(estado.resumo(), style = MaterialTheme.typography.bodyLarge, color = Cores.Suave)
            }
            BotaoRedondo(R.drawable.ic_ajustes, "Ajustes", abrirAjustes)
            BotaoPower(estado)
        }

        if (!Central.emissor.disponivel) {
            Cartao {
                Text("Este celular não tem infravermelho", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Dá para mexer no app, mas nada chega ao ventilador.",
                    style = MaterialTheme.typography.bodyMedium, color = Cores.Suave,
                )
            }
        }
        AvisoDeAtualizacao(situacao)

        Luminaria(estado, Modifier.fillMaxWidth().height(250.dp).padding(vertical = 8.dp))

        Controles(estado, Modifier.widthIn(max = 560.dp).fillMaxWidth())

        BotaoTexto(
            "Trocar modo da luz (M)",
            { Central.mudar { trocarModo() } },
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        )
    }
}

@Composable
fun BotaoPower(estado: Estado) {
    BotaoRedondo(
        icone = R.drawable.ic_power,
        descricao = if (estado.algoLigado) "Desligar tudo" else "Ligar tudo",
        aoTocar = { Central.mudar { alternarTudo() } },
        aoSegurar = { Central.mudar { corrigirTudo() } },
        fundo = if (estado.algoLigado) Cores.Texto else Cores.Vidro,
        frente = if (estado.algoLigado) Cores.Noite else Cores.Texto,
    )
}
