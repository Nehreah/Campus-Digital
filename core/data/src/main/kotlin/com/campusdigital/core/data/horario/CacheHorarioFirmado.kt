package com.campusdigital.core.data.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.core.domain.academico.horario.PaqueteDeHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import java.io.File

/** Último paquete de horario firmado y verificado en caché local junto con su ETag. */
class EstadoCacheHorario(
    val paquete: PaqueteDeHorario,
    val etag: String?,
)

/** Persistencia local por periodo para los paquetes firmados de horario (plan 9.7). */
interface CacheHorarioFirmado {
    fun leerUltimoValido(
        periodo: PeriodoAcademico,
        claves: ClavesPublicasFeed,
    ): EstadoCacheHorario?

    fun guardarValido(
        periodo: PeriodoAcademico,
        bytesManifiesto: ByteArray,
        firmaBase64: String,
        bytesTabla: ByteArray,
        etag: String?,
    )
}

/**
 * Almacena `manifiesto.json`, `manifiesto.json.sig` y `bloques.json` por periodo.
 *
 * Revalida la firma Ed25519 del manifiesto y el SHA-256 de `bloques.json` al
 * leer para que un archivo manipulado en disco jamás sea aceptado.
 */
class CacheArchivosHorario(
    private val directorioBase: File,
) : CacheHorarioFirmado {
    override fun leerUltimoValido(
        periodo: PeriodoAcademico,
        claves: ClavesPublicasFeed,
    ): EstadoCacheHorario? {
        val carpeta = carpetaDe(periodo)
        val archivoManifiesto = File(carpeta, "manifiesto.json")
        val archivoFirma = File(carpeta, "manifiesto.json.sig")
        val archivoTabla = File(carpeta, "bloques.json")
        val bytesManifiesto = archivoManifiesto.takeIf(File::isFile)?.let { runCatching { it.readBytes() }.getOrNull() }
        val firmaTexto = archivoFirma.takeIf(File::isFile)?.let { runCatching { it.readText() }.getOrNull() }
        val bytesTabla = archivoTabla.takeIf(File::isFile)?.let { runCatching { it.readBytes() }.getOrNull() }
        val paquete =
            if (bytesManifiesto != null && firmaTexto != null && bytesTabla != null) {
                verificarPaquete(periodo, bytesManifiesto, firmaTexto, bytesTabla, claves)
            } else {
                null
            } ?: return null

        val archivoEtag = File(carpeta, "etag.txt")
        val etag = if (archivoEtag.isFile) runCatching { archivoEtag.readText().trim() }.getOrNull() else null
        return EstadoCacheHorario(paquete = paquete, etag = etag?.ifBlank { null })
    }

    override fun guardarValido(
        periodo: PeriodoAcademico,
        bytesManifiesto: ByteArray,
        firmaBase64: String,
        bytesTabla: ByteArray,
        etag: String?,
    ) {
        val carpeta = carpetaDe(periodo)
        carpeta.mkdirs()
        escribirAtomico(File(carpeta, "manifiesto.json"), bytesManifiesto)
        escribirAtomico(File(carpeta, "manifiesto.json.sig"), "${firmaBase64.trim()}\n".toByteArray())
        escribirAtomico(File(carpeta, "bloques.json"), bytesTabla)
        val archivoEtag = File(carpeta, "etag.txt")
        if (etag.isNullOrBlank()) {
            archivoEtag.delete()
        } else {
            escribirAtomico(archivoEtag, etag.trim().toByteArray())
        }
    }

    private fun carpetaDe(periodo: PeriodoAcademico): File = File(directorioBase, periodo.clave)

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

        fun verificarPaquete(
            periodoEsperado: PeriodoAcademico,
            bytesManifiesto: ByteArray,
            firmaBase64: String,
            bytesTabla: ByteArray,
            claves: ClavesPublicasFeed,
        ): PaqueteDeHorario? {
            val firmaCruda = (DecodificadorFirmaBase64.decodificar(firmaBase64) as? Resultado.Exito)?.valor
            if (firmaCruda == null || claves.verificarSobreBytes(bytesManifiesto, firmaCruda) == null) {
                return null
            }
            val paquete =
                (
                    LectorDePaqueteHorario.leer(
                        bytesManifiesto.decodeToString(),
                        bytesTabla.decodeToString(),
                    ) as? Resultado.Exito
                )?.valor
            val shaDeclarado = paquete?.sha256?.takeIf { PATRON_SHA.matches(it) }
            val valido =
                paquete != null &&
                    paquete.periodo == periodoEsperado &&
                    shaDeclarado != null &&
                    CacheArchivosFeed.sha256Hex(bytesTabla) == shaDeclarado
            return if (valido) paquete else null
        }
    }
}
