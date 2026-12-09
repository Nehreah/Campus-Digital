package com.campusdigital.platform.pdf

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.campusdigital.core.common.resultado.Resultado
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Criterio de aceptación de la fase 4.2: el PDF se lee en orden de posición.
 *
 * Se compila con `./gradlew check`; para ejecutarla hace falta un emulador o un
 * dispositivo, porque PdfBox-Android necesita el contexto y sus recursos.
 */
@RunWith(AndroidJUnit4::class)
class LectorPdfPdfBoxTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val archivos = mutableListOf<File>()

    private lateinit var lector: LectorPdfPdfBox

    @Before
    fun preparar() {
        lector = LectorPdfPdfBox(contexto)
    }

    @After
    fun borrarArchivos() {
        archivos.forEach { it.delete() }
    }

    @Test
    fun `lee dos paginas y ordena las lineas por posicion`() =
        runBlocking {
            val archivo = crearPdfDePrueba()
            val resultado = lector.leer(archivo.inputStream())
            assertTrue(resultado is Resultado.Exito)
            val documento = (resultado as Resultado.Exito<DocumentoPdf>).valor

            assertEquals(2, documento.totalPaginas)
            assertEquals(
                listOf("PRIMERA LÍNEA", "SEGUNDA LÍNEA"),
                documento.paginas[0].bloques.map { it.texto },
            )
            val segundaPagina = documento.paginas[1].bloques.single()
            assertEquals("PÁGINA DOS", segundaPagina.texto)
        }

    @Test
    fun `un archivo que no es pdf devuelve un fallo seguro`() =
        runBlocking {
            val resultado = lector.leer("no es un pdf".byteInputStream())

            val fallo = resultado as Resultado.Fallo
            assertEquals("pdf_ilegible", fallo.error.codigo)
        }

    @Test
    fun `un pdf con mas paginas del limite se rechaza`() =
        runBlocking {
            val estricto = LectorPdfPdfBox(contexto, LimitesDePdf(paginasMaximas = 1))
            val archivo = crearPdfDePrueba()

            val resultado = estricto.leer(archivo.inputStream())

            val fallo = resultado as Resultado.Fallo
            assertEquals("pdf_demasiadas_paginas", fallo.error.codigo)
        }

    private fun crearPdfDePrueba(): File {
        val archivo = File(contexto.cacheDir, "prueba_${System.nanoTime()}.pdf")
        archivos += archivo
        PDDocument().use { documento ->
            paginaConLineas(documento, "SEGUNDA LÍNEA", "PRIMERA LÍNEA")
            paginaConLineas(documento, "PÁGINA DOS")
            documento.save(archivo)
        }
        return archivo
    }

    private fun paginaConLineas(
        documento: PDDocument,
        vararg lineas: String,
    ): PDPage {
        val pagina = PDPage()
        documento.addPage(pagina)
        PDPageContentStream(documento, pagina).use { contenido ->
            lineas.forEachIndexed { indice, linea ->
                contenido.beginText()
                contenido.setFont(PDType1Font.HELVETICA, 12f)
                // La última línea del arreglo va más arriba en la página.
                contenido.newLineAtOffset(72f, 700f + indice * 40f)
                contenido.showText(linea)
                contenido.endText()
            }
        }
        return pagina
    }
}
