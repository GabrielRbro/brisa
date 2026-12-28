package com.gabrielrbro.brisa.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun Icone(@DrawableRes id: Int, cor: Color, modifier: Modifier = Modifier) {
    Icon(painterResource(id), contentDescription = null, tint = cor, modifier = modifier.size(24.dp))
}

/**
 * Slider de passos inteiros. Cada passo dá um toque de vibração e já começa a ser transmitido,
 * então a luz acompanha o dedo.
 *
 * Com [trilha] a barra inteira é o gradiente e um marcador mostra a posição; sem ela, a barra enche.
 */
@Composable
fun SliderDePassos(
    titulo: String,
    valor: Int,
    texto: String,
    maximo: Int,
    cor: Color,
    aoMudar: (Int) -> Unit,
    modifier: Modifier = Modifier,
    trilha: List<Color>? = null,
    ativo: Boolean = true,
) {
    val vibrar = LocalHapticFeedback.current
    val valorAtual by rememberUpdatedState(valor)
    val mudar by rememberUpdatedState(aoMudar)
    val posicao by animateFloatAsState(valor / maximo.toFloat(), spring(stiffness = 900f), label = "posicao")

    fun ir(novo: Int) {
        val n = novo.coerceIn(0, maximo)
        if (n != valorAtual) {
            vibrar.performHapticFeedback(HapticFeedbackType.SegmentTick)
            mudar(n)
        }
    }

    Column(modifier.alpha(if (ativo) 1f else 0.45f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = Cores.Texto)
            Text(texto, style = MaterialTheme.typography.labelLarge, color = Cores.Suave)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .semantics {
                    contentDescription = titulo
                    stateDescription = texto
                    progressBarRangeInfo = ProgressBarRangeInfo(valor.toFloat(), 0f..maximo.toFloat(), maximo - 1)
                    setProgress { ir(it.roundToInt()); true }
                }
                .pointerInput(maximo) {
                    val margem = 28.dp.toPx()
                    fun nivel(x: Float) = ((x - margem) / (size.width - 2 * margem) * maximo).roundToInt()
                    detectTapGestures { ir(nivel(it.x)) }
                }
                .pointerInput(maximo) {
                    val margem = 28.dp.toPx()
                    fun nivel(x: Float) = ((x - margem) / (size.width - 2 * margem) * maximo).roundToInt()
                    detectHorizontalDragGestures(onDragStart = { ir(nivel(it.x)) }) { toque, _ ->
                        toque.consume()
                        ir(nivel(toque.position.x))
                    }
                }
                .clip(RoundedCornerShape(20.dp))
                .drawBehind {
                    val margem = 28.dp.toPx()
                    val util = size.width - 2 * margem
                    val x = margem + util * posicao
                    if (trilha == null) {
                        drawRect(Cores.Vidro)
                        drawRoundRect(
                            cor,
                            size = Size(x + margem, size.height),
                            cornerRadius = CornerRadius(20.dp.toPx()),
                        )
                    } else {
                        drawRect(Brush.horizontalGradient(trilha))
                    }
                    for (i in 0..maximo) {
                        val px = margem + util * i / maximo
                        val sobreACor = trilha != null || px <= x
                        drawCircle(
                            if (sobreACor) Cores.Noite.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.22f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(px, size.height / 2),
                        )
                    }
                    val largura = if (trilha == null) 5.dp.toPx() else 8.dp.toPx()
                    val altura = if (trilha == null) 24.dp.toPx() else 36.dp.toPx()
                    drawRoundRect(
                        Cores.Noite.copy(alpha = if (trilha == null) 0.55f else 0.9f),
                        topLeft = Offset(x - largura / 2, (size.height - altura) / 2),
                        size = Size(largura, altura),
                        cornerRadius = CornerRadius(largura / 2),
                    )
                },
        )
    }
}

/** Botão grande que liga e desliga. Segurar corrige só a tela, sem mandar sinal. */
@Composable
fun BotaoLigavel(
    @DrawableRes icone: Int,
    titulo: String,
    situacao: String,
    ligado: Boolean,
    cor: Color,
    aoTocar: () -> Unit,
    aoSegurar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vibrar = LocalHapticFeedback.current
    val fundo by animateColorAsState(if (ligado) cor else Cores.Vidro, label = "fundo")
    val frente by animateColorAsState(if (ligado) Cores.Noite else Cores.Texto, label = "frente")
    Row(
        modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(fundo)
            .combinedClickable(
                role = Role.Switch,
                onLongClickLabel = "Corrigir na tela sem mandar sinal",
                onLongClick = {
                    vibrar.performHapticFeedback(HapticFeedbackType.LongPress)
                    aoSegurar()
                },
                onClick = {
                    vibrar.performHapticFeedback(HapticFeedbackType.ContextClick)
                    aoTocar()
                },
            )
            .semantics { stateDescription = situacao }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icone(icone, frente, Modifier.size(28.dp))
        Column {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = frente, maxLines = 1)
            Text(situacao, style = MaterialTheme.typography.bodyMedium, color = frente.copy(alpha = 0.72f), maxLines = 1)
        }
    }
}

@Composable
fun BotaoRedondo(
    @DrawableRes icone: Int,
    descricao: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    fundo: Color = Cores.Vidro,
    frente: Color = Cores.Texto,
    aoSegurar: (() -> Unit)? = null,
) {
    val vibrar = LocalHapticFeedback.current
    Box(
        modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(fundo)
            .combinedClickable(
                role = Role.Button,
                onLongClick = aoSegurar?.let {
                    {
                        vibrar.performHapticFeedback(HapticFeedbackType.LongPress)
                        it()
                    }
                },
                onClick = {
                    vibrar.performHapticFeedback(HapticFeedbackType.ContextClick)
                    aoTocar()
                },
            )
            .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Icone(icone, frente)
    }
}

/** Escolha entre poucas opções, lado a lado. */
@Composable
fun Seletor(
    opcoes: List<String>,
    escolhida: Int?,
    cor: Color,
    aoEscolher: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vibrar = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Cores.Vidro)
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        opcoes.forEachIndexed { i, opcao ->
            val ativa = i == escolhida
            val fundo by animateColorAsState(if (ativa) cor else Color.Transparent, label = "opcao")
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(fundo)
                    .clickable(role = Role.RadioButton) {
                        vibrar.performHapticFeedback(HapticFeedbackType.ContextClick)
                        aoEscolher(i)
                    }
                    .semantics { selected = ativa },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    opcao,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (ativa) Cores.Noite else Cores.Texto,
                )
            }
        }
    }
}

@Composable
fun BotaoTexto(
    texto: String,
    aoTocar: () -> Unit,
    modifier: Modifier = Modifier,
    destaque: Boolean = false,
    ativo: Boolean = true,
) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .alpha(if (ativo) 1f else 0.5f)
            .clip(RoundedCornerShape(16.dp))
            .background(if (destaque) Cores.Texto else Cores.Vidro)
            .clickable(enabled = ativo, role = Role.Button, onClick = aoTocar)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.labelLarge,
            color = if (destaque) Cores.Noite else Cores.Texto,
        )
    }
}
