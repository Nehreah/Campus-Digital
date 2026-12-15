package com.campusdigital.core.data.local

import java.io.File
import java.io.IOException
import org.junit.jupiter.api.io.TempDir
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ArchivoAtomicoLocalTest {
    @Test fun falloAntesDeActivarConservaPaquete(@TempDir carpeta: File) {
        val archivo = File(carpeta,"activo")
        escribirAtomicoLocal(archivo) { it.writeUTF("version 1") }
        val anterior = archivo.readBytes().toList()
        assertFailsWith<IOException> {
            escribirAtomicoLocal(archivo) {
                it.writeUTF("version 2 incompleta")
                throw IOException("fallo simulado antes de activar")
            }
        }
        assertEquals(anterior,archivo.readBytes().toList())
        assertFalse(carpeta.listFiles().orEmpty().any { it.name.endsWith(".tmp") })
    }

    @Test fun actualizacionesIndependientes(@TempDir carpeta: File) {
        val noticias = File(carpeta,"feed_cache/feed.activo")
        val horario = File(carpeta,"horarios_cache/II-2026/horario.activo")
        val otro = File(carpeta,"horarios_cache/I-2027/horario.activo")
        escribirAtomicoLocal(noticias) { it.writeUTF("noticias") }
        escribirAtomicoLocal(horario) { it.writeUTF("horario v1") }
        escribirAtomicoLocal(otro) { it.writeUTF("otro periodo") }
        val noticiasPrevias = noticias.readBytes().toList()
        val otroPrevio = otro.readBytes().toList()
        escribirAtomicoLocal(horario) { it.writeUTF("horario v2") }
        assertEquals(noticiasPrevias,noticias.readBytes().toList())
        assertEquals(otroPrevio,otro.readBytes().toList())
        assertEquals("horario v2",horario.inputStream().use { java.io.DataInputStream(it).readUTF() })
    }

    @Test fun lecturaAcotada(@TempDir carpeta: File) {
        val archivo = File(carpeta,"grande").apply { writeBytes(ByteArray(11)) }
        assertNull(archivo.leerLimitado(10))
        assertEquals(11,archivo.leerLimitado(11)?.size)
    }
}
