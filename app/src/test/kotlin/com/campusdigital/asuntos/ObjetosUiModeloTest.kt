package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.*
import kotlin.test.*

class ObjetosUiModeloTest {
    private val objetos = listOf(
        ObjetoUi("a", "Lápiz azul", "Pequeño", "Biblioteca", "2026-12-01", EstadoObjetoUi.PERDIDO),
        ObjetoUi("b", "Cuaderno", "Azul", "Biblioteca", "2026-12-02", EstadoObjetoUi.ENCONTRADO),
        ObjetoUi("c", "Bolso", "Gris", "Edificio A", null, EstadoObjetoUi.ENTREGADO),
    )
    @Test fun normalizaTildesYMayusculas() = assertEquals(listOf("a"), filtrarObjetos(objetos, "LAPIZ", null).map { it.id })
    @Test fun combinaPalabrasYEstado() = assertEquals(listOf("b"), filtrarObjetos(objetos, "azul biblioteca", EstadoObjetoUi.ENCONTRADO).map { it.id })
    @Test fun ordenEstableYFechaAusente() = assertEquals(listOf("b", "a", "c"), filtrarObjetos(objetos, "", null).map { it.id })
    @Test fun permiteEstadoEntregadoYVacio() {
        assertEquals(listOf("c"), filtrarObjetos(objetos, "", EstadoObjetoUi.ENTREGADO).map { it.id })
        assertTrue(filtrarObjetos(objetos, "no existe", null).isEmpty())
    }
    @Test fun borradorGenericoSinDatos() {
        val (asunto, cuerpo) = plantillaReporteObjeto(EstadoObjetoUi.PERDIDO)
        assertEquals("Reporte de objeto perdido", asunto)
        assertTrue(cuerpo.contains("Lugar aproximado:"))
        assertFalse(cuerpo.contains("Biblioteca"))
        assertFailsWith<IllegalArgumentException> { plantillaReporteObjeto(EstadoObjetoUi.ENTREGADO) }
    }
    @Test fun destinoRestaurable() {
        assertEquals(SeccionAsuntos.OBJETOS, SeccionAsuntos.desdeId("objetos"))
        assertEquals(SeccionAsuntos.INICIO, SeccionAsuntos.OBJETOS.padre)
    }
}
