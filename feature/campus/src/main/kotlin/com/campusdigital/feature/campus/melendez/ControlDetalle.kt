package com.campusdigital.feature.campus.melendez

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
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
        BotonCampus(
            texto = "Importar melendez-v1.mbtiles · 2,28 MB",
            onClick = { importar.launch(arrayOf("*/*")) },
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado,
        )
    } else {
        BotonCampus(
            texto = if (activo) "Mostrar básico" else "Mostrar detalle",
            onClick = { cambiar(!activo) },
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado,
        )
        BotonCampus(
            texto = "Eliminar detalle local",
            onClick = { confirmar = true },
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado,
        )
    }
    if (confirmar) AlertDialog(
        onDismissRequest = { confirmar = false },
        title = { Text("¿Eliminar solo el detalle?") },
        text = { Text("El mapa básico, el horario y el directorio se conservan.") },
        confirmButton = {
            BotonCampus(
                texto = "Eliminar",
                tipo = TipoBoton.TEXTO,
                onClick = {
                    confirmar = false
                    operar { AlmacenPlano.borrar(ctx); null }
                },
            )
        },
        dismissButton = {
            BotonCampus(texto = "Cancelar", tipo = TipoBoton.TEXTO, onClick = { confirmar = false })
        },
    )
}
