package com.campusdigital.core.data.objetos

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.objetos.*
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class LecturaObjetos internal constructor(
    val catalogo: CatalogoObjetos,
    val desdeCache: Boolean,
    val advertencia: String?,
    private val imagenes: Map<String, ByteArray>,
) {
    fun imagen(sha256: String): ByteArray? = imagenes[sha256]?.copyOf()
}

private class PaqueteObjetos(
    val json: ByteArray,
    val firma: String,
    val imagenes: Map<String, ByteArray>,
    val etag: String?,
    val origen: String,
)

/** Instancia única por caché privada; sin publicación parcial, ni aceptación de firmas de otras claves. */
class RepositorioObjetos(
    private val fuente: FuenteRemotaFeed,
    private val claves: ClavesPublicasFeed,
    private val urlBase: String,
    directorioPrivado: File,
) {
    private val archivo = File(directorioPrivado, "objetos-v1.cache")
    private val mutex = Mutex()

    init { require(urlBase.startsWith("https://") && ValidadorDeUrl.validar(urlBase) == null && !urlBase.contains('?') && !urlBase.contains('#')) }

    suspend fun leerSoloCache(ahora: Long): LecturaObjetos? = withContext(Dispatchers.IO) {
        mutex.withLock { lectura(leer(), ahora, true, null) }
    }

    suspend fun sincronizar(ahora: Long, permitirImagenes: Boolean): Resultado<LecturaObjetos> =
        withContext(Dispatchers.IO) {
            mutex.withLock { actualizar(ahora, permitirImagenes) }
        }

    private suspend fun actualizar(ahora: Long, permitirImagenes: Boolean): Resultado<LecturaObjetos> {
        val previo = leer()
        fun respaldo(codigo: String): Resultado<LecturaObjetos> =
            lectura(previo, ahora, true, codigo)?.let { Resultado.Exito(it) }
                ?: Resultado.Fallo(ErrorDeOperacion(codigo, "No hay un catálogo de objetos válido disponible."))
        val base = urlBase.trimEnd('/')
        val previoVigente = lectura(previo, ahora, true, null)
        val etag = previo?.takeIf { it.origen == base && previoVigente != null }?.etag
        val consulta = (fuente.consultarFeed("$base/$ARCHIVO_OBJETOS", "$base/$ARCHIVO_OBJETOS.sig", etag) as? Resultado.Exito)
            ?.valor ?: return respaldo("objetos_red")
        if (consulta is RespuestaRemotaFeed.SinCambios) {
            return if (etag != null && previoVigente != null) Resultado.Exito(previoVigente)
                else respaldo("objetos_304_sin_cache")
        }
        val respuesta = consulta as RespuestaRemotaFeed.Contenido
        val catalogo = verificar(respuesta.bytesJson, respuesta.firmaBase64, ahora) ?: return respaldo("objetos_firma_o_esquema")
        // Aun caducado, el último paquete auténtico conserva su versión como suelo de actualización.
        val versionPrevia = previo?.let { verificar(it.json, it.firma, Long.MIN_VALUE)?.version }
        if (versionPrevia != null && catalogo.version <= versionPrevia) {
            // Permite reparar una caché de imágenes dañada solo con el mismo JSON auténtico.
            if (catalogo.version != versionPrevia || previo?.json?.contentEquals(respuesta.bytesJson) != true) {
                return respaldo("objetos_version")
            }
            if (previoVigente != null) return Resultado.Exito(previoVigente)
        }
        val imagenes = linkedMapOf<String, ByteArray>()
        for (img in catalogo.imagenes) {
            val existente = previo?.imagenes?.get(img.sha256)?.takeIf { validaImagen(img, it) }
            val bytes = existente ?: if (permitirImagenes) {
                (fuente.descargarImagen("$base/${img.archivo}", img.bytes) as? Resultado.Exito)?.valor
            } else null
            if (bytes == null || !validaImagen(img, bytes)) return respaldo("objetos_imagen_no_verificada")
            imagenes[img.sha256] = bytes
        }
        val paquete = PaqueteObjetos(respuesta.bytesJson, respuesta.firmaBase64, imagenes, respuesta.etag?.takeIf(::etagValido), base)
        val lectura = lectura(paquete, ahora, false, null) ?: return respaldo("objetos_paquete_invalido")
        if (!guardar(paquete)) return respaldo("objetos_cache_escritura")
        return Resultado.Exito(lectura)
    }

    private fun verificar(json: ByteArray, firma: String, ahora: Long): CatalogoObjetos? {
        if (json.size !in 1..MAX_BYTES_OBJETOS || firma.length !in 1..1024) return null
        val cruda = (DecodificadorFirmaBase64.decodificar(firma) as? Resultado.Exito)?.valor ?: return null
        val kid = claves.verificarSobreBytes(json, cruda) ?: return null
        return (AnalizadorObjetos.analizar(json, ahora) as? Resultado.Exito)?.valor?.takeIf { it.kid == kid }
    }

    private fun validaImagen(img: ImagenFeed, bytes: ByteArray): Boolean =
        bytes.size == img.bytes && esWebPObjeto(bytes) && CacheArchivosFeed.sha256Hex(bytes) == img.sha256

    private fun lectura(paquete: PaqueteObjetos?, ahora: Long, cache: Boolean, aviso: String?): LecturaObjetos? {
        paquete ?: return null
        val catalogo = verificar(paquete.json, paquete.firma, ahora) ?: return null
        if (paquete.imagenes.size != catalogo.imagenes.size || catalogo.imagenes.any { img ->
            paquete.imagenes[img.sha256]?.let { validaImagen(img, it) } != true
        }) return null
        return LecturaObjetos(catalogo, cache, aviso, paquete.imagenes)
    }

    private fun etagValido(valor: String): Boolean = valor.length in 1..512 && valor.all { it.code in 32..126 }

    private fun leer(): PaqueteObjetos? = try {
        if (!archivo.isFile || archivo.length() !in 1L..MAX_BYTES_PAQUETE_OBJETOS.toLong()) null else
            DataInputStream(archivo.inputStream().buffered()).use { entrada ->
                require(entrada.readInt() == 1)
                fun bytes(max: Int): ByteArray {
                    val n = entrada.readInt(); require(n in 1..max)
                    return ByteArray(n).also { entrada.readFully(it) }
                }
                val json = bytes(MAX_BYTES_OBJETOS)
                val firma = bytes(1024).decodeToString()
                val origen = bytes(2048).decodeToString()
                val etag = if (entrada.readBoolean()) bytes(512).decodeToString().takeIf(::etagValido) else null
                val n = entrada.readInt(); require(n in 0..MAX_IMAGENES_OBJETOS)
                val imagenes = linkedMapOf<String, ByteArray>()
                repeat(n) {
                    val hash = bytes(64).decodeToString(); require(Regex("[0-9a-f]{64}").matches(hash))
                    require(imagenes.put(hash, bytes(300 * 1024)) == null)
                }
                require(entrada.read() == -1)
                PaqueteObjetos(json, firma, imagenes, etag, origen)
            }
    } catch (_: IOException) { null } catch (_: IllegalArgumentException) { null }

    private fun guardar(paquete: PaqueteObjetos): Boolean {
        var temp: File? = null
        return try {
            archivo.parentFile?.mkdirs()
            val temporal = File.createTempFile("objetos-", ".tmp", archivo.parentFile)
            temp = temporal
            DataOutputStream(temporal.outputStream().buffered()).use { salida ->
                fun bytes(valor: ByteArray) { salida.writeInt(valor.size); salida.write(valor) }
                salida.writeInt(1); bytes(paquete.json); bytes(paquete.firma.encodeToByteArray())
                bytes(paquete.origen.encodeToByteArray())
                salida.writeBoolean(paquete.etag != null)
                paquete.etag?.let { bytes(it.encodeToByteArray()) }
                salida.writeInt(paquete.imagenes.size)
                paquete.imagenes.forEach { (hash, imagen) -> bytes(hash.encodeToByteArray()); bytes(imagen) }
            }
            Files.move(temporal.toPath(), archivo.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            true
        } catch (_: IOException) { false } finally { temp?.delete() }
    }
}
