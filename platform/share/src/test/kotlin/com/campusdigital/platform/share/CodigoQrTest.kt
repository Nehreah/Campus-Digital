package com.campusdigital.platform.share

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Pruebas JVM del código QR (plan 8.2).
 *
 * El QR se genera y se vuelve a leer con ZXing en la misma prueba: si el
 * contenido no coincide, el código no sirve para compartir la tarjeta.
 */
class CodigoQrTest {
    private val perfil =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            semestre = 4,
            tarjeta = Perfil(nombre = "Ana").tarjeta.copy(mostrarCorreo = true),
        )

    @Test
    fun `el qr se vuelve a leer con el mismo contenido`() {
        val vcard = tarjetaDeContacto(perfil)
        val matriz = matrizQr(vcard, 640).comoExito()
        val leido =
            QRCodeReader().decode(
                BinaryBitmap(HybridBinarizer(RGBLuminanceSource(matriz.width, matriz.height, pixeles(matriz)))),
            )

        assertEquals(vcard, leido.text)
        assertTrue("BEGIN:VCARD" in leido.text)
    }

    @Test
    fun `el texto vacio no genera un qr`() {
        val resultado = matrizQr("", 640)

        assertTrue(resultado is Resultado.Fallo)
    }

    @Test
    fun `un lado demasiado pequeno se rechaza`() {
        val resultado = matrizQr("contenido", 16)

        assertTrue(resultado is Resultado.Fallo)
    }

    private fun pixeles(matriz: BitMatrix): IntArray =
        IntArray(matriz.width * matriz.height) { indice ->
            val x = indice % matriz.width
            val y = indice / matriz.width
            if (matriz.get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }

    private fun Resultado<BitMatrix>.comoExito(): BitMatrix =
        when (this) {
            is Resultado.Fallo -> error(error.mensaje)
            is Resultado.Exito -> valor
        }
}
