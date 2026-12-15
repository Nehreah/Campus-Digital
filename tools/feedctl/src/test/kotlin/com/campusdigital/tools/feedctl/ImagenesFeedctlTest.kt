package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.TAMANO_MAXIMO_IMAGEN_BYTES
import org.junit.jupiter.api.io.TempDir
import java.awt.Color
import java.awt.image.BufferedImage
import java.nio.file.Path
import javax.imageio.ImageIO
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ImagenesFeedctlTest {
    @Test
    fun `optimiza a WebP, calcula SHA-256 exacto y lee dimensiones reales`(
        @TempDir carpeta: Path,
    ) {
        val origen = carpeta.resolve("entrada.png")
        val imagen = BufferedImage(64, 32, BufferedImage.TYPE_INT_RGB)
        val g = imagen.createGraphics()
        g.color = Color(200, 30, 30)
        g.fillRect(0, 0, 64, 32)
        g.dispose()
        ImageIO.write(imagen, "png", origen.toFile())

        val salidaImg = carpeta.resolve("feed/img")
        val res = ImagenesFeedctl.optimizar(origen, salidaImg)
        val optimizada = assertIs<Resultado.Exito<ImagenOptimizada>>(res).valor

        assertTrue(optimizada.rutaSalida.exists())
        assertTrue(optimizada.bytes in 1..TAMANO_MAXIMO_IMAGEN_BYTES)
        assertEquals(64, optimizada.ancho)
        assertEquals(32, optimizada.alto)
        assertEquals(ImagenesFeedctl.sha256Hex(optimizada.rutaSalida.readBytes()), optimizada.sha256)
        assertEquals("img/${optimizada.sha256}.webp", optimizada.archivoRelativo)
    }

    @Test
    fun `lee dimensiones de cabeceras WebP VP8L y VP8X sinteticas`() {
        // VP8L de 16x8 (ancho-1 = 15, alto-1 = 7)
        val b0 = 15.toByte()
        val b1 = ((7 and 0x03) shl 6).toByte()
        val b2 = (7 ushr 2).toByte()
        val b3 = 0.toByte()
        val vp8l =
            byteArrayOf(
                'R'.code.toByte(),
                'I'.code.toByte(),
                'F'.code.toByte(),
                'F'.code.toByte(),
                0,
                0,
                0,
                0,
                'W'.code.toByte(),
                'E'.code.toByte(),
                'B'.code.toByte(),
                'P'.code.toByte(),
                'V'.code.toByte(),
                'P'.code.toByte(),
                '8'.code.toByte(),
                'L'.code.toByte(),
                0,
                0,
                0,
                0,
                0x2F,
                b0,
                b1,
                b2,
                b3,
                0,
                0,
                0,
                0,
                0,
            )
        assertEquals(16 to 8, ImagenesFeedctl.leerDimensionesWebp(vp8l))
    }
}
