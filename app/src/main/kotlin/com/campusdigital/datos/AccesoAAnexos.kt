package com.campusdigital.datos

import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.common.resultado.map
import com.campusdigital.core.database.AlmacenDeAnexosSql
import com.campusdigital.core.domain.academico.tareas.ValidadorDeTarea
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.platform.files.leerAnexoSaf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.OutputStream

/** Puente entre el selector, la base cifrada y el visor externo. */
class AccesoAAnexos(
    private val contexto: Context,
    private val almacen: AlmacenDeAnexosSql,
) {
    /** Copia el archivo elegido y lo vincula a una tarea guardada. */
    suspend fun importar(
        tareaId: String,
        uri: Uri,
        archivoId: String,
    ): Resultado<Anexo> =
        when (
            val lectura =
                leerAnexoSaf(
                    contexto.contentResolver,
                    uri,
                    ValidadorDeTarea.TAMANO_MAXIMO_ANEXO_BYTES.toInt(),
                )
        ) {
            is Resultado.Fallo -> lectura
            is Resultado.Exito -> with(lectura.valor) { almacen.guardar(tareaId, nombre, mime, datos, archivoId) }
        }

    /** Prepara un permiso de lectura para el visor elegido por Android. */
    suspend fun abrirArchivo(id: String): Resultado<Intent> =
        almacen.ficha(id).map { ficha ->
            val uri =
                Uri
                    .Builder()
                    .scheme("content")
                    .authority("${contexto.packageName}.anexos")
                    .appendPath(id)
                    .build()
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, ficha.mime)
                clipData = ClipData.newRawUri("Adjunto", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    /** Borra la copia, sus metadatos y los fragmentos cifrados. */
    suspend fun borrarArchivo(
        tareaId: String,
        id: String,
    ): Resultado<Unit> = almacen.borrar(tareaId, id)

    /** Guarda una copia externa solo en el destino escogido explícitamente. */
    suspend fun exportarPdf(
        id: String,
        destino: Uri,
    ): Resultado<Unit> =
        withContext(Dispatchers.IO) {
            if (destino.scheme != ContentResolver.SCHEME_CONTENT) return@withContext falloDeExportacion()
            val ficha = almacen.ficha(id)
            if (ficha is Resultado.Fallo) return@withContext ficha
            if ((ficha as Resultado.Exito).valor.mime != "application/pdf") return@withContext falloDeExportacion()
            try {
                val salida =
                    contexto.contentResolver.openOutputStream(destino) ?: return@withContext falloDeExportacion()
                salida.use { copiarPdf(id, ficha.valor.tamano, it) }
            } catch (_: IOException) {
                falloDeExportacion()
            } catch (_: SecurityException) {
                falloDeExportacion()
            }
        }

    private suspend fun copiarPdf(
        id: String,
        tamano: Long,
        salida: OutputStream,
    ): Resultado<Unit> {
        val buffer = ByteArray(64 * 1024)
        var posicion = 0L
        while (posicion < tamano) {
            when (val lectura = almacen.leer(id, posicion, buffer, buffer.size)) {
                is Resultado.Fallo -> return lectura
                is Resultado.Exito -> {
                    if (lectura.valor <= 0) return falloDeExportacion()
                    salida.write(buffer, 0, lectura.valor)
                    posicion += lectura.valor
                }
            }
        }
        return Resultado.Exito(Unit)
    }

    /** Valida el enlace y entrega su dominio para que la interfaz lo muestre antes de abrirlo. */
    fun prepararEnlace(url: String): Resultado<EnlaceParaAbrir> {
        if (url.isBlank()) return Resultado.Fallo(ErrorDeOperacion("enlace_vacio", "El enlace no tiene dirección."))
        ValidadorDeUrl.validar(url)?.let { return Resultado.Fallo(it) }
        val uri = Uri.parse(url).normalizeScheme()
        return Resultado.Exito(EnlaceParaAbrir(requireNotNull(uri.host), Intent(Intent.ACTION_VIEW, uri)))
    }
}

private fun falloDeExportacion() =
    Resultado.Fallo(ErrorDeOperacion("exportacion_pdf_fallida", "No se pudo guardar el PDF en el destino elegido."))

/** Dominio visible para la confirmación y acción de apertura en el navegador externo. */
data class EnlaceParaAbrir(
    val dominio: String,
    val intencion: Intent,
)
