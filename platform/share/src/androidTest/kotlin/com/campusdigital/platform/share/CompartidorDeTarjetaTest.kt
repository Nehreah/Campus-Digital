package com.campusdigital.platform.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.Resultado
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Pruebas instrumentadas del compartir (plan 8.1).
 *
 * Comprueban que el PNG queda en la caché privada, que la URI usa el proveedor
 * de la app y que las intenciones llevan el tipo correcto. Requieren un
 * dispositivo o emulador.
 */
@RunWith(AndroidJUnit4::class)
class CompartidorDeTarjetaTest {
    private val contexto = ApplicationProvider.getApplicationContext<Context>()
    private val compartidor = CompartidorDeTarjeta(contexto)

    @Test
    fun guardaElPngEnLaCacheYDevuelveUnaUriTemporal() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.RED)

        val uri =
            when (val resultado = runBlocking { compartidor.guardarImagen(bitmap) }) {
                is Resultado.Fallo -> error(resultado.error.mensaje)
                is Resultado.Exito -> resultado.valor
            }

        assertEquals("${contexto.packageName}.compartir", uri.authority)
        val archivo = File(contexto.cacheDir, "compartir/tarjeta-estudiantil.png")
        assertTrue("El PNG debe existir en la caché", archivo.isFile)
        assertFalse("Nunca debe escribirse en la galería", archivo.path.contains("/Pictures/"))

        val cabecera =
            contexto.contentResolver.openInputStream(uri)?.use { entrada ->
                ByteArray(4).also { entrada.read(it) }
            }
        assertArrayEquals(
            byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47),
            cabecera,
        )
    }

    @Test
    fun lasIntencionesLlevanElTipoYElContenidoEsperados() {
        val uri = Uri.parse("content://${contexto.packageName}.compartir/tarjeta")

        val imagen = compartidor.intencionDeImagen(uri)
        assertEquals("image/png", imagen.type)
        assertEquals(uri, IntentCompat.getParcelableExtra(imagen, Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(
            imagen.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
        )

        val texto = compartidor.intencionDeTexto("Hola")
        assertEquals("text/plain", texto.type)
        assertEquals("Hola", texto.getStringExtra(Intent.EXTRA_TEXT))

        val contacto = compartidor.intencionDeContacto(uri)
        assertEquals("text/x-vcard", contacto.type)
        assertEquals(uri, IntentCompat.getParcelableExtra(contacto, Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(
            contacto.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0,
        )
    }

    @Test
    fun guardaLaVCardEnLaCacheYDevuelveUnaUriTemporal() {
        val texto = "BEGIN:VCARD\r\nVERSION:3.0\r\nFN:Ana Pérez\r\nEND:VCARD\r\n"

        val uri =
            when (val resultado = runBlocking { compartidor.guardarContacto(texto) }) {
                is Resultado.Fallo -> error(resultado.error.mensaje)
                is Resultado.Exito -> resultado.valor
            }

        assertEquals("${contexto.packageName}.compartir", uri.authority)
        val archivo = File(contexto.cacheDir, "compartir/tarjeta-estudiantil.vcf")
        assertTrue("La vCard debe existir en la caché", archivo.isFile)
        assertEquals(texto, archivo.readText())
        assertFalse("Nunca debe escribirse en la galería", archivo.path.contains("/Pictures/"))
    }

    @Test
    fun elQrSeDibujaYSeVuelveALeer() {
        val texto = "BEGIN:VCARD\r\nVERSION:3.0\r\nFN:Ana Pérez\r\nEND:VCARD\r\n"

        val bitmap =
            when (val resultado = generarCodigoQr(texto, 640)) {
                is Resultado.Fallo -> error(resultado.error.mensaje)
                is Resultado.Exito -> resultado.valor
            }

        assertEquals(640, bitmap.width)
        assertEquals(640, bitmap.height)
        val pixeles = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixeles, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val leido =
            QRCodeReader().decode(
                BinaryBitmap(
                    HybridBinarizer(
                        RGBLuminanceSource(bitmap.width, bitmap.height, pixeles),
                    ),
                ),
            )
        assertEquals(texto, leido.text)
    }
}
