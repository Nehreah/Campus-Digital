package com.campusdigital.tools.campus

import com.campusdigital.core.common.texto.NormalizadorDeBusqueda
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.ThumbHash
import com.campusdigital.core.model.campus.ZonaCampus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Path
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.writeText

class TuberiaImagenesCampusTest {
    @Test
    fun `normaliza busqueda y codifica thumbhash determinista`() {
        assertEquals("edificio el agora 305", NormalizadorDeBusqueda.normalizar("Edificio el Ágora — 305!"))
        val rgba = ByteArray(16 * 12 * 4) { 0x7F }
        val hash = ThumbHash.codificarRgba(rgba, 16, 12)
        val argb = ThumbHash.decodificarAArgb(hash)
        assertTrue(argb != null && argb.size == ThumbHash.ANCHO_MUESTRA * ThumbHash.ALTO_MUESTRA)
    }

    @Test
    fun `thumbhash admite imagenes diminutas panoramicas y transparencia`() {
        val dimensiones = listOf(1 to 1, 1 to 100, 100 to 1, 16 to 12, 100 to 100)
        for ((w, h) in dimensiones) {
            for (alfa in listOf(false, true)) {
                val rgba = ByteArray(w * h * 4) { i ->
                    if (i % 4 == 3 && !alfa) 255.toByte() else (i * 13).toByte()
                }
                val hash = ThumbHash.codificarRgba(rgba, w, h)
                assertEquals(hash, ThumbHash.codificarRgba(rgba, w, h))
                assertTrue(Base64.getDecoder().decode(hash).size <= 25)
                assertEquals(12, ThumbHash.decodificarAArgb(hash)?.size)
            }
        }
        assertEquals(null, ThumbHash.decodificarAArgb("AAAA"))
        assertEquals("AAgCBwAAAAAAAAAAAAAAAAAAAAAAAAAA", ThumbHash.codificarRgba(byteArrayOf(0, 0, 0, -1), 1, 1))
    }

    @Test
    fun `genera webp deterministas en dos tamanos y exige licencia`(
        @TempDir temp: Path,
    ) {
        val origen = temp.resolve("origen").createDirectories()
        val carpetaA1 = origen.resolve("A1 - Ágora [EXISTENTE]").createDirectories()
        val imgsA1 = carpetaA1.resolve("imagenes").createDirectories()
        crearPngPrueba(imgsA1.resolve("agora.png"))

        val edificioA1 = edificioPrueba("A1", EstadoEdificio.EXISTENTE)

        // Sin licencias.json debe fallar
        assertThrows<IllegalArgumentException> {
            TuberiaImagenesCampus.procesar(origen, listOf(edificioA1), temp.resolve("fallo"))
        }

        imgsA1.resolve("licencias.json").writeText(
            """
            {
              "agora.png": {
                "autor": "Aleko",
                "licencia": "CC BY-SA 4.0",
                "fuente": "Wikimedia Commons",
                "url": "https://commons.wikimedia.org/wiki/File:Agora.jpg",
                "fecha": "2024-05-01"
              }
            }
            """.trimIndent(),
        )

        // Un manifiesto huérfano o incompleto debe fallar antes de invocar FFmpeg.
        val licencia = imgsA1.resolve("licencias.json")
        val original = java.nio.file.Files.readString(licencia)
        licencia.writeText(original.replace("agora.png", "ausente.png"))
        assertThrows<IllegalArgumentException> {
            TuberiaImagenesCampus.procesar(origen, listOf(edificioA1), temp.resolve("huerfana"), "no-ffmpeg")
        }
        licencia.writeText(original)
        val out1 = temp.resolve("out1")
        val out2 = temp.resolve("out2")
        val inf1 = TuberiaImagenesCampus.procesar(origen, listOf(edificioA1), out1)
        val inf2 = TuberiaImagenesCampus.procesar(origen, listOf(edificioA1), out2)

        assertEquals(1, inf1.fotos.size)
        val atribucion = inf1.atribuciones.single()
        assertTrue(atribucion.original.endsWith("/imagenes/agora.png"))
        assertEquals(64, atribucion.sha256Original.length)
        assertEquals(inf1.fotos.single(), atribucion.foto)
        val f1 = inf1.fotos.first()
        val f2 = inf2.fotos.first()
        assertTrue(out1.resolve(f1.archivoMiniatura).exists())
        assertTrue(out1.resolve(f1.archivoDetalle).exists())
        assertEquals(f1.sha256Miniatura, f2.sha256Miniatura)
        assertEquals(f1.sha256Detalle, f2.sha256Detalle)
        assertEquals(f1.thumbHash, f2.thumbHash)
        assertTrue(ThumbHash.decodificarAArgb(f1.thumbHash) != null)
        assertTrue(Base64.getDecoder().decode(f1.thumbHash).size <= 25)

        // Reprocesar una entrada WebP real: ImageIO de Java no la admite de serie.
        val webp = imgsA1.resolve("agora.webp")
        java.nio.file.Files.copy(out1.resolve(f1.archivoDetalle), webp)
        java.nio.file.Files.delete(imgsA1.resolve("agora.png"))
        val manifiesto = imgsA1.resolve("licencias.json")
        manifiesto.writeText(java.nio.file.Files.readString(manifiesto).replace("agora.png", "agora.webp"))
        val desdeWebp = TuberiaImagenesCampus.procesar(origen, listOf(edificioA1), temp.resolve("out3"))
        assertTrue(ThumbHash.decodificarAArgb(desdeWebp.fotos.single().thumbHash) != null)
        assertThrows<IllegalArgumentException> {
            TuberiaImagenesCampus.procesar(
                origen,
                listOf(edificioA1.copy(estadoSegunCarpetas = EstadoEdificio.PROYECTADO)),
                temp.resolve("proyectado"),
            )
        }
        assertTrue(f1.bytesMiniatura <= TuberiaImagenesCampus.MAX_BYTES_MINIATURA)
        assertTrue(f1.bytesDetalle <= TuberiaImagenesCampus.MAX_BYTES_DETALLE)
        assertTrue(inf1.bytesTotales <= TuberiaImagenesCampus.PRESUPUESTO_TOTAL_BYTES)
    }

    private fun crearPngPrueba(destino: Path) {
        val img = BufferedImage(640, 480, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.color = Color(200, 40, 40)
        g.fillRect(0, 0, 640, 480)
        g.color = Color(240, 220, 120)
        g.fillOval(120, 80, 400, 320)
        g.dispose()
        ImageIO.write(img, "png", destino.toFile())
    }

    private fun edificioPrueba(
        codigo: String,
        estado: EstadoEdificio,
    ): EdificioCampus =
        EdificioCampus(
            codigo = codigo,
            zona = ZonaCampus.A,
            nombreZona = "Cultural",
            numero = 1,
            nomenclaturaPrevia = null,
            nombreCompleto = "Edificio el Ágora",
            edificioPrincipal = "Edificio el Ágora",
            nombrePropio = "Ágora",
            estado = estado,
            estadoSegunCarpetas = estado,
            dependencias = emptyList(),
            dependenciasLeyenda = emptyList(),
            descripcion = "Espacio cultural",
            categorias = listOf(CategoriaCampus.ARTE_Y_CULTURA),
        )
}
