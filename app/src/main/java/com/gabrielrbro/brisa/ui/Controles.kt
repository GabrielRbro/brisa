package com.gabrielrbro.brisa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.gabrielrbro.brisa.Central
import com.gabrielrbro.brisa.R
import com.gabrielrbro.brisa.ir.Estado
import com.gabrielrbro.brisa.ir.NIVEL_MAX
import com.gabrielrbro.brisa.ir.Velocidade
import com.gabrielrbro.brisa.nomeDaCor
import com.gabrielrbro.brisa.porcento

/** Os mesmos controles no app e no modal. */
@Composable
fun Controles(estado: Estado, modifier: Modifier = Modifier) {
    val corLuz = corDaLuz(estado.cor.alvo.toFloat())
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotaoLigavel(
                icone = R.drawable.ic_luz,
                titulo = "Luz",
                situacao = if (estado.luzAcesa) "Acesa" else "Apagada",
                ligado = estado.luzAcesa,
                cor = corLuz,
                aoTocar = { Central.mudar { alternarLuz() } },
                aoSegurar = { Central.mudar { corrigirLuz() } },
                modifier = Modifier.weight(1f),
            )
            BotaoLigavel(
                icone = R.drawable.ic_vento,
                titulo = "Vento",
                situacao = if (estado.ventando) estado.velocidade.rotulo else "Parado",
                ligado = estado.ventando,
                cor = Cores.Vento,
                aoTocar = { Central.mudar { alternarVento() } },
                aoSegurar = { Central.mudar { corrigirVento() } },
                modifier = Modifier.weight(1f),
            )
        }
        SliderDePassos(
            titulo = "Brilho",
            valor = estado.brilho.alvo,
            texto = porcento(estado.brilho.alvo),
            maximo = NIVEL_MAX,
            cor = corLuz,
            aoMudar = { n -> Central.mudar { pedirBrilho(n) } },
            ativo = estado.luzAcesa,
        )
        SliderDePassos(
            titulo = "Cor",
            valor = estado.cor.alvo,
            texto = nomeDaCor(estado.cor.alvo),
            maximo = NIVEL_MAX,
            cor = corLuz,
            trilha = GradienteDaCor,
            aoMudar = { n -> Central.mudar { pedirCor(n) } },
            ativo = estado.luzAcesa,
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Velocidade do vento", style = MaterialTheme.typography.labelLarge, color = Cores.Texto)
            Seletor(
                opcoes = Velocidade.entries.map { it.rotulo },
                escolhida = estado.velocidade.ordinal.takeIf { estado.ventando },
                cor = Cores.Vento,
                aoEscolher = { i -> Central.mudar { pedirVelocidade(Velocidade.entries[i]) } },
            )
        }
    }
}
