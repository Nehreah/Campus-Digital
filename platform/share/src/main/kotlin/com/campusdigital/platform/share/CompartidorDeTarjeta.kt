package com.campusdigital.platform.share

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Comparte datos con otras apps mediante el menú del sistema (plan 8.1 y 8.9).
 *
 * El PNG se escribe en la caché privada y se entrega con una URI temporal de
 * [FileProvider]. No se guarda en la galería ni se necesita permiso de
 * almacenamiento: la copia desaparece al limpiar la caché o al desinstalar.
 */
class CompartidorDeTarjeta(
    private val contexto: Context,
) {
    /** Escribe el PNG en la caché y devuelve la URI temporal para compartirlo. */
    suspend fun guardarImagen(bitmap: Bitmap): Resultado<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val carpeta = File(contexto.cacheDir, CARPETA).apply { mkdirs() }
                val archivo = File(carpeta, NOMBRE_DE_ARCHIVO)
                val escrita =
                    archivo.outputStream().use { salida ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, CALIDAD_PNG, salida)
                    }
                if (!escrita) {
                    fallo(tarjetaNoCodificada)
                } else {
                    Resultado.Exito(uriDeArchivo(archivo))
                }
            } catch (_: IOException) {
                fallo(tarjetaNoGuardada)
            } catch (_: IllegalArgumentException) {
                fallo(tarjetaNoGuardada)
            }
        }

    /** Intención para compartir la tarjeta como imagen PNG. */
    fun intencionDeImagen(uri: Uri): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = MIME_PNG
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, TITULO)
            clipData = ClipData.newRawUri(TITULO, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    /** Intención para compartir la tarjeta como texto plano. */
    fun intencionDeTexto(texto: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = MIME_TEXTO
            putExtra(Intent.EXTRA_TEXT, texto)
            putExtra(Intent.EXTRA_TITLE, TITULO)
        }

    /** Escribe la vCard en la caché y devuelve la URI temporal del `.vcf`. */
    suspend fun guardarContacto(texto: String): Resultado<Uri> =
        withContext(Dispatchers.IO) {
            try {
                val carpeta = File(contexto.cacheDir, CARPETA).apply { mkdirs() }
                val archivo = File(carpeta, NOMBRE_DE_CONTACTO)
                archivo.writeText(texto, Charsets.UTF_8)
                Resultado.Exito(uriDeArchivo(archivo))
            } catch (_: IOException) {
                fallo(contactoNoGuardado)
            } catch (_: IllegalArgumentException) {
                fallo(contactoNoGuardado)
            }
        }

    /** Intención para compartir la tarjeta de contacto como archivo `.vcf`. */
    fun intencionDeContacto(uri: Uri): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = MIME_VCARD
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, TITULO_CONTACTO)
            clipData = ClipData.newRawUri(TITULO_CONTACTO, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    /** Abre la vCard en la app de contactos si existe, o en el selector. */
    fun abrirContacto(uri: Uri): Resultado<Unit> =
        try {
            val ver =
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, MIME_VCARD)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            contexto.startActivity(ver)
            Resultado.Exito(Unit)
        } catch (_: ActivityNotFoundException) {
            abrirSelector(intencionDeContacto(uri))
        }

    /** Abre el selector del sistema con la intención indicada. */
    fun abrirSelector(intencion: Intent): Resultado<Unit> =
        try {
            val selector =
                Intent.createChooser(intencion, TITULO_SELECTOR).apply {
                    // Algunos destinatarios pierden el permiso al pasar por el selector.
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            contexto.startActivity(selector)
            Resultado.Exito(Unit)
        } catch (_: ActivityNotFoundException) {
            fallo(sinAplicacion)
        }

    private fun fallo(error: ErrorDeOperacion): Resultado.Fallo = Resultado.Fallo(error)

    private fun uriDeArchivo(archivo: File): Uri =
        FileProvider.getUriForFile(
            contexto,
            "${contexto.packageName}.$AUTORIDAD",
            archivo,
        )

    private companion object {
        const val CARPETA = "compartir"
        const val NOMBRE_DE_ARCHIVO = "tarjeta-estudiantil.png"
        const val NOMBRE_DE_CONTACTO = "tarjeta-estudiantil.vcf"
        const val AUTORIDAD = "compartir"
        const val MIME_PNG = "image/png"
        const val MIME_TEXTO = "text/plain"
        const val MIME_VCARD = "text/x-vcard"
        const val TITULO = "Tarjeta estudiantil"
        const val TITULO_CONTACTO = "Contacto de CampusDigital"
        const val TITULO_SELECTOR = "Compartir tarjeta"
        const val CALIDAD_PNG = 100

        val tarjetaNoCodificada =
            ErrorDeOperacion(
                codigo = "tarjeta_no_codificada",
                mensaje = "No se pudo preparar la imagen de la tarjeta.",
            )
        val tarjetaNoGuardada =
            ErrorDeOperacion(
                codigo = "tarjeta_no_guardada",
                mensaje = "No se pudo guardar la copia temporal de la tarjeta.",
            )
        val contactoNoGuardado =
            ErrorDeOperacion(
                codigo = "contacto_no_guardado",
                mensaje = "No se pudo guardar la tarjeta de contacto.",
            )
        val sinAplicacion =
            ErrorDeOperacion(
                codigo = "sin_app_para_compartir",
                mensaje = "No hay una aplicación disponible para compartir.",
            )
    }
}
