package com.campusdigital.platform.files

import android.content.ContentResolver
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.coroutines.coroutineContext

/** Selección SAF de un PDF o imagen sin solicitar acceso general al almacenamiento. */
fun crearSelectorDeAnexo(): Intent =
    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
        addCategory(Intent.CATEGORY_OPENABLE)
        type = "*/*"
        putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "image/*"))
    }

/** Contenido copiado del proveedor seleccionado; la plataforma detecta el tipo a partir de los bytes. */
class AnexoSeleccionado(
    val nombre: String,
    val mime: String,
    val datos: ByteArray,
)

/** Lee como máximo [limite] bytes, incluso si el proveedor omite o falsea el tamaño declarado. */
@Suppress("SwallowedException")
suspend fun leerAnexoSaf(
    contenido: ContentResolver,
    uri: Uri,
    limite: Int,
): Resultado<AnexoSeleccionado> =
    withContext(Dispatchers.IO) {
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext inaccesible()
        try {
            val datos =
                contenido.openInputStream(uri)?.use { entrada ->
                    val salida = ByteArrayOutputStream()
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        coroutineContext.ensureActive()
                        val leidos = entrada.read(buffer, 0, minOf(buffer.size, limite - salida.size() + 1))
                        if (leidos < 0) break
                        if (salida.size() + leidos > limite) {
                            return@withContext fallo("anexo_demasiado_grande", "Cada archivo puede pesar hasta 10 MB.")
                        }
                        salida.write(buffer, 0, leidos)
                    }
                    salida.toByteArray()
                } ?: return@withContext inaccesible()

            val mime =
                detectarMime(datos)
                    ?: return@withContext fallo("tipo_de_anexo_invalido", "Selecciona un PDF o una imagen compatible.")
            Resultado.Exito(AnexoSeleccionado(nombreDe(contenido, uri, mime), mime, datos))
        } catch (_: IOException) {
            inaccesible()
        } catch (_: SecurityException) {
            inaccesible()
        } catch (_: IllegalArgumentException) {
            inaccesible()
        }
    }

private fun detectarMime(datos: ByteArray): String? {
    val firmaPdf = "%PDF-".encodeToByteArray()
    if (datos.size >= firmaPdf.size && firmaPdf.indices.all { datos[it] == firmaPdf[it] }) {
        return "application/pdf"
    }
    val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(datos, 0, datos.size, opciones)
    return opciones.outMimeType?.takeIf { opciones.outWidth > 0 && opciones.outHeight > 0 && it.startsWith("image/") }
}

private fun nombreDe(
    contenido: ContentResolver,
    uri: Uri,
    mime: String,
): String {
    val nombre =
        contenido.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val columna = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && columna >= 0) cursor.getString(columna) else null
        }
    return nombre
        .orEmpty()
        .filterNot { it.isISOControl() || it == '/' || it == '\\' }
        .trim()
        .take(120)
        .ifBlank { "Adjunto.${mime.substringAfter('/')}" }
}

private fun inaccesible() = fallo("anexo_inaccesible", "No se pudo leer el archivo seleccionado.")

private fun fallo(
    codigo: String,
    mensaje: String,
) = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
