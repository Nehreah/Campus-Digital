package com.campusdigital.feature.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.model.feed.AjustesDelFeed

/** Diálogo de preferencias por tipo de aviso e imágenes solo con Wi-Fi (plan 8.10 y 9.6). */
@Composable
internal fun DialogoAjustesFeed(
    ajustes: AjustesDelFeed,
    alCerrar: () -> Unit,
    alGuardar: (AjustesDelFeed) -> Unit,
) {
    var noticias by remember(ajustes) { mutableStateOf(ajustes.notificarNoticias) }
    var notificaciones by remember(ajustes) { mutableStateOf(ajustes.notificarNotificaciones) }
    var alertas by remember(ajustes) { mutableStateOf(ajustes.notificarAlertas) }
    var soloWifi by remember(ajustes) { mutableStateOf(ajustes.imagenesSoloWifi) }

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Ajustes de noticias") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilaInterruptor("Notificar noticias", noticias) { noticias = it }
                FilaInterruptor("Notificar avisos académicos", notificaciones) { notificaciones = it }
                FilaInterruptor("Notificar alertas", alertas) { alertas = it }
                FilaInterruptor("Descargar imágenes solo con Wi-Fi", soloWifi) { soloWifi = it }
            }
        },
        dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCerrar, tipo = TipoBoton.TEXTO) },
        confirmButton = {
            BotonCampus(
                texto = "Guardar",
                tipo = TipoBoton.TEXTO,
                onClick = {
                    alGuardar(
                        ajustes.copy(
                            notificarNoticias = noticias,
                            notificarNotificaciones = notificaciones,
                            notificarAlertas = alertas,
                            imagenesSoloWifi = soloWifi,
                        ),
                    )
                },
            )
        },
    )
}

@Composable
private fun FilaInterruptor(
    etiqueta: String,
    activo: Boolean,
    alCambiar: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = etiqueta, modifier = Modifier.weight(1f))
        Switch(checked = activo, onCheckedChange = alCambiar)
    }
}
