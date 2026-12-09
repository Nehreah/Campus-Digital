package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.MitadDeAnio
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Pruebas del analizador del periodo del SIRA (plan 4.3). */
class AnalizadorDePeriodoTest {
    @Test
    fun `lee el rango del tabulado y devuelve la clave corta`() {
        val periodo = exito("AGOSTO/2025 - DICIEMBRE/2025")

        assertEquals(2025, periodo.anioInicio)
        assertEquals(MesAcademico.AGOSTO, periodo.mesInicio)
        assertEquals(2025, periodo.anioFin)
        assertEquals(MesAcademico.DICIEMBRE, periodo.mesFin)
        assertEquals(MitadDeAnio.SEGUNDA, periodo.mitad)
        assertEquals("II-2025", periodo.clave)
    }

    @Test
    fun `encuentra el rango aunque la linea traiga mas texto`() {
        val periodo = exito("Periodo académico: FEBRERO/2026 — JUNIO/2026 (matrícula)")

        assertEquals("I-2026", periodo.clave)
    }

    @Test
    fun `rechaza un texto sin rango de periodo`() {
        val resultado = AnalizadorDePeriodo.analizar("Tabulado de notas del estudiante")

        assertIs<Resultado.Fallo>(resultado)
        assertEquals("periodo_ilegible", resultado.error.codigo)
    }

    @Test
    fun `rechaza un periodo que termina antes de empezar`() {
        val resultado = AnalizadorDePeriodo.analizar("DICIEMBRE/2025 - AGOSTO/2025")

        assertIs<Resultado.Fallo>(resultado)
        assertEquals("periodo_invertido", resultado.error.codigo)
    }

    private fun exito(texto: String) = (AnalizadorDePeriodo.analizar(texto) as Resultado.Exito).valor
}
