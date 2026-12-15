package com.campusdigital.core.model.campus

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.roundToInt

/** Metadatos obligatorios de licencia y trazabilidad de cada foto del campus (plan 4.3 y 11.3). */
data class FotoCampus(
    val codigoEdificio: String,
    val archivoMiniatura: String,
    val archivoDetalle: String,
    val sha256Miniatura: String,
    val sha256Detalle: String,
    val bytesMiniatura: Int,
    val bytesDetalle: Int,
    val thumbHash: String,
    val autor: String,
    val licencia: String,
    val fuente: String,
    val urlFuente: String,
    val fecha: String,
    val esPanoramica: Boolean = false,
)

/** Referencia externa documentada en `fuentes.html` cuando no existe archivo local. */
data class FuenteFotografiaExterna(
    val titulo: String,
    val url: String,
    val fuente: String,
    val esPanoramica: Boolean,
)

/**
 * Codificador y decodificador compacto de marcadores visuales (18 bytes RGBA 4x3 +
 * relación de aspecto) para evitar parpadeos al cargar imágenes (plan 4.3 y 11.3).
 */
@OptIn(ExperimentalEncodingApi::class)
object ThumbHash {
    const val ANCHO_MUESTRA = 4
    const val ALTO_MUESTRA = 3

    /** Convierte una matriz RGBA de [ancho]×[alto] en un marcador compacto Base64 (~28 bytes). */
    fun codificarRgba(
        rgba: ByteArray,
        ancho: Int,
        alto: Int,
    ): String {
        require(ancho > 0 && alto > 0 && rgba.size >= ancho * alto * 4) {
            "Buffer RGBA insuficiente para ThumbHash."
        }
        val salida = ByteArray(2 + ANCHO_MUESTRA * ALTO_MUESTRA * 3)
        salida[0] = (ancho.coerceIn(1, 255)).toByte()
        salida[1] = (alto.coerceIn(1, 255)).toByte()
        for (y in 0 until ALTO_MUESTRA) {
            for (x in 0 until ANCHO_MUESTRA) {
                val promedio = promediarBloque(rgba, ancho, alto, x, y)
                val pos = 2 + (y * ANCHO_MUESTRA + x) * 3
                salida[pos] = promedio[0]
                salida[pos + 1] = promedio[1]
                salida[pos + 2] = promedio[2]
            }
        }
        return Base64.encode(salida)
    }

    /** Decodifica el marcador Base64 en píxeles ARGB8888 de [ANCHO_MUESTRA]×[ALTO_MUESTRA]. */
    fun decodificarAArgb(hashBase64: String): IntArray? {
        val bytes = runCatching { Base64.decode(hashBase64.trim()) }.getOrNull() ?: return null
        val esperado = 2 + ANCHO_MUESTRA * ALTO_MUESTRA * 3
        if (bytes.size != esperado) return null
        return IntArray(ANCHO_MUESTRA * ALTO_MUESTRA) { indice ->
            val pos = 2 + indice * 3
            val r = bytes[pos].toInt() and 0xFF
            val g = bytes[pos + 1].toInt() and 0xFF
            val b = bytes[pos + 2].toInt() and 0xFF
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun promediarBloque(
        rgba: ByteArray,
        ancho: Int,
        alto: Int,
        bx: Int,
        by: Int,
    ): ByteArray {
        val x0 = (bx * ancho) / ANCHO_MUESTRA
        val x1 = (((bx + 1) * ancho) / ANCHO_MUESTRA).coerceAtLeast(x0 + 1)
        val y0 = (by * alto) / ALTO_MUESTRA
        val y1 = (((by + 1) * alto) / ALTO_MUESTRA).coerceAtLeast(y0 + 1)
        var sr = 0L
        var sg = 0L
        var sb = 0L
        var cuenta = 0L
        for (py in y0 until y1) {
            for (px in x0 until x1) {
                val base = (py * ancho + px) * 4
                sr += rgba[base].toInt() and 0xFF
                sg += rgba[base + 1].toInt() and 0xFF
                sb += rgba[base + 2].toInt() and 0xFF
                cuenta++
            }
        }
        return byteArrayOf(
            (sr.toDouble() / cuenta).roundToInt().coerceIn(0, 255).toByte(),
            (sg.toDouble() / cuenta).roundToInt().coerceIn(0, 255).toByte(),
            (sb.toDouble() / cuenta).roundToInt().coerceIn(0, 255).toByte(),
        )
    }
}
