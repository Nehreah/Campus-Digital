package com.campusdigital.feature.asuntos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIME_WORD = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
private const val PLANTILLA = "relatoria/relatoria_blanco.docx"

/** Guarda una copia editable mediante SAF, sin permisos generales de almacenamiento. */
@Composable
internal fun DescargaPlantillaRelatoria() {
    val contexto = LocalContext.current.applicationContext
    val ambito = rememberCoroutineScope()
    var ocupado by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_WORD)) { destino ->
        if (destino != null) {
            ocupado = true
            aviso = null
            ambito.launch {
                try {
                    withContext(Dispatchers.IO) {
                        contexto.assets.open(PLANTILLA).use { entrada ->
                            val salida = contexto.contentResolver.openOutputStream(destino, "w")
                                ?: error("Destino no disponible")
                            salida.use { entrada.copyTo(it) }
                        }
                    }
                    aviso = "Plantilla Word guardada."
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    aviso = "No se pudo guardar la plantilla. Comprueba el destino y vuelve a intentarlo."
                } finally {
                    ocupado = false
                }
            }
        } else {
            aviso = "Descarga cancelada."
        }
    }
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Relatoría de asamblea", style = MaterialTheme.typography.titleMedium)
        Text(
            "Formato Word editable. Incluye identificación, orden del día, acuerdos, votaciones y compromisos.",
            style = MaterialTheme.typography.bodyMedium,
        )
        BotonCampus(
            texto = if (ocupado) "Guardando…" else "Descargar plantilla Word (.docx)",
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado,
            modifier = Modifier.testTag("asamblea_descargar_plantilla"),
            onClick = {
                aviso = null
                try {
                    selector.launch("Relatoria_asamblea.docx")
                } catch (_: Exception) {
                    aviso = "No se pudo abrir el selector de archivos."
                }
            },
        )
        aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}
