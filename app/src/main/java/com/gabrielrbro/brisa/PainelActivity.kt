package com.gabrielrbro.brisa

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.gabrielrbro.brisa.atualizacao.Atualizador
import com.gabrielrbro.brisa.atualizacao.SituacaoAtualizacao
import com.gabrielrbro.brisa.ui.BotaoRedondo
import com.gabrielrbro.brisa.ui.BotaoTexto
import com.gabrielrbro.brisa.ui.Controles
import com.gabrielrbro.brisa.ui.Cores
import com.gabrielrbro.brisa.ui.TemaBrisa
import com.gabrielrbro.brisa.ui.corDaLuz

/** O modal que abre pelo atalho da barra ou pelo widget, por cima do que estiver na tela. */
class PainelActivity : ComponentActivity() {
    private val visivel = MutableTransitionState(false).apply { targetState = true }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparente = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(transparente, transparente)
        setContent {
            TemaBrisa {
                Painel(visivel, fechar = { visivel.targetState = false }, abrirApp = ::abrirApp)
            }
            LaunchedEffect(visivel.isIdle, visivel.currentState) {
                if (visivel.isIdle && !visivel.currentState) finish()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Atualizador.procurar(pedidoPeloUsuario = false)
    }

    // Saiu do modal (tela inicial, outro app): fecha, para não sobrar uma janela invisível.
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) finish()
    }

    private fun abrirApp() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}

@Composable
private fun Painel(visivel: MutableTransitionState<Boolean>, fechar: () -> Unit, abrirApp: () -> Unit) {
    val estado by Central.estado.collectAsState()
    val situacao by Atualizador.situacao.collectAsState()
    BackHandler(onBack = fechar)
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visivel, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Fechar", onClick = fechar),
            )
        }
        AnimatedVisibility(
            visivel,
            Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            val brilho = if (estado.luzAcesa) corDaLuz(estado.cor.alvo.toFloat()).copy(alpha = 0.16f) else Color.Transparent
            CompositionLocalProvider(LocalContentColor provides Cores.Texto) {
                Column(
                    Modifier
                        .statusBarsPadding()
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                        .background(Cores.Folha)
                        .drawBehind {
                            drawRect(
                                Brush.radialGradient(
                                    listOf(brilho, Color.Transparent),
                                    center = Offset(size.width * 0.25f, 0f), radius = size.width * 0.9f,
                                ),
                            )
                        }
                        .pointerInput(Unit) { detectTapGestures { } } // toque na folha não fecha
                        .verticalScroll(rememberScrollState())
                        .navigationBarsPadding()
                        .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f).clickable(onClickLabel = "Abrir o app", onClick = abrirApp)) {
                            Text("Brisa", style = MaterialTheme.typography.titleLarge)
                            Text(estado.resumo(), style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
                        }
                        BotaoRedondo(R.drawable.ic_modo, "Trocar o modo da luz", { Central.mudar { trocarModo() } })
                        BotaoPower(estado)
                    }
                    Controles(estado)
                    (situacao as? SituacaoAtualizacao.Disponivel)?.let {
                        BotaoTexto("Versão ${it.versao.nome} disponível. Abrir o app", abrirApp, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
