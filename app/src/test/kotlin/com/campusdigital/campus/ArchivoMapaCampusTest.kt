package com.campusdigital.campus

import com.campusdigital.feature.campus.ArchivoMapaCampus as Mapa
import org.junit.jupiter.api.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.file.Files
import kotlin.test.*

class ArchivoMapaCampusTest {
    // Sólo cabecera y secciones sintéticas. No se usa como mapa ni como archivo de producción.
    private fun muestra(): ByteArray {
        val meta = """{"vector_layers":[{"id":"campus_edificios"},{"id":"campus_vias"}]}""".encodeToByteArray()
        val bytes = ByteArray(128 + meta.size + 1)
        "PMTiles".encodeToByteArray().copyInto(bytes)
        bytes[7] = 3
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        listOf(127L, 1L, 128L, meta.size.toLong(), 128L + meta.size, 0L, 128L + meta.size, 1L,
            1L, 1L, 1L).forEachIndexed { i, x -> b.putLong(8 + 8*i, x) }
        bytes[97] = 1; bytes[98] = 1; bytes[99] = 1; bytes[100] = 14; bytes[101] = 18
        listOf(-765400000, 33600000, -765200000, 33800000).forEachIndexed { i, x -> b.putInt(102 + i*4, x) }
        meta.copyInto(bytes, 128)
        return bytes
    }

    @Test fun cabeceraValida() {
        val bytes = muestra()
        val h = Mapa.cabecera(bytes.copyOf(127), bytes.size.toLong())
        assertEquals(14, h.minZoom)
        assertEquals(18, h.maxZoom)
        assertEquals(-76.54, h.oeste)
    }

    @Test fun rechazaVersionYTipo() {
        for ((offset, valor) in listOf(7 to 2, 99 to 3, 97 to 4, 101 to 12)) {
            val bytes = muestra(); bytes[offset] = valor.toByte()
            assertFails { Mapa.cabecera(bytes.copyOf(127), bytes.size.toLong()) }
        }
    }

    @Test fun rechazaTruncadoYDesbordamiento() {
        val bytes = muestra()
        assertFails { Mapa.cabecera(bytes.copyOf(127), 128) }
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putLong(56, Long.MAX_VALUE)
        assertFails { Mapa.cabecera(bytes.copyOf(127), bytes.size.toLong()) }
    }

    @Test fun rechazaCoberturaAjena() {
        val bytes = muestra()
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(102, -800000000)
        assertFails { Mapa.cabecera(bytes.copyOf(127), bytes.size.toLong()) }
    }

    @Test fun instalaYReparaCopiaCorrupta() {
        val dir = Files.createTempDirectory("campus-mapa").toFile()
        try {
            val bytes = muestra(); val sha = Mapa.sha256(bytes.inputStream())
            val archivo = Mapa.instalar(dir, sha) { bytes.inputStream() }
            assertTrue(Mapa.metadata(archivo, Mapa.leerCabecera(archivo)).contains("campus_vias"))
            assertEquals(archivo, Mapa.instalar(dir, sha) { error("No debe abrir el asset") })
            archivo.writeBytes(byteArrayOf(1))
            assertContentEquals(bytes, Mapa.instalar(dir, sha) { bytes.inputStream() }.readBytes())
        } finally { dir.deleteRecursively() }
    }

    @Test fun rechazaHashYNoPublicaTemporal() {
        val dir = Files.createTempDirectory("campus-mapa").toFile()
        try {
            assertFails { Mapa.instalar(dir, "0".repeat(64)) { muestra().inputStream() } }
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally { dir.deleteRecursively() }
    }
}
