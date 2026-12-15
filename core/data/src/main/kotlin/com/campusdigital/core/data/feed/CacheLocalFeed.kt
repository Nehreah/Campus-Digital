package com.campusdigital.core.data.feed

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.AnalizadorDeFeed
import com.campusdigital.core.domain.feed.FeedFirmado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_IMAGEN_BYTES
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import java.io.File
import java.security.MessageDigest

/** Último feed verificado guardado en caché local junto con su ETag HTTP. */
class EstadoCacheFeed(
    val feed: FeedFirmado,
    val bytesJson: ByteArray,
    val firmaBase64: String,
    val etag: String?,
)

/** Contrato de persistencia local del último feed válido y sus imágenes WebP. */
interface CacheLocalFeed {
    fun leerUltimoValido(
        claves: ClavesPublicasFeed,
        ahoraEpochSeg: Long,
    ): EstadoCacheFeed?

    fun guardarValido(
        bytesJson: ByteArray,
        firmaBase64: String,
        etag: String?,
    )

    fun imagenEnCache(sha256: String): ByteArray?

    fun guardarImagenVerificada(
        sha256: String,
        bytes: ByteArray,
    ): Boolean
}

/**
 * Almacén en archivos privados con escritura atómica (temporal + reemplazo).
 *
 * Revalida firma y SHA-256 al leer para que una caché alterada en disco nunca
 * entregue contenido no verificado.
 */
class CacheArchivosFeed(
    private val directorio: File,
) : CacheLocalFeed {
    private val archivoJson = File(directorio, "ultimo-feed.json")
    private val archivoFirma = File(directorio, "ultimo-feed.json.sig")
    private val archivoEtag = File(directorio, "etag.txt")
    private val carpetaImagenes = File(directorio, "img")

    override fun leerUltimoValido(
        claves: ClavesPublicasFeed,
        ahoraEpochSeg: Long,
    ): EstadoCacheFeed? {
        if (!archivoJson.isFile || !archivoFirma.isFile) return null
        val bytesJson = runCatching { archivoJson.readBytes() }.getOrNull() ?: return null
        val firmaTexto = runCatching { archivoFirma.readText() }.getOrNull() ?: return null
        val feed = verificarYAnalizar(bytesJson, firmaTexto, claves, ahoraEpochSeg) ?: return null
        val etag = if (archivoEtag.isFile) runCatching { archivoEtag.readText().trim() }.getOrNull() else null
        return EstadoCacheFeed(feed, bytesJson, firmaTexto, etag?.ifBlank { null })
    }

    private fun verificarYAnalizar(
        bytesJson: ByteArray,
        firmaTexto: String,
        claves: ClavesPublicasFeed,
        ahoraEpochSeg: Long,
    ): FeedFirmado? {
        val firmaCruda = (DecodificadorFirmaBase64.decodificar(firmaTexto) as? Resultado.Exito)?.valor ?: return null
        val kidVerificado = claves.verificarSobreBytes(bytesJson, firmaCruda) ?: return null
        val feed = (AnalizadorDeFeed.analizar(bytesJson, ahoraEpochSeg) as? Resultado.Exito)?.valor ?: return null
        return feed.takeIf { it.kid == kidVerificado }
    }

    override fun guardarValido(
        bytesJson: ByteArray,
        firmaBase64: String,
        etag: String?,
    ) {
        directorio.mkdirs()
        escribirAtomico(archivoJson, bytesJson)
        escribirAtomico(archivoFirma, "${firmaBase64.trim()}\n".toByteArray())
        if (etag.isNullOrBlank()) {
            archivoEtag.delete()
        } else {
            escribirAtomico(archivoEtag, etag.trim().toByteArray())
        }
    }

    override fun imagenEnCache(sha256: String): ByteArray? {
        if (!PATRON_SHA.matches(sha256)) return null
        val archivo = File(carpetaImagenes, "$sha256.webp")
        if (!archivo.isFile) return null
        val bytes = runCatching { archivo.readBytes() }.getOrNull() ?: return null
        return if (bytes.size <= TAMANO_MAXIMO_IMAGEN_BYTES && sha256Hex(bytes) == sha256) bytes else null
    }

    override fun guardarImagenVerificada(
        sha256: String,
        bytes: ByteArray,
    ): Boolean {
        if (!PATRON_SHA.matches(sha256) || bytes.isEmpty() || bytes.size > TAMANO_MAXIMO_IMAGEN_BYTES) {
            return false
        }
        if (sha256Hex(bytes) != sha256) return false
        carpetaImagenes.mkdirs()
        escribirAtomico(File(carpetaImagenes, "$sha256.webp"), bytes)
        return true
    }

    private fun escribirAtomico(
        destino: File,
        contenido: ByteArray,
    ) {
        val temporal = File(destino.parentFile, "${destino.name}.tmp")
        temporal.writeBytes(contenido)
        if (!temporal.renameTo(destino)) {
            destino.writeBytes(contenido)
            temporal.delete()
        }
    }

    companion object {
        private val PATRON_SHA = Regex("^[0-9a-f]{64}$")

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest
                .getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { byte -> "%02x".format(byte) }
    }
}
