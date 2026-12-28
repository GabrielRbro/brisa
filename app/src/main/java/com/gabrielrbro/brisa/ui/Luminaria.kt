package com.gabrielrbro.brisa.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ir.Velocidade
import kotlin.math.abs
import kotlin.math.min

/** O ventilador visto de baixo: lâmpada no meio, pás em volta, igual ao que está no teto. */
@Composable
fun Luminaria(estado: Estado, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    val semAnimacao = remember {
        Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val angulo = remember { mutableFloatStateOf(20f) }
    val giro = remember { mutableFloatStateOf(0f) }
    val giroAlvo = when {
        semAnimacao || !estado.ventando -> 0f
        estado.velocidade == Velocidade.FRACO -> 110f
        estado.velocidade == Velocidade.MEDIO -> 230f
        else -> 400f
    }
    // Acelera e freia aos poucos, como a pá de verdade, e para de redesenhar quando fica imóvel.
    LaunchedEffect(giroAlvo) {
        var antes = withFrameNanos { it }
        while (true) {
            val agora = withFrameNanos { it }
            val dt = ((agora - antes) / 1e9f).coerceAtMost(0.05f)
            antes = agora
            giro.floatValue += (giroAlvo - giro.floatValue) * min(1f, dt * 1.6f)
            angulo.floatValue = (angulo.floatValue + giro.floatValue * dt) % 360f
            if (giroAlvo == 0f && abs(giro.floatValue) < 1f) {
                giro.floatValue = 0f
                break
            }
        }
    }

    val cor by animateColorAsState(corDaLuz(estado.cor.alvo.toFloat()), label = "cor")
    val forca by animateFloatAsState(
        if (estado.luzAcesa) 0.3f + 0.7f * estado.brilho.alvo / NIVEL_MAX else 0f, label = "forca",
    )

    Canvas(modifier) {
        val raio = size.minDimension / 2
        if (forca > 0f) {
            drawCircle(
                Brush.radialGradient(
                    0f to cor.copy(alpha = 0.55f * forca),
                    0.45f to cor.copy(alpha = 0.22f * forca),
                    1f to Color.Transparent,
                    center = center, radius = raio * 1.5f,
                ),
                radius = raio * 1.5f,
            )
        }
        val pa = lerp(Color(0xFF3A4757), cor, 0.42f * forca)
        rotate(angulo.floatValue) {
            repeat(4) { i -> rotate(i * 90f) { desenharPa(raio, pa) } }
        }
        val disco = raio * 0.42f
        drawCircle(Color(0xFF0C1017), radius = disco * 1.12f)
        drawCircle(lerp(Color(0xFF222B37), cor, forca), radius = disco)
        drawCircle(
            Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.75f * forca),
                1f to Color.Transparent,
                center = center, radius = disco,
            ),
            radius = disco,
        )
        drawCircle(Color.White.copy(alpha = 0.10f), radius = disco, style = Stroke(raio * 0.008f))
    }
}

/** Uma pá, com a borda de ataque quase reta e a ponta larga. Coordenadas relativas ao raio. */
private fun DrawScope.desenharPa(raio: Float, cor: Color) {
    fun x(v: Float) = center.x + v * raio
    fun y(v: Float) = center.y + v * raio
    val caminho = Path().apply {
        moveTo(x(0.13f), y(-0.3f))
        cubicTo(x(0.2f), y(-0.52f), x(0.24f), y(-0.74f), x(0.2f), y(-0.93f))
        cubicTo(x(0.19f), y(-0.985f), x(0.14f), y(-1.0f), x(0.08f), y(-0.995f))
        cubicTo(x(-0.2f), y(-0.97f), x(-0.44f), y(-0.86f), x(-0.6f), y(-0.7f))
        cubicTo(x(-0.645f), y(-0.655f), x(-0.63f), y(-0.6f), x(-0.58f), y(-0.575f))
        cubicTo(x(-0.4f), y(-0.5f), x(-0.26f), y(-0.42f), x(-0.17f), y(-0.27f))
        close()
    }
    drawPath(
        caminho,
        Brush.linearGradient(
            listOf(cor, cor.copy(alpha = 0.55f)),
            start = Offset(x(0.2f), y(-0.6f)), end = Offset(x(-0.6f), y(-0.6f)),
        ),
    )
}
