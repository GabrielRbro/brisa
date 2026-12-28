package com.gabrielrbro.brisa.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.gabrielrbro.brisa.Central
import com.gabrielrbro.brisa.ui.BotaoTexto
import com.gabrielrbro.brisa.ui.Cores
import com.gabrielrbro.brisa.ui.SliderDePassos
import com.gabrielrbro.brisa.ui.TemaBrisa

/** Escolhe o que cada widget mostra. Abre segurando o widget na tela inicial. */
class ConfigWidgetActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val resposta = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_CANCELED, resposta)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val transparente = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(transparente, transparente)
        setContent {
            TemaBrisa {
                ConfigWidget(AparenciaWidget.ler(this, id)) { escolhida ->
                    escolhida.salvar(this, id)
                    BrisaWidget.atualizar(this, AppWidgetManager.getInstance(this), id)
                    setResult(RESULT_OK, resposta)
                    finish()
                }
            }
        }
    }
}

@Composable
private fun ConfigWidget(inicial: AparenciaWidget, salvar: (AparenciaWidget) -> Unit) {
    var aparencia by remember { mutableStateOf(inicial) }
    val estado by Central.estado.collectAsState()
    CompositionLocalProvider(LocalContentColor provides Cores.Texto) {
        Column(
            Modifier
                .fillMaxSize()
                .background(Cores.Noite)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Seu widget", style = MaterialTheme.typography.titleLarge)

            val linhas = aparencia.partes.size.coerceAtLeast(1)
            AndroidView(
                factory = { FrameLayout(it) },
                modifier = Modifier.fillMaxWidth().height((20 + linhas * 54).dp),
                update = { moldura ->
                    val vista = DesenhoWidget(moldura.context, estado, aparencia).montar(linhas, largo = true)
                    moldura.removeAllViews()
                    moldura.addView(vista.apply(moldura.context, moldura))
                },
            )
            Text(
                "Se o widget ficar pequeno, as últimas linhas somem primeiro.",
                style = MaterialTheme.typography.bodyMedium, color = Cores.Suave,
            )

            Parte.entries.forEach { parte ->
                val marcada = parte in aparencia.partes
                Row(
                    Modifier.fillMaxWidth().toggleable(marcada, role = Role.Switch) { ligar ->
                        val novas = if (ligar) aparencia.partes + parte else aparencia.partes - parte
                        if (novas.isNotEmpty()) aparencia = aparencia.copy(partes = novas)
                    }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(parte.rotulo, style = MaterialTheme.typography.titleMedium)
                        Text(parte.explicacao, style = MaterialTheme.typography.bodyMedium, color = Cores.Suave)
                    }
                    Switch(
                        marcada, null,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = Cores.Vento, checkedThumbColor = Cores.Noite,
                            uncheckedTrackColor = Cores.Vidro, uncheckedThumbColor = Cores.Suave,
                            uncheckedBorderColor = Cores.Suave,
                        ),
                    )
                }
            }

            SliderDePassos(
                titulo = "Fundo",
                valor = aparencia.opacidade / 10,
                texto = if (aparencia.opacidade < 10) "Transparente" else "${aparencia.opacidade / 10 * 10}%",
                maximo = 10,
                cor = Cores.Vento,
                aoMudar = { aparencia = aparencia.copy(opacidade = it * 10) },
            )

            BotaoTexto("Salvar widget", { salvar(aparencia) }, Modifier.fillMaxWidth(), destaque = true)
        }
    }
}
