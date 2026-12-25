package com.campusdigital.actualizaciones

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion

/**
 * Aviso no intrusivo de actualización disponible con «Recordar más tarde»
 * y diálogo previo mostrando el dominio y el SHA-256 esperado (plan 8.11 y 10.1).
 */
@Composable
internal fun BannerActualizacionApp(
    estado: EstadoActualizacion,
    alRecordarMasTarde: (Int) -> Unit,
    alCompletarInstalacion: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val disponible = estado as? EstadoActualizacion.Disponible ?: return
    val manejadorEnlaces = LocalUriHandler.current
    var urlPendiente by remember { mutableStateOf<String?>(null) }

    urlPendiente?.let { url ->
        DialogoConfirmarDescarga(
            url = url,
            sha256 = disponible.sha256Apk,
            alCancelar = { urlPendiente = null },
            alConfirmar = {
                urlPendiente = null
                runCatching { manejadorEnlaces.openUri(url) }
            },
        )
    }

    TarjetaCampus(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Text(
            text = "Nueva versión v${disponible.versionNombre} disponible",
            style = MaterialTheme.typography.titleSmall,
        )
        if (disponible.notas.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = disponible.notas,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccionPrincipalBanner(
                disponible = disponible,
                alAbrirDescarga = { urlPendiente = it },
                alCompletarInstalacion = alCompletarInstalacion,
            )
            if (!disponible.critica) {
                BotonCampus(
                    texto = "Recordar más tarde",
                    onClick = { alRecordarMasTarde(disponible.versionCodigo) },
                    tipo = TipoBoton.TEXTO,
                )
            }
        }
    }
}

@Composable
private fun AccionPrincipalBanner(
    disponible: EstadoActualizacion.Disponible,
    alAbrirDescarga: (String) -> Unit,
    alCompletarInstalacion: (() -> Unit)?,
) {
    val texto =
        when {
            disponible.listaParaInstalar -> "Reiniciar e instalar"
            disponible.descargando -> "Descargando…"
            else -> "Actualizar"
        }
    BotonCampus(
        texto = texto,
        habilitado = !disponible.descargando,
        onClick = {
            val url = disponible.urlDescarga
            if (url != null) {
                alAbrirDescarga(url)
            } else {
                alCompletarInstalacion?.invoke()
            }
        },
        tipo = TipoBoton.PRIMARIO,
    )
}

@Composable
private fun DialogoConfirmarDescarga(
    url: String,
    sha256: String?,
    alCancelar: () -> Unit,
    alConfirmar: () -> Unit,
) {
    val dominio = remember(url) { runCatching { Uri.parse(url).host }.getOrNull().orEmpty().ifBlank { url } }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Abrir descarga externa") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Se abrirá en el navegador el sitio: $dominio")
                if (!sha256.isNullOrBlank()) {
                    Text(
                        text = "SHA-256 esperado del APK:\n$sha256",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCancelar, tipo = TipoBoton.TEXTO) },
        confirmButton = { BotonCampus(texto = "Abrir", onClick = alConfirmar, tipo = TipoBoton.TEXTO) },
    )
}
