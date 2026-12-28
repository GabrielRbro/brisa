package com.gabrielrbro.brisa.ir

/** Protocolo NEC: endereço, endereço invertido, comando e comando invertido, bit menos significativo primeiro. */
object Nec {
    const val PORTADORA_HZ = 38_222
    const val ENDERECO = 0x01
    const val DURACAO_US = 108_800

    fun padrao(comando: Int, endereco: Int = ENDERECO): IntArray {
        val dados = intArrayOf(endereco, endereco.inv() and 0xFF, comando, comando.inv() and 0xFF)
        val tempos = ArrayList<Int>(68)
        tempos += 9000
        tempos += 4500
        for (byte in dados) {
            for (bit in 0 until 8) {
                tempos += 562
                tempos += if ((byte shr bit) and 1 == 1) 1687 else 562
            }
        }
        tempos += 562
        tempos += DURACAO_US - tempos.sum()
        return tempos.toIntArray()
    }
}
