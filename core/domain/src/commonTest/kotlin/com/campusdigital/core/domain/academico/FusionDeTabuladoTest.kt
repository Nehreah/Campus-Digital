package com.campusdigital.core.domain.academico

import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlin.test.Test
import kotlin.test.assertEquals

/** Fusión idempotente por periodo + código + grupo (plan 4.7). */
class FusionDeTabuladoTest {
    @Test
    fun `reimportar las mismas filas no duplica ni cambia`() {
        val importadas = listOf(asignatura("750001", "01"), asignatura("750002", "02"))

        val primera = FusionDeTabulado.fusionar(emptyList(), importadas)
        val segunda = FusionDeTabulado.fusionar(primera.asignaturas, importadas)

        assertEquals(2, primera.total)
        assertEquals(2, segunda.total)
        assertEquals(2, segunda.nuevas + segunda.actualizadas + segunda.sinCambios)
        assertEquals(0, segunda.nuevas)
        assertEquals(0, segunda.actualizadas)
        assertEquals(2, segunda.sinCambios)
        assertEquals(primera.asignaturas, segunda.asignaturas)
    }

    @Test
    fun `actualiza una fila que no fue editada a mano`() {
        val existente = asignatura("750001", "01", nombre = "NOMBRE VIEJO")
        val importada = asignatura("750001", "01", nombre = "NOMBRE NUEVO")

        val fusion = FusionDeTabulado.fusionar(listOf(existente), listOf(importada))

        assertEquals(1, fusion.total)
        assertEquals(1, fusion.actualizadas)
        assertEquals("NOMBRE NUEVO", fusion.asignaturas.single().nombre)
    }

    @Test
    fun `conserva una fila editada a mano aunque el pdf traiga otro valor`() {
        val existente = asignatura("750001", "01", nombre = "CORREGIDO").copy(editadoManual = true)
        val importada = asignatura("750001", "01", nombre = "DEL PDF")

        val fusion = FusionDeTabulado.fusionar(listOf(existente), listOf(importada))

        assertEquals(1, fusion.total)
        assertEquals(1, fusion.editadasConservadas)
        assertEquals("CORREGIDO", fusion.asignaturas.single().nombre)
        assertEquals(true, fusion.asignaturas.single().editadoManual)
    }

    @Test
    fun `mantiene las filas que ya no aparecen en el pdf`() {
        val existente = asignatura("750001", "01")
        val importada = asignatura("750002", "02")

        val fusion = FusionDeTabulado.fusionar(listOf(existente), listOf(importada))

        assertEquals(2, fusion.total)
        assertEquals(1, fusion.nuevas)
        assertEquals(setOf("750001", "750002"), fusion.asignaturas.map { it.codigo }.toSet())
    }

    private fun asignatura(
        codigo: String,
        grupo: String,
        nombre: String = "ASIGNATURA $codigo",
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodo(),
            codigo = codigo,
            grupo = grupo,
            nombre = nombre,
            creditos = 3,
            nota = 4.0,
            estado = EstadoAsignatura.CURSADA,
        )

    private fun periodo(): PeriodoAcademico =
        PeriodoAcademico(
            anioInicio = 2025,
            mesInicio = MesAcademico.AGOSTO,
            anioFin = 2025,
            mesFin = MesAcademico.DICIEMBRE,
        )
}
