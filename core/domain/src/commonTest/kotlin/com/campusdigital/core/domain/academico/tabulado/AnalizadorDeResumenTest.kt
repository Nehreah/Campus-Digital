package com.campusdigital.core.domain.academico.tabulado

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Lectura tolerante del resumen de finalización (plan 4.6). */
class AnalizadorDeResumenTest {
    @Test
    fun `lee el resumen como lo imprime el SIRA`() {
        val resumen =
            AnalizadorDeResumen.analizar(
                """
                Resumen de Finalización por periodo
                Créditos Matriculados: 20 Núm. Créd. Aprobados : 20 % Créd. Aprobados : 100%
                Num. Créd. Aprobados 4.82
                Créditos Acumulados: 20 20 Promedio Semestral :
                Acumulados:
                """.trimIndent(),
            )

        assertEquals(20, resumen.creditosMatriculados)
        assertEquals(20, resumen.creditosAprobados)
        assertEquals(20, resumen.creditosAcumulados)
        assertEquals(4.82, resumen.promedioSemestral)
    }

    @Test
    fun `acepta el promedio despues de su etiqueta y una coma decimal`() {
        val resumen =
            AnalizadorDeResumen.analizar(
                "Créditos Matriculados: 14 Núm. Créd. Aprobados : 0 " +
                    "Créditos Acumulados: 35 35 Promedio Semestral : 3,86",
            )

        assertEquals(14, resumen.creditosMatriculados)
        assertEquals(0, resumen.creditosAprobados)
        assertEquals(35, resumen.creditosAcumulados)
        assertEquals(3.86, resumen.promedioSemestral)
    }

    @Test
    fun `tolera un periodo en curso sin promedio ni estimulo`() {
        val resumen =
            AnalizadorDeResumen.analizar(
                "Créditos Matriculados: 14 Núm. Créd. Aprobados : 0 Créditos Acumulados: 35 35 Promedio Semestral :",
            )

        assertNull(resumen.promedioSemestral)
        assertNull(resumen.estimuloPuesto)
    }

    @Test
    fun `lee el estimulo con acento roto`() {
        val resumen = AnalizadorDeResumen.analizar("ESTíMULOS ACADÉMICO, Puesto ocupado: 1")

        assertEquals(1, resumen.estimuloPuesto)
    }

    @Test
    fun `lee el promedio acumulado en cualquiera de los dos ordenes`() {
        assertEquals(4.41, AnalizadorDeResumen.promedioAcumulado("Promedio Total Acumulado del estudiante: 4.41"))
        assertEquals(4.41, AnalizadorDeResumen.promedioAcumulado("4.41\nPromedio Total Acumulado del estudiante:"))
    }
}
