package com.gabrielrbro.brisa.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log

/** Fala com o emissor infravermelho do celular. */
class Emissor(contexto: Context) {
    private val ir = contexto.getSystemService(ConsumerIrManager::class.java)

    val disponivel: Boolean = ir?.hasIrEmitter() == true

    fun transmitir(comando: Comando) {
        if (!disponivel) return
        try {
            ir.transmit(Nec.PORTADORA_HZ, Nec.padrao(comando.codigo))
        } catch (e: RuntimeException) {
            Log.w("Brisa", "Falha ao transmitir ${comando.name}", e)
        }
    }
}
