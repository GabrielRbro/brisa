package com.gabrielrbro.brisa

import com.gabrielrbro.brisa.ir.Comando
import com.gabrielrbro.brisa.ir.Eixo
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ir.Nec
import com.gabrielrbro.brisa.ir.Velocidade
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Imita a luz de verdade: 14 níveis, e nos limites o toque a mais não faz nada. */
private class LuzFalsa(var brilho: Int, var cor: Int) {
    fun receber(c: Comando) {
        when (c) {
            Comando.BRILHO_MAIS -> brilho = minOf(NIVEL_MAX, brilho + 1)
            Comando.BRILHO_MENOS -> brilho = maxOf(0, brilho - 1)
            Comando.MAIS_FRIA -> cor = minOf(NIVEL_MAX, cor + 1)
            Comando.MAIS_QUENTE -> cor = maxOf(0, cor - 1)
            else -> Unit
        }
    }
}

private fun Estado.esvaziar(aoMandar: (Comando) -> Unit = {}): Pair<List<Comando>, Estado> {
    val mandados = mutableListOf<Comando>()
    var e = this
    while (true) {
        val (c, novo) = e.proximo() ?: break
        mandados += c
        aoMandar(c)
        e = novo
        check(mandados.size < 200) { "A fila nunca termina" }
    }
    return mandados to e
}

class EstadoTest {

    @Test
    fun `padrao NEC tem os mesmos bits que funcionaram no ventilador`() {
        // Códigos do arquivo .ir testado, na ordem em que saem no ar.
        val esperado = mapOf(
            Comando.LUZ to "807F807F",
            Comando.VENTO to "807F906F",
            Comando.BRILHO_MAIS to "807F50AF",
            Comando.VENTO_FORTE to "807FD02F",
            Comando.POWER to "807F00FF",
            Comando.MODO to "807F609F",
        )
        for ((comando, hex) in esperado) {
            val p = Nec.padrao(comando.codigo)
            val bits = (0 until 32).joinToString("") { if (p[3 + it * 2] > 1000) "1" else "0" }
            assertEquals(comando.name, hex, bits.toLong(2).toString(16).uppercase().padStart(8, '0'))
        }
    }

    @Test
    fun `padrao NEC dura o quadro inteiro e termina em silencio`() {
        for (c in Comando.entries) {
            val p = Nec.padrao(c.codigo)
            assertEquals(68, p.size)
            assertEquals(Nec.DURACAO_US, p.sum())
            assertTrue(p.all { it > 0 })
        }
    }

    @Test
    fun `slider manda so os toques que faltam`() {
        val e = Estado(brilho = Eixo(atual = 4)).pedirBrilho(7)
        assertEquals(List(3) { Comando.BRILHO_MAIS }, e.esvaziar().first)
    }

    @Test
    fun `mudar de ideia no meio do caminho volta do ponto certo`() {
        var e = Estado(brilho = Eixo(atual = 2)).pedirBrilho(10)
        repeat(4) { e = e.proximo()!!.second }
        assertEquals(6, e.brilho.atual)
        assertEquals(List(3) { Comando.BRILHO_MENOS }, e.pedirBrilho(3).esvaziar().first)
    }

    @Test
    fun `chegar no limite conserta uma contagem errada`() {
        val luz = LuzFalsa(brilho = 5, cor = 0)
        val e = Estado(brilho = Eixo(atual = 7)).pedirBrilho(NIVEL_MAX).esvaziar(luz::receber).second
        assertEquals(NIVEL_MAX, luz.brilho)
        assertEquals(NIVEL_MAX, e.brilho.atual)
    }

    @Test
    fun `recalibrar acerta a luz de qualquer posicao para qualquer alvo`() {
        for (real in 0..NIVEL_MAX) for (alvo in 0..NIVEL_MAX) {
            val luz = LuzFalsa(brilho = real, cor = NIVEL_MAX - real)
            val e = Estado(brilho = Eixo(atual = alvo), cor = Eixo(atual = alvo))
                .recalibrar().esvaziar(luz::receber).second
            assertEquals(alvo, luz.brilho)
            assertEquals(alvo, luz.cor)
            assertTrue(e.brilho.certo && e.cor.certo)
            assertFalse(e.ocupado)
        }
    }

    @Test
    fun `depois do modo M o proximo ajuste recalibra`() {
        val luz = LuzFalsa(brilho = 9, cor = 9)
        val e = Estado(brilho = Eixo(atual = 5), cor = Eixo(atual = 5)).trocarModo().esvaziar(luz::receber).second
        assertFalse(e.brilho.certo)
        e.pedirBrilho(3).esvaziar(luz::receber)
        assertEquals(3, luz.brilho)
        assertEquals("a cor não foi pedida, então não muda", 9, luz.cor)
    }

    @Test
    fun `arrastar durante a recalibracao respeita o ultimo alvo`() {
        val luz = LuzFalsa(brilho = 6, cor = 6)
        var e = Estado(brilho = Eixo(atual = 6)).trocarModo().pedirBrilho(2)
        repeat(8) { val (c, n) = e.proximo()!!; luz.receber(c); e = n }
        e.pedirBrilho(11).esvaziar(luz::receber)
        assertEquals(11, luz.brilho)
    }

    @Test
    fun `mexer no slider com a luz apagada acende antes`() {
        val e = Estado(luz = false, brilho = Eixo(atual = 4)).pedirBrilho(5)
        assertEquals(listOf(Comando.LUZ, Comando.BRILHO_MAIS), e.esvaziar().first)
        assertTrue(e.luzAcesa)
    }

    @Test
    fun `escolher velocidade com o vento parado liga antes`() {
        val e = Estado(vento = false).pedirVelocidade(Velocidade.FORTE)
        assertEquals(listOf(Comando.VENTO, Comando.VENTO_FORTE), e.fila)
    }

    @Test
    fun `desligar tudo e religar volta como estava`() {
        val antes = Estado(luz = true, vento = false)
        val desligado = antes.alternarTudo()
        assertFalse(desligado.algoLigado)
        val religado = desligado.alternarTudo()
        assertTrue(religado.luzAcesa)
        assertFalse(religado.ventando)
        assertEquals(listOf(Comando.POWER, Comando.POWER), religado.fila)
    }

    @Test
    fun `corrigir a tela nao manda sinal nenhum`() {
        val e = Estado()
        assertTrue(e.corrigirLuz().fila.isEmpty())
        assertTrue(e.corrigirVento().fila.isEmpty())
        assertTrue(e.corrigirTudo().fila.isEmpty())
        assertNotEquals(e.luzAcesa, e.corrigirLuz().luzAcesa)
        assertNotEquals(e.algoLigado, e.corrigirTudo().algoLigado)
    }
}
