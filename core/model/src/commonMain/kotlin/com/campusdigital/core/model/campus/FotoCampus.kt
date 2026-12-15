package com.campusdigital.core.model.campus

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
 * Formato ThumbHash interoperable (https://evanw.github.io/thumbhash/).
 * La entrada se reduce a <= 100 px por lado en el generador de recursos.
 */
@OptIn(ExperimentalEncodingApi::class)
object ThumbHash {
    const val ANCHO_MUESTRA = 4
    const val ALTO_MUESTRA = 3

    private data class Frecuencia(val x: Int, val y: Int)

    private data class Canal(val dc: Double, val ac: List<Double>, val escala: Double)

    private fun frecuencias(nx: Int, ny: Int): List<Frecuencia> =
        (0 until ny).flatMap { y ->
            (0 until nx).filter { x -> x * ny < nx * (ny - y) }.map { x -> Frecuencia(x, y) }
        }

    private fun analizar(datos: DoubleArray, w: Int, h: Int, nx: Int, ny: Int): Canal {
        val valores = frecuencias(nx, ny).map { f ->
            val xs = DoubleArray(w) { cos(PI * f.x * (it + 0.5) / w) }
            val ys = DoubleArray(h) { cos(PI * f.y * (it + 0.5) / h) }
            datos.indices.sumOf { i -> datos[i] * xs[i % w] * ys[i / w] } / datos.size
        }
        val ac = valores.drop(1)
        val escala = ac.maxOfOrNull { abs(it) } ?: 0.0
        return Canal(valores.first(), ac, escala)
    }

    fun codificarRgba(rgba: ByteArray, ancho: Int, alto: Int): String {
        require(ancho in 1..100 && alto in 1..100 && rgba.size == ancho * alto * 4)
        val n = ancho * alto
        fun componente(i: Int, c: Int) = (rgba[i * 4 + c].toInt() and 255) / 255.0
        val alpha = DoubleArray(n) { componente(it, 3) }
        val total = alpha.sum()
        val transparente = alpha.any { it < 1.0 }
        val media = DoubleArray(3) { c ->
            if (total == 0.0) 0.0 else (0 until n).sumOf { alpha[it] * componente(it, c) } / total
        }
        val rgb = Array(3) { c -> DoubleArray(n) { i -> media[c] * (1 - alpha[i]) + alpha[i] * componente(i, c) } }
        val l = DoubleArray(n) { (rgb[0][it] + rgb[1][it] + rgb[2][it]) / 3 }
        val p = DoubleArray(n) { (rgb[0][it] + rgb[1][it]) / 2 - rgb[2][it] }
        val q = DoubleArray(n) { rgb[0][it] - rgb[1][it] }
        val limite = if (transparente) 5 else 7
        val lx = (limite * ancho.toDouble() / maxOf(ancho, alto)).roundToInt().coerceAtLeast(1)
        val ly = (limite * alto.toDouble() / maxOf(ancho, alto)).roundToInt().coerceAtLeast(1)
        val cl = analizar(l, ancho, alto, maxOf(3, lx), maxOf(3, ly))
        val cp = analizar(p, ancho, alto, 3, 3)
        val cq = analizar(q, ancho, alto, 3, 3)
        val ca = if (transparente) analizar(alpha, ancho, alto, 5, 5) else null
        val horizontal = ancho > alto
        val h24 = cuantizar(cl.dc, 63) or (cuantizar((cp.dc + 1) / 2, 63) shl 6) or
            (cuantizar((cq.dc + 1) / 2, 63) shl 12) or (cuantizar(cl.escala, 31) shl 18) or
            (if (transparente) 1 shl 23 else 0)
        val h16 = (if (horizontal) ly else lx) or (cuantizar(cp.escala, 63) shl 3) or
            (cuantizar(cq.escala, 63) shl 9) or (if (horizontal) 1 shl 15 else 0)
        val salida = mutableListOf(
            h24.toByte(), (h24 shr 8).toByte(), (h24 shr 16).toByte(), h16.toByte(), (h16 shr 8).toByte(),
        )
        if (ca != null) salida += (cuantizar(ca.dc, 15) or (cuantizar(ca.escala, 15) shl 4)).toByte()
        val nibbles = listOfNotNull(cl, cp, cq, ca).flatMap { c ->
            c.ac.map { valor -> cuantizar(if (c.escala == 0.0) 0.0 else (1 + valor / c.escala) / 2, 15) }
        }
        nibbles.chunked(2).forEach { salida += (it[0] or ((it.getOrElse(1) { 0 }) shl 4)).toByte() }
        return Base64.encode(salida.toByteArray())
    }

    private fun cuantizar(valor: Double, max: Int): Int = (valor.coerceIn(0.0, 1.0) * max).roundToInt()

    /** Decodifica una muestra ARGB 4×3; devuelve null para hashes inválidos. */
    fun decodificarAArgb(hashBase64: String): IntArray? = runCatching {
        val hash = Base64.decode(hashBase64.trim())
        require(hash.size >= 5)
        fun u(i: Int) = hash[i].toInt() and 255
        val h24 = u(0) or (u(1) shl 8) or (u(2) shl 16)
        val h16 = u(3) or (u(4) shl 8)
        val alpha = h24 and (1 shl 23) != 0
        val horizontal = h16 and (1 shl 15) != 0
        val limite = if (alpha) 5 else 7
        val menor = h16 and 7
        require(menor in 1..limite)
        val lx = if (horizontal) limite else maxOf(3, menor)
        val ly = if (horizontal) maxOf(3, menor) else limite
        val inicio = if (alpha) 6 else 5
        var indice = 0
        fun leer(nx: Int, ny: Int, dc: Double, escala: Double): Canal {
            val ac = frecuencias(nx, ny).drop(1).map {
                val nibble = (u(inicio + indice / 2) shr (4 * (indice % 2))) and 15
                indice++
                (nibble / 7.5 - 1) * escala
            }
            return Canal(dc, ac, escala)
        }
        val l = leer(lx, ly, (h24 and 63) / 63.0, ((h24 shr 18) and 31) / 31.0)
        val p = leer(3, 3, ((h24 shr 6) and 63) / 31.5 - 1, ((h16 shr 3) and 63) / 63.0 * 1.25)
        val q = leer(3, 3, ((h24 shr 12) and 63) / 31.5 - 1, ((h16 shr 9) and 63) / 63.0 * 1.25)
        val a = if (alpha) leer(5, 5, (u(5) and 15) / 15.0, (u(5) shr 4) / 15.0) else null
        require(hash.size == inicio + (indice + 1) / 2)
        fun reconstruir(c: Canal, nx: Int, ny: Int, x: Int, y: Int): Double =
            c.dc + frecuencias(nx, ny).drop(1).zip(c.ac).sumOf { (f, v) ->
                2 * v * cos(PI * f.x * (x + 0.5) / ANCHO_MUESTRA) *
                    cos(PI * f.y * (y + 0.5) / ALTO_MUESTRA)
            }
        IntArray(ANCHO_MUESTRA * ALTO_MUESTRA) { i ->
            val x = i % ANCHO_MUESTRA
            val y = i / ANCHO_MUESTRA
            val lum = reconstruir(l, lx, ly, x, y)
            val cromP = reconstruir(p, 3, 3, x, y)
            val cromQ = reconstruir(q, 3, 3, x, y)
            val b = lum - 2 * cromP / 3
            val r = (3 * lum - b + cromQ) / 2
            val opacidad = if (a == null) 1.0 else reconstruir(a, 5, 5, x, y)
            (cuantizar(opacidad, 255) shl 24) or (cuantizar(r, 255) shl 16) or
                (cuantizar(r - cromQ, 255) shl 8) or cuantizar(b, 255)
        }
    }.getOrNull()
}
