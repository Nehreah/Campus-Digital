package com.campusdigital.core.domain.academico.carrera

import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MetricasAcademicasTest {
    @Test
    fun `pondera por creditos y trunca despues de promediar`() {
        val asignaturas = listOf(asignatura(1, 2.0), asignatura(2, 4.95), asignatura(3, 4.999))

        assertEquals(4.48, calcularMetricas(asignaturas).promedioPonderado)
        assertEquals(4.99, calcularMetricas(listOf(asignatura(2, 4.999))).promedioPonderado)
    }

    @Test
    fun `separa canceladas pendientes y aprobadas con el umbral indicado`() {
        val asignaturas =
            listOf(
                asignatura(2, 3.5),
                asignatura(3, null),
                asignatura(4, 5.0).copy(estado = EstadoAsignatura.CANCELADA),
            )

        assertEquals(MetricasAcademicas(3.5, 5, 0, 4), calcularMetricas(asignaturas, minimoAprobatorio = 4.0))
        assertEquals(2L, calcularMetricas(asignaturas).creditosAprobados)
    }

    @Test
    fun `sin notas validas con peso no hay promedio`() {
        val asignaturas = listOf(asignatura(3, null), asignatura(3, Double.NaN), asignatura(0, 5.0))

        assertNull(calcularMetricas(asignaturas).promedioPonderado)
        assertEquals(0.0, calcularMetricas(listOf(asignatura(3, 0.0))).promedioPonderado)
    }

    @Test
    fun `la evolucion deja sin promedio los periodos pendientes y distingue una nota de cero`() {
        val primero = matricula(asignatura(1, 4.0)).copy(estimuloPuesto = 1)
        val segundo = matricula(asignatura(3, 0.0))
        val enCurso = matricula(asignatura(3, null))
        val resumen = resumirHistorial(listOf(primero, segundo, enCurso))

        assertEquals(listOf(4.0, 0.0, null), resumen.evolucion.map { it.promedio })
        assertEquals(primero, resumen.mejor?.matricula)
        assertEquals(segundo, resumen.peor?.matricula)
        assertEquals(1.0, resumen.acumulado.promedioPonderado)
        assertEquals(1, resumen.estimulos)
    }

    @Test
    fun `si todos los periodos estan pendientes no hay mejor ni peor semestre`() {
        val resumen = resumirHistorial(listOf(matricula(asignatura(3, null))))

        assertNull(resumen.acumulado.promedioPonderado)
        assertNull(resumen.mejor)
        assertNull(resumen.peor)
    }

    private fun matricula(asignatura: AsignaturaCursada): MatriculaSemestre =
        MatriculaSemestre(
            periodo = asignatura.periodo,
            programa = ProgramaAcademico("001", "Programa de prueba"),
            asignaturas = listOf(asignatura),
        )

    private fun asignatura(
        creditos: Int,
        nota: Double?,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = PeriodoAcademico(2026, MesAcademico.FEBRERO, 2026, MesAcademico.JUNIO),
            codigo = "001",
            grupo = "01",
            nombre = "Asignatura de prueba",
            creditos = creditos,
            nota = nota,
        )
}
