package com.gabrielrbro.brisa.ir

/** Do mínimo ao máximo são 13 toques, tanto no brilho quanto na cor. */
const val NIVEL_MAX = 13

/** Toques a mais para garantir que a luz chegou mesmo no limite. */
private const val FOLGA = 2

/**
 * Um ajuste que o ventilador só entende como "sobe um" ou "desce um".
 *
 * O app não recebe resposta do ventilador, então guarda onde acha que está ([atual]) e
 * manda os toques que faltam até o [alvo]. Quando a posição é duvidosa ([certo] = false),
 * vai primeiro até um limite, onde a posição volta a ser conhecida, e conta de lá.
 */
data class Eixo(
    val atual: Int = NIVEL_MAX,
    val alvo: Int = atual,
    val certo: Boolean = true,
    val busca: Int = 0,
    val buscaSobe: Boolean = true,
    val reforco: Int = 0,
) {
    val parado: Boolean get() = busca == 0 && atual == alvo && reforco == 0

    fun pedir(nivel: Int): Eixo {
        val novo = nivel.coerceIn(0, NIVEL_MAX)
        return when {
            busca > 0 -> copy(alvo = novo)
            !certo -> copy(
                alvo = novo,
                busca = NIVEL_MAX + FOLGA,
                buscaSobe = novo > NIVEL_MAX / 2,
                reforco = 0,
            )
            novo == alvo -> this
            else -> copy(alvo = novo, reforco = 0)
        }
    }

    fun duvidar(): Eixo = copy(atual = alvo, certo = false, busca = 0, reforco = 0)

    /** Próximo toque: true sobe, false desce, null quando já chegou. */
    fun passo(): Pair<Boolean, Eixo>? = when {
        busca > 0 -> {
            val fim = busca == 1
            buscaSobe to copy(
                busca = busca - 1,
                atual = if (fim) (if (buscaSobe) NIVEL_MAX else 0) else atual,
                certo = fim,
            )
        }
        atual != alvo -> {
            val sobe = alvo > atual
            val novo = if (sobe) atual + 1 else atual - 1
            val noLimite = novo == alvo && (novo == 0 || novo == NIVEL_MAX)
            sobe to copy(atual = novo, reforco = if (noLimite) FOLGA else 0)
        }
        reforco > 0 -> (atual == NIVEL_MAX) to copy(reforco = reforco - 1)
        else -> null
    }
}

enum class Velocidade(val rotulo: String, val comando: Comando) {
    FRACO("Fraco", Comando.VENTO_FRACO),
    MEDIO("Médio", Comando.VENTO_MEDIO),
    FORTE("Forte", Comando.VENTO_FORTE),
}

/** Tudo que o app sabe sobre o ventilador, mais os comandos que ainda faltam mandar. */
data class Estado(
    val ligado: Boolean = true,
    val luz: Boolean = true,
    val vento: Boolean = true,
    val velocidade: Velocidade = Velocidade.FRACO,
    val brilho: Eixo = Eixo(),
    val cor: Eixo = Eixo(),
    val fila: List<Comando> = emptyList(),
) {
    val luzAcesa: Boolean get() = ligado && luz
    val ventando: Boolean get() = ligado && vento
    val algoLigado: Boolean get() = luzAcesa || ventando
    val ocupado: Boolean get() = fila.isNotEmpty() || !brilho.parado || !cor.parado

    fun alternarTudo(): Estado = when {
        algoLigado -> copy(ligado = false)
        luz || vento -> copy(ligado = true)
        else -> copy(ligado = true, luz = true, vento = true)
    }.mandar(Comando.POWER)

    fun alternarLuz(): Estado = corrigirLuz().mandar(Comando.LUZ)

    fun alternarVento(): Estado = corrigirVento().mandar(Comando.VENTO)

    /** Só muda o que aparece na tela, para quando ela ficou diferente do ventilador. */
    fun corrigirTudo(): Estado = alternarTudo().copy(fila = fila)

    fun corrigirLuz(): Estado =
        if (ligado) copy(luz = !luz) else copy(ligado = true, luz = true, vento = false)

    fun corrigirVento(): Estado =
        if (ligado) copy(vento = !vento) else copy(ligado = true, vento = true, luz = false)

    fun pedirVelocidade(nova: Velocidade): Estado =
        comVento().copy(velocidade = nova).mandar(nova.comando)

    fun pedirBrilho(nivel: Int): Estado = comLuz().run { copy(brilho = brilho.pedir(nivel)) }

    fun pedirCor(nivel: Int): Estado = comLuz().run { copy(cor = cor.pedir(nivel)) }

    /** O botão M troca a luz para um modo que o app não tem como ler, então a posição vira dúvida. */
    fun trocarModo(): Estado = comLuz()
        .run { copy(brilho = brilho.duvidar(), cor = cor.duvidar()) }
        .mandar(Comando.MODO)

    fun recalibrar(): Estado = comLuz().run {
        copy(
            brilho = brilho.duvidar().pedir(brilho.alvo),
            cor = cor.duvidar().pedir(cor.alvo),
        )
    }

    /** Tira o próximo comando a transmitir. Botões vêm antes dos ajustes de brilho e cor. */
    fun proximo(): Pair<Comando, Estado>? {
        fila.firstOrNull()?.let { return it to copy(fila = fila.drop(1)) }
        brilho.passo()?.let { (sobe, eixo) ->
            return (if (sobe) Comando.BRILHO_MAIS else Comando.BRILHO_MENOS) to copy(brilho = eixo)
        }
        cor.passo()?.let { (sobe, eixo) ->
            return (if (sobe) Comando.MAIS_FRIA else Comando.MAIS_QUENTE) to copy(cor = eixo)
        }
        return null
    }

    private fun mandar(comando: Comando) = copy(fila = fila + comando)
    private fun comLuz() = if (luzAcesa) this else alternarLuz()
    private fun comVento() = if (ventando) this else alternarVento()
}
