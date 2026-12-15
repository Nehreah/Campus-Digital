package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.CatalogoRepresentacion
import com.campusdigital.feature.asuntos.SeccionAsuntos
import org.junit.Assert.*
import org.junit.Test

class CatalogoRepresentacionTest {
    @Test fun seccionesDisponibles() {
        for (s in listOf(SeccionAsuntos.CONSEJOS, SeccionAsuntos.REPRESENTANTES)) {
            assertFalse(s.enConstruccion)
            assertEquals(SeccionAsuntos.AUTOSUFICIENCIA, s.padre)
            assertTrue(CatalogoRepresentacion.fichas(s).isNotEmpty())
        }
        assertFalse(SeccionAsuntos.ORGANIZACIONES.enConstruccion)
        assertEquals(6, CatalogoRepresentacion.fichas(SeccionAsuntos.ORGANIZACIONES).size)
    }
    @Test fun identificadoresYContenido() {
        val fichas = CatalogoRepresentacion.consejos + CatalogoRepresentacion.representantes
        assertEquals(9, fichas.size)
        assertEquals(fichas.size, fichas.map { it.id }.toSet().size)
        assertTrue(fichas.all { it.id.matches(Regex("[a-z_]+")) && it.titulo.isNotBlank() && it.descripcion.isNotBlank() })
    }
    @Test fun fuentesInstitucionales() {
        val fuentes = CatalogoRepresentacion.fuentes
        assertEquals(7, fuentes.map { it.url }.distinct().size)
        for (f in fuentes) {
            val u = java.net.URI(f.url)
            assertEquals("https", u.scheme)
            assertTrue(u.host.endsWith(".univalle.edu.co"))
        }
        assertTrue((CatalogoRepresentacion.consejos + CatalogoRepresentacion.representantes).all { it.fuente in fuentes })
    }
    @Test fun organizacionesConFuentesYSinContactos() {
        val fichas = CatalogoRepresentacion.organizaciones
        val fuentes = CatalogoRepresentacion.fuentesPara(SeccionAsuntos.ORGANIZACIONES)
        assertEquals(5, fuentes.map { it.url }.distinct().size)
        assertEquals(6, fichas.map { it.id }.distinct().size)
        assertTrue(fichas.all { it.fuente in fuentes && it.descripcion.isNotBlank() && !it.descripcion.contains('@') })
        assertTrue(fuentes.all { java.net.URI(it.url).let { u -> u.scheme == "https" && u.host.endsWith(".univalle.edu.co") } })
    }
    @Test fun organizacionesNoConfundeReconocimientoConBeneficios() {
        assertTrue(CatalogoRepresentacion.organizaciones.single { it.id == "reconocimiento" }.descripcion.contains("no adquiere automáticamente"))
        assertTrue(CatalogoRepresentacion.organizaciones.single { it.id == "grupos_trabajo" }.descripcion.contains("No equivalen"))
    }
    @Test fun noConfundeConvocatoriaConTitularVigente() {
        val eleccion = CatalogoRepresentacion.representantes.single { it.id == "eleccion" }
        assertTrue(eleccion.descripcion.contains("no demuestra por sí sola"))
        assertEquals("2026-12-14", CatalogoRepresentacion.revisionDocumental)
    }
}
