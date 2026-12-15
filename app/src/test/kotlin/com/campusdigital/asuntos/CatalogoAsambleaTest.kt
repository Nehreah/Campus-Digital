package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.CatalogoAsamblea
import com.campusdigital.feature.asuntos.FichaAsamblea
import com.campusdigital.feature.asuntos.FuenteAsamblea
import com.campusdigital.feature.asuntos.SeccionAsuntos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoAsambleaTest {
    @Test
    fun contenidoDisponibleYFuentesPresentes() {
        val catalogo = CatalogoAsamblea.orientativo
        assertFalse(SeccionAsuntos.ASAMBLEA.enConstruccion)
        assertEquals(4, catalogo.fichas.size)
        assertEquals(7, catalogo.mociones.size)
        assertTrue((catalogo.fichas + catalogo.mociones).all { it.fuente.url.startsWith("https://") })
    }

    @Test
    fun catalogoAdmiteOtraSeleccion() {
        val base = CatalogoAsamblea.orientativo
        val reducido = CatalogoAsamblea(base.fichas, base.mociones.take(2))
        assertEquals(2, reducido.mociones.size)
    }

    @Test
    fun rechazaIdentificadoresDuplicados() {
        val ficha = CatalogoAsamblea.orientativo.fichas.first()
        assertTrue(runCatching { CatalogoAsamblea(listOf(ficha), listOf(ficha)) }.isFailure)
    }

    @Test
    fun rechazaFuentesNoHttpsYTextoVacio() {
        val ficha = FichaAsamblea("ejemplo", "Título", "Descripción", FuenteAsamblea("Fuente", "http://example.org"))
        assertTrue(runCatching { CatalogoAsamblea(listOf(ficha), emptyList()) }.isFailure)
        assertTrue(runCatching {
            CatalogoAsamblea(listOf(ficha.copy(descripcion = "", fuente = CatalogoAsamblea.guiaUtd)), emptyList())
        }.isFailure)
    }
}
