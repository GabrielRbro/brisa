package com.gabrielrbro.brisa.ui

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gabrielrbro.brisa.AtalhoTile
import com.gabrielrbro.brisa.Central
import com.gabrielrbro.brisa.R
import com.gabrielrbro.brisa.atualizacao.SituacaoAtualizacao
import com.gabrielrbro.brisa.widget.BrisaWidget

@Composable
fun Ajustes(situacao: SituacaoAtualizacao, aoVoltar: () -> Unit) {
    val contexto = LocalContext.current
    val intervalo by Central.intervalo.collectAsState()
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BotaoRedondo(R.drawable.ic_voltar, "Voltar", aoVoltar)
            Text("Ajustes", style = MaterialTheme.typography.titleLarge)
        }

        Secao("Controlar sem abrir o app") {
            Explicacao("O atalho fica na barra de cima, junto do Wi-Fi, e abre o painel por cima de qualquer tela.")
            BotaoTexto("Adicionar atalho na barra", { pedirAtalho(contexto) })
            Explicacao("No widget dá para mudar o tamanho e escolher o que aparece. Segure ele na tela inicial para editar.")
            BotaoTexto("Adicionar widget", { pedirWidget(contexto) })
        }

        Secao("Quando a tela e o ventilador não batem") {
            Explicacao(
                "O ventilador não responde ao celular, então usar o controle antigo faz o app perder a conta. " +
                    "Para acertar o brilho e a cor, recalibre: a luz vai até o limite e volta para onde estava.",
            )
            BotaoTexto("Recalibrar brilho e cor", { Central.mudar { recalibrar() } })
            Explicacao("Se um botão mostrar ligado e estiver desligado, segure ele. Isso corrige a tela sem mandar sinal.")
        }

        Secao("Pausa entre os toques") {
            Explicacao("Menos pausa deixa o slider mais rápido. Se a luz pular passos, aumente.")
            SliderDePassos(
                titulo = "Pausa",
                valor = intervalo / 20,
                texto = "$intervalo ms",
                maximo = Central.INTERVALO_MAX / 20,
                cor = Cores.Vento,
                aoMudar = { Central.mudarIntervalo(it * 20) },
            )
        }

        Secao("Atualizações") { SecaoAtualizacao(situacao) }
    }
}

@Composable
private fun Secao(titulo: String, conteudo: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = Cores.Texto)
        conteudo()
    }
}

@Composable
private fun Explicacao(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
}

private fun avisar(contexto: Context, texto: String) = Toast.makeText(contexto, texto, Toast.LENGTH_LONG).show()

private fun pedirAtalho(contexto: Context) {
    contexto.getSystemService(StatusBarManager::class.java).requestAddTileService(
        ComponentName(contexto, AtalhoTile::class.java),
        contexto.getString(R.string.app_name),
        Icon.createWithResource(contexto, R.drawable.ic_vento),
        contexto.mainExecutor,
    ) { resultado ->
        when (resultado) {
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> avisar(contexto, "Atalho adicionado")
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> avisar(contexto, "O atalho já está na barra")
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> Unit
            else -> avisar(contexto, "Puxe a barra de cima, toque em editar e arraste o Brisa para os atalhos")
        }
    }
}

private fun pedirWidget(contexto: Context) {
    val gerente = AppWidgetManager.getInstance(contexto)
    val pediu = gerente.isRequestPinAppWidgetSupported &&
        gerente.requestPinAppWidget(ComponentName(contexto, BrisaWidget::class.java), null, null)
    if (!pediu) avisar(contexto, "Segure um espaço vazio da tela inicial, abra os widgets e procure Brisa")
}
