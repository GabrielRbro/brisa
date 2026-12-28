package com.gabrielrbro.brisa.ir

/** Botões do controle original. Os códigos foram confirmados um a um no ventilador. */
enum class Comando(val codigo: Int, val pausaExtraMs: Long = 0) {
    POWER(0x00, 350),
    LUZ(0x01, 350),
    BRILHO_MENOS(0x02),
    VENTO_FRACO(0x03, 150),
    MAIS_QUENTE(0x04),
    MAIS_FRIA(0x05),
    MODO(0x06, 350),
    VENTO_MEDIO(0x07, 150),
    VENTO(0x09, 350),
    BRILHO_MAIS(0x0A),
    VENTO_FORTE(0x0B, 150),
}
