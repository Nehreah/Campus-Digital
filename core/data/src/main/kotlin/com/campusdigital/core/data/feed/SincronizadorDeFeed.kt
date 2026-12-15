package com.campusdigital.core.data.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.AnalizadorDeFeed
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.FeedFirmado
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.feed.ValidadorDeFeed
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed

/** Ubicación de un servidor o espejo que aloja `feed.json`, `.sig` e `img/`. */
data class OrigenDeFeed(
    val urlBase: String,
) {
    val urlJson: String get() = "${urlBase.trimEnd('/')}/feed.json"
    val urlFirma: String get() = "${urlBase.trimEnd('/')}/feed.json.sig"

    fun urlImagen(archivoRelativo: String): String = "${urlBase.trimEnd('/')}/${archivoRelativo.trimStart('/')}"
}

/** Resultado de sincronizar el feed contra red y caché local (plan 9.4). */
data class ResultadoSincronizacionFeed(
    val feed: FeedFirmado,
    val vigentes: List<EntradaFeed>,
    val nuevasEntradas: List<EntradaFeed>,
    val desdeCache: Boolean,
)

/**
 * Descarga, verifica firma Ed25519 antes de analizar, exige versión monótona y
 * conserva el último feed válido en caché ante cualquier fallo o firma falsa.
 */
class SincronizadorDeFeed(
    private val fuente: FuenteRemotaFeed,
    private val cache: CacheLocalFeed,
    private val claves: ClavesPublicasFeed,
    private val origenes: List<OrigenDeFeed>,
) {
    init {
        require(origenes.isNotEmpty()) { "Debe configurarse al menos un origen para el feed." }
    }

    suspend fun sincronizar(ahoraEpochSeg: Long): Resultado<ResultadoSincronizacionFeed> {
        val previo = cache.leerUltimoValido(claves, ahoraEpochSeg)
        var ultimoError: ErrorDeOperacion? = null

        for (origen in origenes) {
            when (val consulta = fuente.consultarFeed(origen.urlJson, origen.urlFirma, previo?.etag)) {
                is Resultado.Fallo -> ultimoError = consulta.error
                is Resultado.Exito -> {
                    val procesado = procesarRespuesta(consulta.valor, previo, ahoraEpochSeg)
                    if (procesado is Resultado.Exito) return procesado
                    ultimoError = (procesado as Resultado.Fallo).error
                }
            }
        }
        return Resultado.Fallo(ultimoError ?: errorFeed("feed_sin_origen", "No se pudo actualizar el feed."))
    }

    /** Lee la última copia válida en caché sin tocar la red (modo sin conexión). */
    fun leerSoloCache(ahoraEpochSeg: Long): ResultadoSincronizacionFeed? {
        val previo = cache.leerUltimoValido(claves, ahoraEpochSeg) ?: return null
        return ResultadoSincronizacionFeed(
            feed = previo.feed,
            vigentes = ValidadorDeFeed.filtrarVigentes(previo.feed, ahoraEpochSeg),
            nuevasEntradas = emptyList(),
            desdeCache = true,
        )
    }

    /**
     * Obtiene la imagen WebP de una entrada verificando su SHA-256 antes de
     * guardarla o entregarla.
     */
    suspend fun obtenerImagen(
        imagen: ImagenFeed,
        permitirDescarga: Boolean,
    ): Resultado<ByteArray> {
        cache.imagenEnCache(imagen.sha256)?.let { return Resultado.Exito(it) }
        if (!permitirDescarga) return Resultado.Fallo(errorFeed("imagen_solo_wifi", "Imagen pendiente de Wi-Fi."))

        var ultimoError: ErrorDeOperacion? = null
        for (origen in origenes) {
            when (val descarga = fuente.descargarImagen(origen.urlImagen(imagen.archivo), imagen.bytes)) {
                is Resultado.Fallo -> ultimoError = descarga.error
                is Resultado.Exito -> {
                    if (cache.guardarImagenVerificada(imagen.sha256, descarga.valor)) {
                        return Resultado.Exito(descarga.valor)
                    }
                    ultimoError = errorFeed("imagen_hash_invalido", "El hash de la imagen no coincide.")
                }
            }
        }
        return Resultado.Fallo(ultimoError ?: errorFeed("imagen_no_disponible", "No se pudo descargar la imagen."))
    }

    private fun procesarRespuesta(
        respuesta: RespuestaRemotaFeed,
        previo: EstadoCacheFeed?,
        ahoraEpochSeg: Long,
    ): Resultado<ResultadoSincronizacionFeed> {
        if (respuesta is RespuestaRemotaFeed.SinCambios) {
            return if (previo != null) {
                Resultado.Exito(
                    ResultadoSincronizacionFeed(
                        feed = previo.feed,
                        vigentes = ValidadorDeFeed.filtrarVigentes(previo.feed, ahoraEpochSeg),
                        nuevasEntradas = emptyList(),
                        desdeCache = true,
                    ),
                )
            } else {
                Resultado.Fallo(errorFeed("feed_cache_ausente", "El servidor devolvió 304 sin caché previa."))
            }
        }
        return validarYGuardarNuevo(respuesta as RespuestaRemotaFeed.Contenido, previo, ahoraEpochSeg)
    }

    private fun validarYGuardarNuevo(
        contenido: RespuestaRemotaFeed.Contenido,
        previo: EstadoCacheFeed?,
        ahoraEpochSeg: Long,
    ): Resultado<ResultadoSincronizacionFeed> {
        val firmaCruda =
            when (val dec = DecodificadorFirmaBase64.decodificar(contenido.firmaBase64)) {
                is Resultado.Fallo -> return dec
                is Resultado.Exito -> dec.valor
            }
        val kidVerificado =
            claves.verificarSobreBytes(contenido.bytesJson, firmaCruda)
                ?: return Resultado.Fallo(errorFeed("firma_feed_invalida", "La firma Ed25519 del feed no es válida."))
        val feed =
            when (val analisis = AnalizadorDeFeed.analizar(contenido.bytesJson, ahoraEpochSeg, previo?.feed?.version)) {
                is Resultado.Fallo -> return analisis
                is Resultado.Exito -> analisis.valor
            }
        if (feed.kid != kidVerificado) {
            return Resultado.Fallo(errorFeed("feed_kid_no_coincide", "El kid del feed no coincide con la firma."))
        }
        cache.guardarValido(contenido.bytesJson, contenido.firmaBase64, contenido.etag)
        val entradasPrevias = previo?.feed?.entradas.orEmpty()
        val idsPrevios = entradasPrevias.mapTo(hashSetOf()) { it.id }
        val nuevas = feed.entradas.filter { it.id !in idsPrevios }
        return Resultado.Exito(
            ResultadoSincronizacionFeed(
                feed = feed,
                vigentes = ValidadorDeFeed.filtrarVigentes(feed, ahoraEpochSeg),
                nuevasEntradas = nuevas,
                desdeCache = false,
            ),
        )
    }

    private fun errorFeed(
        codigo: String,
        mensaje: String,
    ): ErrorDeOperacion = ErrorDeOperacion(codigo = codigo, mensaje = mensaje)
}
