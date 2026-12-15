package com.campusdigital.feature.campus

import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

/** Contrato local PMTiles v3 / MVT. No descarga ni interpreta geometrías inventadas. */
object ArchivoMapaCampus {
    const val RUTA = "mapa-campus/campus.pmtiles"
    const val RUTA_SHA = "mapa-campus/campus.sha256"
    const val MAX_BYTES = 32L * 1024 * 1024 // límite de seguridad, no presupuesto medido del APK
    private const val MAX_META = 1024 * 1024
    val capas = setOf("campus_areas", "campus_agua", "campus_edificios", "campus_vias", "campus_zonas")

    data class Cabecera(
        val oeste: Double, val sur: Double, val este: Double, val norte: Double,
        val minZoom: Int, val maxZoom: Int, val metadataOffset: Long,
        val metadataBytes: Int, val compresion: Int,
    )

    fun cabecera(bytes: ByteArray, longitud: Long): Cabecera {
        require(bytes.size == 127 && longitud in 128L..MAX_BYTES)
        require(bytes.copyOfRange(0, 7).decodeToString() == "PMTiles" && bytes[7].toInt() == 3)
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        fun u(i: Int) = bytes[i].toInt() and 255
        fun coord(i: Int) = b.getInt(i) / 1e7
        var finAnterior = 127L
        for (i in listOf(8, 24, 40, 56)) {
            val inicio = b.getLong(i)
            val tam = b.getLong(i + 8)
            require(inicio >= finAnterior && inicio <= longitud && tam in 0..(longitud - inicio))
            if (i != 40) require(tam > 0)
            finAnterior = inicio + tam
        }
        require(b.getLong(16) <= 16384 - 127 && b.getLong(8) + b.getLong(16) <= 16384)
        require(b.getLong(32) in 1..MAX_META.toLong())
        require(b.getLong(72) > 0 && b.getLong(80) > 0 && b.getLong(88) > 0)
        require(u(97) in 1..2 && u(98) in 1..2 && u(99) == 1)
        require(u(100) in 0..20 && u(101) in u(100)..22)
        val o = coord(102); val s = coord(106); val e = coord(110); val n = coord(114)
        // Restricción editorial del paquete: cobertura local, no una cartografía nacional.
        require(o in -76.7..-76.4 && e in -76.7..-76.4 && s in 3.2..3.6 && n in 3.2..3.6)
        require(e > o && n > s && e - o <= 0.08 && n - s <= 0.08)
        return Cabecera(o, s, e, n, u(100), u(101), b.getLong(24), b.getLong(32).toInt(), u(97))
    }

    fun leerCabecera(archivo: File): Cabecera = RandomAccessFile(archivo, "r").use {
        val bytes = ByteArray(127)
        it.readFully(bytes)
        cabecera(bytes, it.length())
    }

    fun metadata(archivo: File, cabecera: Cabecera): String {
        val datos = ByteArray(cabecera.metadataBytes)
        RandomAccessFile(archivo, "r").use { it.seek(cabecera.metadataOffset); it.readFully(datos) }
        val entrada = if (cabecera.compresion == 2) GZIPInputStream(datos.inputStream()) else datos.inputStream()
        return entrada.use {
            val salida = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val leidos = it.read(buffer)
                if (leidos < 0) break
                require(salida.size() + leidos <= MAX_META)
                salida.write(buffer, 0, leidos)
            }
            salida.toByteArray().decodeToString()
        }
    }

    fun sha256(entrada: InputStream): String = copiarConHash(entrada, null)

    private fun copiarConHash(entrada: InputStream, destino: File?): String {
        val hash = MessageDigest.getInstance("SHA-256")
        val salida = destino?.outputStream()
        try {
            val buffer = ByteArray(65536)
            var total = 0L
            while (true) {
                val leidos = entrada.read(buffer)
                if (leidos < 0) break
                total += leidos
                require(total <= MAX_BYTES)
                hash.update(buffer, 0, leidos)
                salida?.write(buffer, 0, leidos)
            }
        } finally { salida?.close() }
        return hash.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    @Synchronized
    fun instalar(directorio: File, esperado: String, abrir: () -> InputStream): File {
        require(esperado.matches(Regex("[0-9a-f]{64}")))
        require(directorio.isDirectory || directorio.mkdirs())
        val final = File(directorio, "$esperado.pmtiles")
        if (final.isFile && runCatching {
                leerCabecera(final)
                final.inputStream().use { sha256(it) } == esperado
            }.getOrDefault(false)
        ) return final
        val temporal = File.createTempFile("campus-", ".tmp", directorio)
        try {
            require(abrir().use { copiarConHash(it, temporal) } == esperado) { "SHA-256 no coincide" }
            leerCabecera(temporal)
            check(temporal.renameTo(final)) { "No se pudo publicar el mapa local" }
            return final
        } finally { temporal.delete() }
    }
}
