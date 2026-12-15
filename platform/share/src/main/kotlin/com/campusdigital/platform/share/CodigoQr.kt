package com.campusdigital.platform.share

import android.graphics.Bitmap
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/**
 * Genera el código QR de la tarjeta de contacto (plan 8.2).
 *
 * Todo se calcula en el dispositivo y sin conexión. El texto suele ser la
 * tarjeta vCard, pero la función no conoce el perfil: solo dibuja lo que recibe.
 */
fun generarCodigoQr(
    texto: String,
    lado: Int = LADO_POR_DEFECTO,
): Resultado<Bitmap> {
    if (texto.isBlank()) return Resultado.Fallo(qrVacio)
    return when (val matriz = matrizQr(texto, lado)) {
        is Resultado.Fallo -> matriz
        is Resultado.Exito -> {
            try {
                Resultado.Exito(dibujar(matriz.valor))
            } catch (_: IllegalArgumentException) {
                Resultado.Fallo(qrNoGenerado)
            }
        }
    }
}

/**
 * Calcula la matriz de módulos del QR.
 *
 * Se separa del dibujo para poder comprobar en las pruebas JVM que el código
 * se vuelve a leer con el decodificador de ZXing.
 */
internal fun matrizQr(
    texto: String,
    lado: Int = LADO_POR_DEFECTO,
): Resultado<BitMatrix> {
    if (texto.isBlank()) return Resultado.Fallo(qrVacio)
    if (lado < LADO_MINIMO) return Resultado.Fallo(qrNoGenerado)
    return try {
        val pistas =
            mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to MARGEN,
            )
        Resultado.Exito(
            QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, lado, lado, pistas),
        )
    } catch (_: WriterException) {
        Resultado.Fallo(qrNoGenerado)
    } catch (_: IllegalArgumentException) {
        Resultado.Fallo(qrNoGenerado)
    }
}

private fun dibujar(matriz: BitMatrix): Bitmap {
    val ancho = matriz.width
    val alto = matriz.height
    val pixeles = IntArray(ancho * alto)
    for (y in 0 until alto) {
        for (x in 0 until ancho) {
            pixeles[(y * ancho) + x] = if (matriz.get(x, y)) NEGRO else BLANCO
        }
    }
    return Bitmap.createBitmap(pixeles, ancho, alto, Bitmap.Config.ARGB_8888)
}

private const val LADO_POR_DEFECTO = 720
private const val LADO_MINIMO = 64
private const val MARGEN = 2
private const val NEGRO = 0xFF000000.toInt()
private const val BLANCO = 0xFFFFFFFF.toInt()

private val qrVacio =
    ErrorDeOperacion(
        codigo = "qr_vacio",
        mensaje = "No hay datos para generar el código QR.",
    )

private val qrNoGenerado =
    ErrorDeOperacion(
        codigo = "qr_no_generado",
        mensaje = "No se pudo generar el código QR.",
    )
