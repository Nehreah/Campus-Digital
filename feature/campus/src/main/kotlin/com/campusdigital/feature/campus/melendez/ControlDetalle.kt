package com.campusdigital.feature.campus.melendez

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ControlDetalle(
    archivo: File?,
    activo: Boolean,
    cambiar: (Boolean) -> Unit,
    actualizar: (File?) -> Unit,
) {
    val ctx = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var mensaje by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    fun operar(accion: suspend () -> File?) {
        if (ocupado) return
        ocupado = true
        scope.launch {
            try {
                val nuevo = accion()
                actualizar(nuevo)
                cambiar(nuevo != null)
                mensaje = if (nuevo == null) "Se conserva el plano básico." else "Detalle verificado."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mensaje = "No se completó la operación. Comprueba el archivo y el espacio disponible."
            } finally {
                ocupado = false
            }
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) operar { AlmacenPlano.importar(ctx, uri) }
    }
    HorizontalDivider()
    Text("Cartografía · PsicoRuta 04", style = MaterialTheme.typography.titleMedium)
    Text("Fecha de levantamiento desconocida. Recorridos de referencia.")
    if (ocupado) LinearProgressIndicator()
    if (mensaje.isNotBlank()) Text(mensaje)
    if (archivo == null) {
        TextButton(onClick = { importar.launch(arrayOf("*/*")) }, enabled = !ocupado) {
            Text("Importar melendez-v1.mbtiles · 2,28 MB")
        }
    } else {
        TextButton(onClick = { cambiar(!activo) }, enabled = !ocupado) {
            Text(if (activo) "Mostrar básico" else "Mostrar detalle")
        }
        TextButton(onClick = { confirmar = true }, enabled = !ocupado) { Text("Eliminar detalle local") }
    }
    if (confirmar) AlertDialog(
        onDismissRequest = { confirmar = false },
        title = { Text("¿Eliminar solo el detalle?") },
        text = { Text("El mapa básico, el horario y el directorio se conservan.") },
        confirmButton = {
            TextButton(onClick = {
                confirmar = false
                operar { AlmacenPlano.borrar(ctx); null }
            }) { Text("Eliminar") }
        },
        dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
    )
}
