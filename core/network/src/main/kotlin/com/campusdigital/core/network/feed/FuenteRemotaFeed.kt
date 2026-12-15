package com.campusdigital.core.network.feed

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_IMAGEN_BYTES

/** Resultado de consultar el feed remoto respetando caché condicional HTTP. */
sealed interface RespuestaRemotaFeed {
    /** El servidor devolvió HTTP 304 Not Modified; no se descargaron datos. */
    data object SinCambios : RespuestaRemotaFeed

    /** Carga cruda del feed y su firma separada antes de verificar Ed25519. */
    class Contenido(
        val bytesJson: ByteArray,
        val firmaBase64: String,
        val etag: String?,
    ) : RespuestaRemotaFeed
}

/**
 * Contrato de red para descargar el feed firmado y sus imágenes (plan 9.1 y 9.4).
 *
 * Solo admite URLs HTTPS y acota el tamaño de respuesta para evitar descargas
 * descontroladas antes de verificar la firma Ed25519 o el SHA-256.
 */
interface FuenteRemotaFeed {
    suspend fun consultarFeed(
        urlJson: String,
        urlFirma: String,
        etagActual: String? = null,
    ): Resultado<RespuestaRemotaFeed>

    suspend fun descargarImagen(
        urlImagen: String,
        maximoBytes: Int = TAMANO_MAXIMO_IMAGEN_BYTES,
    ): Resultado<ByteArray>

    suspend fun descargarArchivo(
        urlArchivo: String,
        maximoBytes: Int,
    ): Resultado<ByteArray> = descargarImagen(urlArchivo, maximoBytes)
}
