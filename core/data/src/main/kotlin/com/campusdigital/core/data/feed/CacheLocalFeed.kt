package com.campusdigital.core.data.feed

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.AnalizadorDeFeed
import com.campusdigital.core.domain.feed.FeedFirmado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_IMAGEN_BYTES
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_FEED_BYTES
import com.campusdigital.core.data.local.campo
import com.campusdigital.core.data.local.escribirAtomicoLocal
import com.campusdigital.core.data.local.leerLimitado
import com.campusdigital.core.data.local.respaldarAtomicoLocal
import java.io.DataOutputStream
import java.io.DataInputStream
import java.io.IOException
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import java.io.File
import java.security.MessageDigest

/** Último feed verificado guardado en caché local junto con su ETag HTTP. */
class EstadoCacheFeed(
    val feed: FeedFirmado,
    val bytesJson: ByteArray,
    val firmaBase64: String,
    val etag: String?,
    val origen: String? = null,
    val actualizadoEpochSeg: Long? = null,
    val recuperado: Boolean = false,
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
        origen: String? = null,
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
    private val archivoActivo = File(directorio, "feed.activo")
    private val archivoRespaldo = File(directorio, "feed.respaldo")
    private val carpetaImagenes = File(directorio, "img")

    override fun leerUltimoValido(
        claves: ClavesPublicasFeed,
        ahoraEpochSeg: Long,
    ): EstadoCacheFeed? {
        if (archivoActivo.exists() || archivoRespaldo.exists()) {
            val activo = leerPaquete(archivoActivo, claves, ahoraEpochSeg, false)
            val respaldo = leerPaquete(archivoRespaldo, claves, ahoraEpochSeg, true)
            return if (activo == null || (respaldo != null && respaldo.feed.version > activo.feed.version)) respaldo else activo
        }
        val bytesJson = archivoJson.leerLimitado(TAMANO_MAXIMO_FEED_BYTES) ?: return null
        val firmaTexto = archivoFirma.leerLimitado(MAX_META)?.decodeToString() ?: return null
        val feed = verificarYAnalizar(bytesJson, firmaTexto, claves, ahoraEpochSeg) ?: return null
        return EstadoCacheFeed(feed, bytesJson, firmaTexto, null)
    }

    private fun leerPaquete(archivo: File, claves: ClavesPublicasFeed, ahoraEpochSeg: Long, recuperado: Boolean): EstadoCacheFeed? {
        try {
            if (!archivo.isFile || archivo.length() > MAX_TOTAL) return null
            DataInputStream(archivo.inputStream().buffered()).use { entrada ->
                if (entrada.readInt() != MAGIC) return null
                val json = entrada.campo(TAMANO_MAXIMO_FEED_BYTES)
                val firma = entrada.campo(MAX_META).decodeToString()
                val etag = entrada.campo(MAX_META).decodeToString().ifBlank { null }
                val origen = entrada.campo(MAX_META).decodeToString().ifBlank { null }
                val fecha = entrada.readLong().takeIf { it in 1L..253402300799L }
                if (entrada.read() != -1) return null
                val feed = verificarYAnalizar(json, firma, claves, ahoraEpochSeg) ?: return null
                // No usar el ETag de un respaldo: la siguiente consulta debe ser completa.
                return EstadoCacheFeed(feed, json, firma, etag.takeUnless { recuperado }, origen, fecha, recuperado)
            }
        } catch (_: IOException) { return null } catch (_: SecurityException) { return null }
    }

    private fun verificarYAnalizar(
        bytesJson: ByteArray,
        firmaTexto: String,
        claves: ClavesPublicasFeed,
        ahoraEpochSeg: Long,
    ): FeedFirmado? {
        val firmaCruda = (DecodificadorFirmaBase64.decodificar(firmaTexto) as? Resultado.Exito)?.valor ?: return null
        val kidVerificado = claves.verificarSobreBytes(bytesJson, firmaCruda) ?: return null
        val feed = (AnalizadorDeFeed.analizar(bytesJson, ahoraEpochSeg, permitirExpiradoGuardado = true) as? Resultado.Exito)?.valor ?: return null
        return feed.takeIf { it.kid == kidVerificado }
    }

    override fun guardarValido(
        bytesJson: ByteArray,
        firmaBase64: String,
        etag: String?,
        origen: String?,
    ) {
        val fecha = System.currentTimeMillis()/1000L
        val escribir: (DataOutputStream) -> Unit = { salida ->
            salida.writeInt(MAGIC)
            salida.campo(bytesJson, TAMANO_MAXIMO_FEED_BYTES)
            salida.campo(firmaBase64.trim().encodeToByteArray(), MAX_META)
            salida.campo(etag.orEmpty().encodeToByteArray(), MAX_META)
            salida.campo(origen.orEmpty().encodeToByteArray(), MAX_META)
            salida.writeLong(fecha)
        }
        escribirAtomicoLocal(archivoActivo) { escribir(it) }
        respaldarAtomicoLocal(archivoRespaldo, escribir)
    }

    override fun imagenEnCache(sha256: String): ByteArray? {
        if (!PATRON_SHA.matches(sha256)) return null
        val archivo = File(carpetaImagenes, "$sha256.webp")
        if (!archivo.isFile) return null
        val bytes = archivo.leerLimitado(TAMANO_MAXIMO_IMAGEN_BYTES) ?: return null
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
        return try {
            escribirAtomicoLocal(File(carpetaImagenes, "$sha256.webp")) { it.write(bytes) }
            true
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    companion object {
        private const val MAGIC = 0x46454531
        private const val MAX_META = 4096
        private const val MAX_TOTAL = TAMANO_MAXIMO_FEED_BYTES + 3*MAX_META + 64L
        private val PATRON_SHA = Regex("^[0-9a-f]{64}$")

        fun sha256Hex(bytes: ByteArray): String =
            MessageDigest
                .getInstance("SHA-256")
                .digest(bytes)
                .joinToString("") { byte -> "%02x".format(byte) }
    }
}
