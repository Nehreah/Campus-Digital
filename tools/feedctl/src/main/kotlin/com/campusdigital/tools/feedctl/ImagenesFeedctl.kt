package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_IMAGEN_BYTES
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.readBytes
import kotlin.io.path.writeBytes

/** Metadatos calculados para una imagen WebP lista para el feed (plan 9.3). */
data class ImagenOptimizada(
    val archivoRelativo: String,
    val rutaSalida: Path,
    val sha256: String,
    val bytes: Int,
    val ancho: Int,
    val alto: Int,
)

/**
 * Optimiza imágenes a WebP sin metadatos EXIF, mide dimensiones y calcula SHA-256.
 *
 * Si la entrada ya es WebP válida dentro del presupuesto de 300 KB la valida y
 * nombra por su hash; si no, invoca `cwebp` o `ffmpeg` reduciendo calidad si
 * hace falta hasta respetar [TAMANO_MAXIMO_IMAGEN_BYTES].
 */
object ImagenesFeedctl {
    private const val ANCHO_MAXIMO = 1280
    private val CALIDADES = listOf(80, 65, 50, 35)

    fun optimizar(
        entrada: Path,
        carpetaImg: Path,
    ): Resultado<ImagenOptimizada> {
        if (!entrada.exists()) return fallo("imagen_no_encontrada", "No existe $entrada.")
        val bytesFinales =
            prepararBytesWebp(entrada)
                ?: return fallo("conversion_webp_fallida", "No se pudo convertir $entrada a WebP <= 300 KB.")
        val dimensiones =
            leerDimensionesWebp(bytesFinales)
                ?: return fallo("webp_invalido", "El archivo generado no tiene cabecera WebP válida.")
        val sha256 = sha256Hex(bytesFinales)
        carpetaImg.createDirectories()
        val destino = carpetaImg.resolve("$sha256.webp")
        destino.writeBytes(bytesFinales)
        return Resultado.Exito(
            ImagenOptimizada(
                archivoRelativo = "img/$sha256.webp",
                rutaSalida = destino,
                sha256 = sha256,
                bytes = bytesFinales.size,
                ancho = dimensiones.first,
                alto = dimensiones.second,
            ),
        )
    }

    fun sha256Hex(bytes: ByteArray): String =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

    /** Lee ancho y alto de una imagen WebP (VP8, VP8L o VP8X) desde su cabecera RIFF. */
    fun leerDimensionesWebp(bytes: ByteArray): Pair<Int, Int>? {
        if (bytes.size < 30) return null
        val esRiff = bytes.decodeToString(0, 4) == "RIFF" && bytes.decodeToString(8, 12) == "WEBP"
        if (!esRiff) return null
        return when (bytes.decodeToString(12, 16)) {
            "VP8X" -> {
                val ancho = leer24LittleEndian(bytes, 24) + 1
                val alto = leer24LittleEndian(bytes, 27) + 1
                ancho to alto
            }
            "VP8 " -> {
                if (bytes[23] != 0x9D.toByte() || bytes[24] != 0x01.toByte() || bytes[25] != 0x2A.toByte()) {
                    null
                } else {
                    val ancho = (leer16LittleEndian(bytes, 26) and 0x3FFF)
                    val alto = (leer16LittleEndian(bytes, 28) and 0x3FFF)
                    ancho to alto
                }
            }
            "VP8L" -> {
                val b0 = bytes[21].toInt() and 0xFF
                val b1 = bytes[22].toInt() and 0xFF
                val b2 = bytes[23].toInt() and 0xFF
                val b3 = bytes[24].toInt() and 0xFF
                val ancho = ((b1 and 0x3F) shl 8 or b0) + 1
                val alto = (((b3 and 0x0F) shl 10) or (b2 shl 2) or (b1 ushr 6)) + 1
                ancho to alto
            }
            else -> null
        }
    }

    private fun prepararBytesWebp(entrada: Path): ByteArray? {
        if (entrada.extension.equals("webp", ignoreCase = true)) {
            val crudos = entrada.readBytes()
            if (crudos.size <= TAMANO_MAXIMO_IMAGEN_BYTES && leerDimensionesWebp(crudos) != null) {
                return crudos
            }
        }
        val temporal = Files.createTempFile("feedctl-", ".webp")
        return try {
            CALIDADES.firstNotNullOfOrNull { calidad ->
                val ok = convertirConHerramienta(entrada, temporal, calidad)
                if (!ok) {
                    null
                } else {
                    val bytes = temporal.readBytes()
                    bytes.takeIf { it.size in 1..TAMANO_MAXIMO_IMAGEN_BYTES && leerDimensionesWebp(it) != null }
                }
            }
        } finally {
            runCatching { Files.deleteIfExists(temporal) }
        }
    }

    private fun convertirConHerramienta(
        entrada: Path,
        salida: Path,
        calidad: Int,
    ): Boolean {
        val comandos =
            listOf(
                listOf("cwebp", "-quiet", "-q", calidad.toString(), "-metadata", "none", "$entrada", "-o", "$salida"),
                listOf(
                    "ffmpeg",
                    "-y",
                    "-loglevel",
                    "error",
                    "-i",
                    "$entrada",
                    "-map_metadata",
                    "-1",
                    "-vf",
                    "scale='min($ANCHO_MAXIMO,iw)':-2",
                    "-c:v",
                    "libwebp",
                    "-q:v",
                    calidad.toString(),
                    "$salida",
                ),
            )
        return comandos.any { cmd ->
            runCatching {
                val proc = ProcessBuilder(cmd).redirectErrorStream(true).start()
                proc.waitFor() == 0
            }.getOrDefault(false)
        }
    }

    private fun leer16LittleEndian(
        bytes: ByteArray,
        inicio: Int,
    ): Int = (bytes[inicio].toInt() and 0xFF) or ((bytes[inicio + 1].toInt() and 0xFF) shl 8)

    private fun leer24LittleEndian(
        bytes: ByteArray,
        inicio: Int,
    ): Int =
        (bytes[inicio].toInt() and 0xFF) or
            ((bytes[inicio + 1].toInt() and 0xFF) shl 8) or
            ((bytes[inicio + 2].toInt() and 0xFF) shl 16)

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
}
