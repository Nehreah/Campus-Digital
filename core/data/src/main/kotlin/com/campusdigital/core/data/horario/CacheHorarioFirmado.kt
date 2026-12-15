package com.campusdigital.core.data.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.core.domain.academico.horario.PaqueteDeHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import com.campusdigital.core.data.local.campo
import com.campusdigital.core.data.local.escribirAtomicoLocal
import com.campusdigital.core.data.local.leerLimitado
import com.campusdigital.core.data.local.respaldarAtomicoLocal
import java.io.DataOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.IOException

/** Último paquete de horario firmado y verificado en caché local junto con su ETag. */
class EstadoCacheHorario(
    val paquete: PaqueteDeHorario,
    val etag: String?,
    val origen: String? = null,
    val actualizadoEpochSeg: Long? = null,
    val recuperado: Boolean = false,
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
        origen: String? = null,
    )
}

/**
 * Almacena manifiesto, firma, tabla, ETag y origen en un fichero activo por periodo.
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
        val activo = File(carpeta, "horario.activo")
        val respaldo = File(carpeta, "horario.respaldo")
        if (activo.exists() || respaldo.exists()) {
            val principal = leerPaquete(activo, periodo, claves, false)
            val recuperado = leerPaquete(respaldo, periodo, claves, true)
            return if (principal == null || (recuperado != null && recuperado.paquete.version > principal.paquete.version)) recuperado else principal
        }
        // Compatibilidad de lectura con la versión anterior, sin modificar sus archivos.
        val manifiesto = File(carpeta, "manifiesto.json").leerLimitado(MAX_MANIFIESTO) ?: return null
        val firma = File(carpeta, "manifiesto.json.sig").leerLimitado(MAX_FIRMA)?.decodeToString() ?: return null
        val tabla = File(carpeta, "bloques.json").leerLimitado(MAX_TABLA) ?: return null
        val paquete = verificarPaquete(periodo, manifiesto, firma, tabla, claves) ?: return null
        // El ETag antiguo no tiene origen confirmado; se fuerza una consulta completa.
        return EstadoCacheHorario(paquete, null)
    }

    private fun leerPaquete(archivo: File, periodo: PeriodoAcademico, claves: ClavesPublicasFeed, recuperado: Boolean): EstadoCacheHorario? {
        try {
            if (!archivo.isFile || archivo.length() > MAX_TOTAL) return null
            DataInputStream(archivo.inputStream().buffered()).use { entrada ->
                if (entrada.readInt() != MAGIC) return null
                val manifiesto = entrada.campo(MAX_MANIFIESTO)
                val firma = entrada.campo(MAX_FIRMA).decodeToString()
                val tabla = entrada.campo(MAX_TABLA)
                val etag = entrada.campo(MAX_ETAG).decodeToString().ifBlank { null }
                val origen = entrada.campo(MAX_ETAG).decodeToString().ifBlank { null }
                val fecha = entrada.readLong().takeIf { it in 1L..253402300799L }
                if (entrada.read() != -1) return null
                val paquete = verificarPaquete(periodo, manifiesto, firma, tabla, claves) ?: return null
                return EstadoCacheHorario(paquete, etag.takeUnless { recuperado }, origen, fecha, recuperado)
            }
        } catch (_: IOException) { return null } catch (_: SecurityException) { return null }
    }

    override fun guardarValido(
        periodo: PeriodoAcademico,
        bytesManifiesto: ByteArray,
        firmaBase64: String,
        bytesTabla: ByteArray,
        etag: String?,
        origen: String?,
    ) {
        val activo = File(carpetaDe(periodo), "horario.activo")
        val respaldo = File(carpetaDe(periodo), "horario.respaldo")
        val fecha = System.currentTimeMillis()/1000L
        val escribir: (DataOutputStream) -> Unit = { salida ->
            salida.writeInt(MAGIC)
            salida.campo(bytesManifiesto, MAX_MANIFIESTO)
            salida.campo(firmaBase64.trim().encodeToByteArray(), MAX_FIRMA)
            salida.campo(bytesTabla, MAX_TABLA)
            salida.campo(etag.orEmpty().encodeToByteArray(), MAX_ETAG)
            salida.campo(origen.orEmpty().encodeToByteArray(), MAX_ETAG)
            salida.writeLong(fecha)
        }
        escribirAtomicoLocal(activo) { escribir(it) }
        respaldarAtomicoLocal(respaldo, escribir)
    }

    private fun carpetaDe(periodo: PeriodoAcademico): File = File(directorioBase, periodo.clave)

    companion object {
        private const val MAGIC = 0x484F5231
        private const val MAX_MANIFIESTO = 64 * 1024
        private const val MAX_FIRMA = 4096
        private const val MAX_TABLA = 2 * 1024 * 1024
        private const val MAX_ETAG = 4096
        private const val MAX_TOTAL = MAX_MANIFIESTO + MAX_FIRMA + MAX_TABLA + 2*MAX_ETAG + 64L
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
