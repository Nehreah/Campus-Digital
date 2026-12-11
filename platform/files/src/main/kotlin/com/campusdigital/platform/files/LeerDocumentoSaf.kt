package com.campusdigital.platform.files

import android.content.ContentResolver
import android.net.Uri
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/** Consume el documento seleccionado con permiso temporal, sin copiarlo a disco. */
@Suppress("SwallowedException")
suspend fun <T> leerDocumentoSaf(
    contenido: ContentResolver,
    uri: Uri,
    leer: suspend (InputStream) -> Resultado<T>,
): Resultado<T> =
    withContext(Dispatchers.IO) {
        try {
            contenido.openInputStream(uri)?.use { leer(it) } ?: falloDeLectura()
        } catch (error: IOException) {
            falloDeLectura()
        } catch (error: SecurityException) {
            falloDeLectura()
        }
    }

private fun falloDeLectura(): Resultado.Fallo =
    Resultado.Fallo(ErrorDeOperacion("pdf_inaccesible", "No se pudo abrir el PDF seleccionado."))
