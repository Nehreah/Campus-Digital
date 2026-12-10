package com.campusdigital.platform.pdf

import android.content.Context
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.DocumentoPdf
import com.campusdigital.core.domain.academico.importar.LectorPdf
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Lector basado en PdfBox-Android (plan 4.2).
 *
 * PdfBox se inicializa una vez con el contexto de la app para resolver sus
 * recursos. La extracción corre en `Dispatchers.IO`, respeta [limites] y
 * devuelve bloques ya ordenados por posición de lectura.
 */
class LectorPdfPdfBox(
    contexto: Context,
    private val limites: LimitesDePdf = LimitesDePdf(),
) : LectorPdf {
    init {
        PDFBoxResourceLoader.init(contexto.applicationContext)
    }

    @Suppress("SwallowedException") // El detalle se descarta a propósito: no se filtra al usuario.
    override suspend fun leer(entrada: InputStream): Resultado<DocumentoPdf> =
        withContext(Dispatchers.IO) {
            val bytes =
                leerConLimite(entrada, limites.tamanoMaximoBytes)
                    ?: return@withContext fallo(
                        "pdf_demasiado_grande",
                        "El PDF supera el tamaño máximo permitido.",
                    )
            try {
                PDDocument.load(ByteArrayInputStream(bytes)).use { documento ->
                    if (documento.numberOfPages > limites.paginasMaximas) {
                        return@use fallo(
                            "pdf_demasiadas_paginas",
                            "El PDF supera el número de páginas permitido.",
                        )
                    }
                    Resultado.Exito(DocumentoPdf(extraerPaginas(documento, limites)))
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: TiempoExcedido) {
                fallo("pdf_tiempo_excedido", "El análisis del PDF tardó demasiado.")
            } catch (error: Exception) {
                fallo("pdf_ilegible", "No se pudo leer el PDF.")
            }
        }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
}

/**
 * Copia [entrada] a memoria sin pasar de [maximo] bytes.
 *
 * Devuelve `null` si el archivo es mayor: así se rechaza antes de dárselo al
 * parser y no se reserva memoria de más.
 */
internal fun leerConLimite(
    entrada: InputStream,
    maximo: Int,
): ByteArray? {
    val salida = ByteArrayOutputStream()
    val buffer = ByteArray(TAMANO_BUFFER)
    var total = 0
    var leidos = entrada.read(buffer)
    while (leidos >= 0) {
        if (leidos > 0) {
            total += leidos
            if (total > maximo) return null
            salida.write(buffer, 0, leidos)
        }
        leidos = entrada.read(buffer)
    }
    return salida.toByteArray()
}

private const val TAMANO_BUFFER = 8 * 1024
