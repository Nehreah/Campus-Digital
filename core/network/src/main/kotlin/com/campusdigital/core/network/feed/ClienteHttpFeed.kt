package com.campusdigital.core.network.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_FEED_BYTES
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente HTTP estándar para el feed firmado (plan 8.10 y 9.4).
 *
 * Exige `https://` en producción, envía `If-None-Match` para evitar descargar
 * cuando el servidor responde 304, y corta la lectura si supera el límite.
 */
class ClienteHttpFeed internal constructor(
    private val soloHttps: Boolean,
    private val timeoutMs: Int = TIMEOUT_POR_DEFECTO_MS,
) : FuenteRemotaFeed {
    constructor(timeoutMs: Int = TIMEOUT_POR_DEFECTO_MS) : this(soloHttps = true, timeoutMs = timeoutMs)

    override suspend fun consultarFeed(
        urlJson: String,
        urlFirma: String,
        etagActual: String?,
    ): Resultado<RespuestaRemotaFeed> =
        withContext(Dispatchers.IO) {
            when (val resJson = descargar(urlJson, TAMANO_MAXIMO_FEED_BYTES, etagActual)) {
                is Resultado.Fallo -> resJson
                is Resultado.Exito -> completarConFirma(resJson.valor, urlFirma)
            }
        }

    override suspend fun descargarImagen(
        urlImagen: String,
        maximoBytes: Int,
    ): Resultado<ByteArray> =
        withContext(Dispatchers.IO) {
            when (val res = descargar(urlImagen, maximoBytes, etagActual = null)) {
                is Resultado.Fallo -> res
                is Resultado.Exito ->
                    when (val carga = res.valor) {
                        is DescargaHttp.SinCambios -> fallo("red_inesperada", "Respuesta 304 inesperada para imagen.")
                        is DescargaHttp.Datos -> Resultado.Exito(carga.bytes)
                    }
            }
        }

    private fun completarConFirma(
        descargaJson: DescargaHttp,
        urlFirma: String,
    ): Resultado<RespuestaRemotaFeed> {
        if (descargaJson is DescargaHttp.SinCambios) return Resultado.Exito(RespuestaRemotaFeed.SinCambios)
        val datos = descargaJson as DescargaHttp.Datos
        return when (val resFirma = descargar(urlFirma, TAMANO_MAXIMO_FIRMA_BYTES, etagActual = null)) {
            is Resultado.Fallo -> resFirma
            is Resultado.Exito -> {
                val datosFirma = resFirma.valor as? DescargaHttp.Datos ?: return fallo("red_inesperada", "Sin firma.")
                val textoFirma = datosFirma.bytes.decodeToString()
                Resultado.Exito(RespuestaRemotaFeed.Contenido(datos.bytes, textoFirma, datos.etag))
            }
        }
    }

    private fun descargar(
        url: String,
        maximoBytes: Int,
        etagActual: String?,
    ): Resultado<DescargaHttp> {
        val errorUrl = validarUrl(url)
        if (errorUrl != null) return Resultado.Fallo(errorUrl)
        return try {
            ejecutarPeticion(url, maximoBytes, etagActual)
        } catch (_: IOException) {
            fallo("red_io_fallida", "No se pudo conectar para actualizar el feed.")
        }
    }

    private fun ejecutarPeticion(
        url: String,
        maximoBytes: Int,
        etagActual: String?,
    ): Resultado<DescargaHttp> {
        val conexion = (URL(url).openConnection() as HttpURLConnection)
        return try {
            conexion.connectTimeout = timeoutMs
            conexion.readTimeout = timeoutMs
            conexion.instanceFollowRedirects = false
            conexion.requestMethod = "GET"
            if (!etagActual.isNullOrBlank()) conexion.setRequestProperty("If-None-Match", etagActual)

            when (val codigo = conexion.responseCode) {
                HttpURLConnection.HTTP_NOT_MODIFIED -> Resultado.Exito(DescargaHttp.SinCambios)
                HttpURLConnection.HTTP_OK -> leerRespuestaOk(conexion, maximoBytes)
                else -> fallo("red_http_$codigo", "El servidor respondió con estado $codigo.")
            }
        } finally {
            conexion.disconnect()
        }
    }

    private fun leerRespuestaOk(
        conexion: HttpURLConnection,
        maximoBytes: Int,
    ): Resultado<DescargaHttp> {
        val largoDeclarado = conexion.contentLengthLong
        if (largoDeclarado > maximoBytes) {
            return fallo("red_respuesta_demasiado_grande", "El archivo supera el máximo permitido.")
        }
        val bytes =
            conexion.inputStream.use { entrada -> leerAcotado(entrada, maximoBytes) }
                ?: return fallo("red_respuesta_demasiado_grande", "El archivo supera el máximo permitido.")
        return Resultado.Exito(DescargaHttp.Datos(bytes, conexion.getHeaderField("ETag")))
    }

    private fun leerAcotado(
        entrada: InputStream,
        maximoBytes: Int,
    ): ByteArray? {
        val salida = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val leidos = entrada.read(buffer)
            if (leidos < 0) break
            total += leidos
            if (total > maximoBytes) return null
            salida.write(buffer, 0, leidos)
        }
        return salida.toByteArray()
    }

    private fun validarUrl(url: String): ErrorDeOperacion? =
        if (url.isBlank()) {
            ErrorDeOperacion("url_invalida", "URL inválida.")
        } else if (soloHttps) {
            ValidadorDeUrl.validar(url)
        } else if (url.startsWith("http://") || url.startsWith("https://")) {
            null
        } else {
            ErrorDeOperacion("url_invalida", "URL inválida.")
        }

    private sealed interface DescargaHttp {
        data object SinCambios : DescargaHttp

        class Datos(
            val bytes: ByteArray,
            val etag: String?,
        ) : DescargaHttp
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))

    private companion object {
        const val TIMEOUT_POR_DEFECTO_MS = 15_000
        const val TAMANO_MAXIMO_FIRMA_BYTES = 1024
    }
}
