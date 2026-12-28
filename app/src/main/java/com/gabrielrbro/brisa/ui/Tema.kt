package com.gabrielrbro.brisa.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gabrielrbro.brisa.R
import com.gabrielrbro.brisa.ir.NIVEL_MAX

object Cores {
    val Noite = Color(0xFF10151D)
    val Folha = Color(0xFF171E28)
    val Texto = Color(0xFFF3EFE8)
    val Suave = Color(0xFFA3ADB9)
    val Vidro = Color(0x14FFFFFF)
    val Vento = Color(0xFF9FC9D9)
}

private val tonsDaLuz = listOf(
    Color(0xFFFFB25C), Color(0xFFFFD39A), Color(0xFFFFF1DC), Color(0xFFF1F6FF), Color(0xFFCFE1FF),
)

/** A cor que a lâmpada tem em cada nível, do mais quente (0) ao mais frio (13). */
fun corDaLuz(nivel: Float): Color {
    val x = (nivel / NIVEL_MAX).coerceIn(0f, 1f) * (tonsDaLuz.size - 1)
    val i = x.toInt().coerceAtMost(tonsDaLuz.size - 2)
    return lerp(tonsDaLuz[i], tonsDaLuz[i + 1], x - i)
}

val GradienteDaCor = (0..NIVEL_MAX).map { corDaLuz(it.toFloat()) }

@OptIn(ExperimentalTextApi::class)
private fun figtree(peso: FontWeight) =
    Font(R.font.figtree, peso, variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)))

private val Figtree = FontFamily(
    figtree(FontWeight.Normal), figtree(FontWeight.Medium), figtree(FontWeight.SemiBold), figtree(FontWeight.Bold),
)

private fun estilo(tamanho: Int, linha: Int, peso: FontWeight) =
    TextStyle(fontFamily = Figtree, fontSize = tamanho.sp, lineHeight = linha.sp, fontWeight = peso)

private val Letras = Typography(
    headlineMedium = estilo(30, 36, FontWeight.Bold),
    titleLarge = estilo(22, 28, FontWeight.Bold),
    titleMedium = estilo(17, 22, FontWeight.SemiBold),
    bodyLarge = estilo(16, 23, FontWeight.Normal),
    bodyMedium = estilo(14, 20, FontWeight.Normal),
    labelLarge = estilo(15, 20, FontWeight.SemiBold),
)

@Composable
fun TemaBrisa(conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cores.Texto,
            onPrimary = Cores.Noite,
            background = Cores.Noite,
            onBackground = Cores.Texto,
            surface = Cores.Folha,
            onSurface = Cores.Texto,
            onSurfaceVariant = Cores.Suave,
        ),
        typography = Letras,
        content = conteudo,
    )
}
