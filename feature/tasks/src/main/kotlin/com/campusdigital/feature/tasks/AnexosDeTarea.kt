package com.campusdigital.feature.tasks

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.academico.tareas.ValidadorDeTarea
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/** Puente de archivos que la app conecta con el almacén cifrado (fase 6.12). */
class AccionesSobreArchivos(
    val importar: suspend (tareaId: String, uri: Uri, archivoId: String) -> Resultado<Anexo>,
    val abrir: suspend (archivoId: String) -> Resultado<Intent>,
    val borrar: suspend (tareaId: String, archivoId: String) -> Resultado<Unit>,
    val exportarPdf: (suspend (archivoId: String, destino: Uri) -> Resultado<Unit>)? = null,
)

/** Archivo elegido que se copiará al almacén cifrado cuando la tarea se guarde. */
internal data class ArchivoPendiente(
    val uri: String,
    val nombre: String,
    val tamanoBytes: Long,
    val id: String = UUID.randomUUID().toString(),
)

/**
 * Lista y edición de anexos dentro del editor de tareas (plan 6.12).
 *
 * Los enlaces se guardan con la tarea; los archivos elegidos se copian al
 * guardar, con los límites de `ValidadorDeTarea`. Las copias existentes se
 * abren en el visor externo y se eliminan con confirmación. Antes de abrir un
 * enlace se muestra su dominio.
 */
@Suppress("LongParameterList") // Lista, estado y callbacks del editor de anexos.
@Composable
internal fun SeccionDeAnexos(
    anexos: List<Anexo>,
    pendientes: List<ArchivoPendiente>,
    tareaId: String,
    acciones: AccionesSobreArchivos,
    alCambiarAnexos: (List<Anexo>) -> Unit,
    alCambiarPendientes: (List<ArchivoPendiente>) -> Unit,
    alAvisar: (String) -> Unit,
    puedeEditar: Boolean,
    alOcupar: (Boolean) -> Unit,
) {
    val contexto = LocalContext.current
    val ambito = rememberCoroutineScope()
    var dialogo by remember { mutableStateOf<DialogoDeAnexo?>(null) }
    val adjuntar =
        selectorDeAnexos(alOcupar, alAvisar) {
            elegirArchivo(it, pendientes, alCambiarPendientes, alAvisar)
        }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Anexos",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        if (anexos.isEmpty() && pendientes.isEmpty()) {
            Text(
                "Sin anexos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        anexos.forEach { anexo ->
            FilaDeAnexo(
                titulo = anexo.titulo ?: anexo.nombreArchivo ?: anexo.url.orEmpty(),
                detalle = detalleDeAnexo(anexo),
                alAbrir = {
                    abrirAnexo(
                        anexo = anexo,
                        contexto = contexto,
                        ambito = ambito,
                        acciones = acciones,
                        alPedirConfirmacion = { dialogo = DialogoDeAnexo.AbrirEnlace(anexo) },
                        alAvisar = alAvisar,
                    )
                },
                alQuitar = { dialogo = DialogoDeAnexo.Quitar(anexo) }.takeIf { puedeEditar },
            )
        }
        pendientes.forEach { archivo ->
            FilaDeAnexo(
                titulo = archivo.nombre,
                detalle = "Se adjuntará al guardar · ${tamanoLegible(archivo.tamanoBytes)}",
                alAbrir = null,
                alQuitar = { alCambiarPendientes(pendientes - archivo) }.takeIf { puedeEditar },
            )
        }
        if (puedeEditar) {
            BotonesDeAnexos(
                alAgregarEnlace = { dialogo = DialogoDeAnexo.AgregarEnlace },
                alAdjuntarArchivo = adjuntar,
            )
        }
    }

    dialogo?.let { actual ->
        DialogoDeAnexo(
            dialogo = actual,
            contexto = contexto,
            alCerrar = { dialogo = null },
            alAgregarEnlace = { url, titulo ->
                alCambiarAnexos(anexos + Anexo(TipoDeAnexo.ENLACE, titulo, url = url))
                dialogo = null
            },
            alQuitar = {
                quitarAnexo(it, tareaId, acciones, ambito, { anexo ->
                    alCambiarAnexos(anexos - anexo)
                }, alAvisar, alOcupar)
                dialogo = null
            },
            alAvisar = alAvisar,
        )
    }
}

@Composable
private fun selectorDeAnexos(
    alOcupar: (Boolean) -> Unit,
    alAvisar: (String) -> Unit,
    alLeer: (ArchivoPendiente?) -> Unit,
): () -> Unit {
    val contexto = LocalContext.current
    val ambito = rememberCoroutineScope()
    val selector =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            alOcupar(true)
            ambito.launch {
                try {
                    alLeer(withContext(Dispatchers.IO) { describirArchivo(contexto, uri) })
                } finally {
                    alOcupar(false)
                }
            }
        }
    return {
        try {
            selector.launch(arrayOf("application/pdf", "image/*"))
        } catch (_: ActivityNotFoundException) {
            alAvisar("No hay una aplicación para elegir archivos.")
        }
    }
}

@Composable
private fun BotonesDeAnexos(
    alAgregarEnlace: () -> Unit,
    alAdjuntarArchivo: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BotonCampus(texto = "Agregar enlace", onClick = alAgregarEnlace, tipo = TipoBoton.TEXTO)
        BotonCampus(texto = "Adjuntar archivo", onClick = alAdjuntarArchivo, tipo = TipoBoton.TEXTO)
    }
}

@Composable
private fun FilaDeAnexo(
    titulo: String,
    detalle: String,
    alAbrir: (() -> Unit)?,
    alQuitar: (() -> Unit)?,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(
                detalle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        if (alAbrir != null) {
            BotonCampus(texto = "Abrir", onClick = alAbrir, tipo = TipoBoton.TEXTO)
        }
        if (alQuitar != null) {
            BotonCampus(texto = "Quitar", onClick = alQuitar, tipo = TipoBoton.TEXTO)
        }
    }
}

/** Diálogo activo del editor de anexos. */
internal sealed interface DialogoDeAnexo {
    data object AgregarEnlace : DialogoDeAnexo

    data class AbrirEnlace(
        val anexo: Anexo,
    ) : DialogoDeAnexo

    data class Quitar(
        val anexo: Anexo,
    ) : DialogoDeAnexo
}

@Composable
private fun DialogoDeAnexo(
    dialogo: DialogoDeAnexo,
    contexto: Context,
    alCerrar: () -> Unit,
    alAgregarEnlace: (String, String?) -> Unit,
    alQuitar: (Anexo) -> Unit,
    alAvisar: (String) -> Unit,
) {
    when (dialogo) {
        DialogoDeAnexo.AgregarEnlace -> DialogoParaAgregarEnlace(alCerrar, alAgregarEnlace)
        is DialogoDeAnexo.AbrirEnlace -> {
            val url = dialogo.anexo.url.orEmpty()
            AlertDialog(
                onDismissRequest = alCerrar,
                title = { Text("Abrir enlace") },
                text = { Text("Vas a abrir ${dominioDe(url)} en el navegador.\n\n$url") },
                confirmButton = {
                    BotonCampus(
                        texto = "Abrir",
                        onClick = {
                            val intencion = Intent(Intent.ACTION_VIEW, Uri.parse(url).normalizeScheme())
                            abrirIntencion(contexto, intencion)?.let(alAvisar)
                            alCerrar()
                        },
                        tipo = TipoBoton.TEXTO,
                    )
                },
                dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCerrar, tipo = TipoBoton.TEXTO) },
            )
        }
        is DialogoDeAnexo.Quitar -> {
            AlertDialog(
                onDismissRequest = alCerrar,
                title = { Text("Quitar anexo") },
                text = {
                    Text(
                        if (dialogo.anexo.esEnlace) {
                            "Se quitará el enlace de la tarea."
                        } else {
                            "Se borrará la copia cifrada de la tarea."
                        },
                    )
                },
                confirmButton = {
                    BotonCampus(texto = "Quitar", onClick = { alQuitar(dialogo.anexo) }, tipo = TipoBoton.TEXTO)
                },
                dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCerrar, tipo = TipoBoton.TEXTO) },
            )
        }
    }
}

@Composable
private fun DialogoParaAgregarEnlace(
    alCerrar: () -> Unit,
    alAgregar: (String, String?) -> Unit,
) {
    var url by rememberSaveable { mutableStateOf("") }
    var titulo by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Agregar enlace") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        error = null
                    },
                    isError = error != null,
                    supportingText = error?.let { mensaje -> { Text(mensaje) } },
                    label = { Text("https://…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it.take(ValidadorDeTarea.TITULO_MAXIMO) },
                    label = { Text("Título (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            BotonCampus(
                texto = "Agregar",
                onClick = {
                    val limpia = url.trim()
                    error = ValidadorDeUrl.validar(limpia)?.mensaje
                    if (error == null) alAgregar(limpia, titulo.trim().takeIf(String::isNotEmpty))
                },
                tipo = TipoBoton.TEXTO,
                habilitado = url.isNotBlank(),
            )
        },
        dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCerrar, tipo = TipoBoton.TEXTO) },
    )
}

/** Agrega el archivo a la lista pendiente si es legible y respeta el límite. */
private fun elegirArchivo(
    archivo: ArchivoPendiente?,
    pendientes: List<ArchivoPendiente>,
    alCambiar: (List<ArchivoPendiente>) -> Unit,
    alAvisar: (String) -> Unit,
) {
    when {
        archivo == null -> alAvisar("No se pudo leer el archivo elegido.")
        archivo.tamanoBytes > ValidadorDeTarea.TAMANO_MAXIMO_ANEXO_BYTES ->
            alAvisar("Cada archivo puede pesar hasta 10 MB.")
        else -> alCambiar(pendientes + archivo)
    }
}

/** Abre un enlace tras confirmar su dominio o una copia con el visor externo. */
private fun abrirAnexo(
    anexo: Anexo,
    contexto: Context,
    ambito: CoroutineScope,
    acciones: AccionesSobreArchivos,
    alPedirConfirmacion: () -> Unit,
    alAvisar: (String) -> Unit,
) {
    if (anexo.esEnlace) {
        val url = anexo.url.orEmpty()
        val error = ValidadorDeUrl.validar(url)?.mensaje
        when {
            url.isBlank() -> alAvisar("El enlace no tiene dirección.")
            error != null -> alAvisar(error)
            else -> alPedirConfirmacion()
        }
        return
    }
    val id = anexo.archivoId
    if (id == null) {
        alAvisar("El archivo no está disponible.")
        return
    }
    ambito.launch {
        when (val resultado = acciones.abrir(id)) {
            is Resultado.Exito -> abrirIntencion(contexto, resultado.valor)?.let(alAvisar)
            is Resultado.Fallo -> alAvisar(resultado.error.mensaje)
        }
    }
}

/** Borra la copia cifrada y la saca de la lista visible. */
private fun quitarAnexo(
    anexo: Anexo,
    tareaId: String,
    acciones: AccionesSobreArchivos,
    ambito: CoroutineScope,
    alQuitar: (Anexo) -> Unit,
    alAvisar: (String) -> Unit,
    alOcupar: (Boolean) -> Unit,
) {
    val id = anexo.archivoId
    if (anexo.esEnlace || id == null) {
        alQuitar(anexo)
        return
    }
    alOcupar(true)
    ambito.launch {
        try {
            when (val resultado = acciones.borrar(tareaId, id)) {
                is Resultado.Exito -> alQuitar(anexo)
                is Resultado.Fallo -> alAvisar(resultado.error.mensaje)
            }
        } finally {
            alOcupar(false)
        }
    }
}

/** Nombre y tamaño que el proveedor del sistema declara para el archivo elegido. */
internal fun describirArchivo(
    contexto: Context,
    uri: Uri,
): ArchivoPendiente? {
    val cursor =
        try {
            contexto.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )
        } catch (_: Exception) {
            null
        } ?: return null
    return cursor.use { actual ->
        if (!actual.moveToFirst()) return@use null
        val nombre =
            actual.getString(0)?.trim()?.takeIf(String::isNotEmpty)
                ?: uri.lastPathSegment
                ?: "Archivo"
        val tamano = if (actual.isNull(1)) 0L else actual.getLong(1)
        ArchivoPendiente(uri.toString(), nombre, tamano)
    }
}

/** Abre una intención externa y devuelve el aviso cuando no hay app compatible. */
private fun abrirIntencion(
    contexto: Context,
    intencion: Intent,
): String? =
    try {
        contexto.startActivity(intencion)
        null
    } catch (_: ActivityNotFoundException) {
        "No hay una aplicación para abrir el anexo."
    } catch (_: SecurityException) {
        "No se pudo abrir el anexo."
    }

/** Dominio visible antes de abrir un enlace; vacío si la URL no lo trae. */
internal fun dominioDe(url: String): String = Uri.parse(url).host.orEmpty()

private fun detalleDeAnexo(anexo: Anexo): String =
    when (anexo.tipo) {
        TipoDeAnexo.ENLACE -> "Enlace · ${dominioDe(anexo.url.orEmpty())}"
        TipoDeAnexo.PDF -> "PDF · ${tamanoLegible(anexo.tamanoBytes)}"
        TipoDeAnexo.IMAGEN -> "Imagen · ${tamanoLegible(anexo.tamanoBytes)}"
    }

private fun tamanoLegible(bytes: Long): String =
    when {
        bytes <= 0 -> "tamaño desconocido"
        bytes >= TAMANO_MB -> "${bytes / TAMANO_MB} MB"
        else -> "${(bytes / TAMANO_KB).coerceAtLeast(1)} KB"
    }

private const val TAMANO_KB = 1024L
private const val TAMANO_MB = 1024L * 1024L
