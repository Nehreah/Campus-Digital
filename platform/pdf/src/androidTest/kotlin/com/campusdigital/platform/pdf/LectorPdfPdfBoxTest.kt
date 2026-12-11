package com.campusdigital.platform.pdf

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.analizarTabulado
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
import java.io.ByteArrayOutputStream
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
    fun leeDosPaginasYOrdenaLasLineasPorPosicion() =
        runBlocking {
            val archivo = crearPdfDePrueba()
            val resultado = archivo.inputStream().use { lector.leer(it) }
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
    fun unArchivoQueNoEsPdfDevuelveUnFalloSeguro() =
        runBlocking {
            val resultado = lector.leer("no es un pdf".byteInputStream())

            val fallo = resultado as Resultado.Fallo
            assertEquals("pdf_ilegible", fallo.error.codigo)
        }

    @Test
    fun unPdfConMasPaginasDelLimiteSeRechaza() =
        runBlocking {
            val estricto = LectorPdfPdfBox(contexto, LimitesDePdf(paginasMaximas = 1))
            val archivo = crearPdfDePrueba()

            val resultado = archivo.inputStream().use { estricto.leer(it) }

            val fallo = resultado as Resultado.Fallo
            assertEquals("pdf_demasiadas_paginas", fallo.error.codigo)
        }

    @Test
    fun extraeYAnalizaUnaFilaConColumnasSeparadas() =
        runBlocking {
            val bytes = ByteArrayOutputStream()
            PDDocument().use { pdf ->
                val pagina = PDPage()
                pdf.addPage(pagina)
                PDPageContentStream(pdf, pagina).use { contenido ->
                    contenido.escribir("Estudiante : 202500001 -- ANA PRUEBA", 35f, 740f)
                    contenido.escribir("Programa Académico : 9999-00-NOC-PROGRAMA DE PRUEBA", 35f, 710f)
                    contenido.escribir("PERIODO: AGOSTO/2025 - DICIEMBRE/2025", 35f, 660f)
                    contenido.escribir("CÓDIGO", 35f, 630f)
                    contenido.escribir("GR", 90f, 630f)
                    contenido.escribir("ASIGNATURA", 130f, 630f)
                    contenido.escribir("CRD", 360f, 630f)
                    contenido.escribir("CAL", 390f, 630f)
                    contenido.escribir("750001", 35f, 600f)
                    contenido.escribir("01", 90f, 600f)
                    contenido.escribir("MATEMÁTICAS BÁSICAS", 130f, 600f)
                    contenido.escribir("3", 360f, 600f)
                    contenido.escribir("4.6", 390f, 600f)
                }
                pdf.save(bytes)
            }
            val leido = bytes.toByteArray().inputStream().use { lector.leer(it) } as Resultado.Exito
            val tabulado = (analizarTabulado(leido.valor) as Resultado.Exito).valor
            val tabla = tabulado.tabla
            val periodo = tabla.periodos.single()
            val asignatura = periodo.asignaturas.single()

            assertEquals("MATEMÁTICAS BÁSICAS", asignatura.nombre)
            assertEquals(3, asignatura.creditos)
            assertEquals(4.6, asignatura.nota ?: 0.0, 0.0)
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
                // La última línea del arreglo va más arriba en la página.
                contenido.escribir(linea, 72f, 700f + indice * 40f)
            }
        }
        return pagina
    }

    private fun PDPageContentStream.escribir(
        texto: String,
        x: Float,
        y: Float,
    ) {
        beginText()
        setFont(PDType1Font.HELVETICA, 12f)
        newLineAtOffset(x, y)
        showText(texto)
        endText()
    }
}
