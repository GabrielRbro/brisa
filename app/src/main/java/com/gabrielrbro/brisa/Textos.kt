package com.gabrielrbro.brisa

import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX

fun porcento(nivel: Int): String = "${nivel * 100 / NIVEL_MAX}%"

fun nomeDaCor(nivel: Int): String = when (nivel) {
    in 0..2 -> "Quente"
    in 3..5 -> "Morna"
    in 6..8 -> "Neutra"
    in 9..11 -> "Clara"
    else -> "Fria"
}

fun Estado.resumo(): String = when {
    luzAcesa && ventando -> "Luz e vento ${velocidade.rotulo.lowercase()}"
    luzAcesa -> "Luz em ${porcento(brilho.alvo)}"
    ventando -> "Vento ${velocidade.rotulo.lowercase()}"
    else -> "Desligado"
}
