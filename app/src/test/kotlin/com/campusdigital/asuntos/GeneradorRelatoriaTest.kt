package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.BorradorRelatoria
import com.campusdigital.feature.asuntos.EsquemaRelatoria
import com.campusdigital.feature.asuntos.GeneradorRelatoria
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

class GeneradorRelatoriaTest {
    private val base = mapOf("ASAMBLEA" to "Reunión A & B <C>", "FECHA" to "2026-12-14", "DESARROLLO" to "Línea uno\nLínea dos")
    private fun plantilla(): File = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
        .map { File(it, "content/templates/assets/${GeneradorRelatoria.RECURSO}") }.first { it.isFile }
    private fun generar(acta: BorradorRelatoria) = plantilla().inputStream().use { GeneradorRelatoria.generar(it, acta) }
    private fun partes(bytes: ByteArray): Map<String, ByteArray> = ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
        buildMap { while (true) { val e = zip.nextEntry ?: break; put(e.name, zip.readBytes()) } }
    }

    @Test fun rellenaPlantillaRealYClonaFilas() {
        val acta = BorradorRelatoria(base, listOf(mapOf("AGENDA_TEMA" to "Uno"), emptyMap(), mapOf("AGENDA_TEMA" to "Dos")),
            listOf(mapOf("MOCION_TEXTO" to "Propuesta 1"), mapOf("MOCION_TEXTO" to "Propuesta 2")),
            listOf(mapOf("COMPROMISO_TEXTO" to "Tarea 1"), mapOf("COMPROMISO_TEXTO" to "Tarea 2")))
        val original = partes(plantilla().readBytes())
        val partes = partes(generar(acta))
        assertEquals(original.keys, partes.keys)
        assertTrue(partes.filterKeys { it != "word/document.xml" }.all { (k, v) -> v.contentEquals(original.getValue(k)) })
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder()
            .parse(ByteArrayInputStream(partes.getValue("word/document.xml")))
        val w = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
        val nodes = doc.getElementsByTagNameNS(w, "t")
        val textos = (0 until nodes.length).map { nodes.item(it).textContent }
        assertTrue(textos.none { "{{" in it })
        assertTrue(listOf("Reunión A & B <C>", "Línea uno", "Línea dos", "Uno", "Dos", "1", "2", "Propuesta 2", "Tarea 2").all { it in textos })
        assertTrue(doc.getElementsByTagNameNS(w, "br").length >= 2)
        val tablas = doc.getElementsByTagNameNS(w, "tbl")
        assertTrue(listOf(1, 3, 5).all { (tablas.item(it) as org.w3c.dom.Element).getElementsByTagNameNS(w, "tr").length == 3 })
    }

    @Test fun seccionesOpcionalesVacias() { assertTrue(generar(BorradorRelatoria(base)).isNotEmpty()) }
    @Test fun rechazaFechaHoraYNombreInvalidos() {
        assertEquals(3, EsquemaRelatoria.errores(BorradorRelatoria(base + mapOf("ASAMBLEA" to "", "FECHA" to "2026-02-30", "HORA_FIN" to "25:00"))).size)
    }
    @Test fun rechazaVotosYFilasInvalidos() {
        assertTrue(EsquemaRelatoria.errores(BorradorRelatoria(base, mociones = listOf(mapOf("MOCION_FAVOR" to "-1")))).size >= 2)
        assertTrue(EsquemaRelatoria.errores(BorradorRelatoria(base, agenda = List(31) { mapOf("AGENDA_TEMA" to "X") })).isNotEmpty())
    }
    @Test fun rechazaTextoReservadoYPlantillaCorrupta() {
        for (valor in listOf("{{FECHA}}", "\u0000", "X".repeat(12001))) assertTrue(EsquemaRelatoria.errores(BorradorRelatoria(base + ("DESARROLLO" to valor))).isNotEmpty())
        assertTrue(runCatching { GeneradorRelatoria.generar(ByteArrayInputStream(byteArrayOf(1, 2)), BorradorRelatoria(base)) }.isFailure)
    }
}
