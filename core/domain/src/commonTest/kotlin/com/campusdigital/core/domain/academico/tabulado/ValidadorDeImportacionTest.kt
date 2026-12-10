package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Validación previa a la fusión y al guardado (plan 4.7). */
class ValidadorDeImportacionTest {
    @Test
    fun `descarta duplicados de la misma clave y avisa`() {
        val periodo = periodo()
        val tabla =
            tabla(
                periodo,
                listOf(
                    asignatura(periodo, "750001", "01"),
                    asignatura(periodo, "750001", "01", nombre = "REPETIDA"),
                ),
            )

        val resultado = ValidadorDeImportacion.validar(tabla)

        assertIs<Resultado.Exito<TablaDeTabulado>>(resultado)
        val tabulado = resultado.valor
        val periodoValidado = tabulado.periodos.single()
        assertEquals(1, periodoValidado.asignaturas.size)
        assertTrue(tabulado.advertencias.any { it.codigo == "asignatura_duplicada" })
    }

    @Test
    fun `avisa de una nota fuera de rango sin abortar`() {
        val periodo = periodo()
        val tabla = tabla(periodo, listOf(asignatura(periodo, "750001", "01", nota = 7.0)))

        val resultado = ValidadorDeImportacion.validar(tabla)

        assertIs<Resultado.Exito<TablaDeTabulado>>(resultado)
        val tabulado = resultado.valor
        val periodoValidado = tabulado.periodos.single()
        assertEquals(1, periodoValidado.asignaturas.size)
        assertTrue(tabulado.advertencias.any { it.codigo == "nota_invalida" })
    }

    @Test
    fun `avisa de una fecha en una asignatura no cancelada`() {
        val periodo = periodo()
        val tabla =
            tabla(
                periodo,
                listOf(asignatura(periodo, "750001", "01", fechaCancelacion = "2025-09-12")),
            )

        val resultado = ValidadorDeImportacion.validar(tabla)

        assertIs<Resultado.Exito<TablaDeTabulado>>(resultado)
        assertTrue(resultado.valor.advertencias.any { it.codigo == "fecha_sin_cancelacion" })
    }

    @Test
    fun `una tabla correcta no agrega advertencias`() {
        val periodo = periodo()
        val tabla =
            tabla(
                periodo,
                listOf(
                    asignatura(periodo, "750001", "01"),
                    asignatura(
                        periodo,
                        "750002",
                        "02",
                        estado = EstadoAsignatura.CANCELADA,
                        nota = null,
                        fechaCancelacion = "2025-09-12",
                    ),
                ),
            )

        val resultado = ValidadorDeImportacion.validar(tabla)

        assertIs<Resultado.Exito<TablaDeTabulado>>(resultado)
        assertTrue(resultado.valor.advertencias.isEmpty())
    }

    private fun tabla(
        periodo: PeriodoAcademico,
        asignaturas: List<AsignaturaCursada>,
    ): TablaDeTabulado =
        TablaDeTabulado(
            periodos =
                listOf(
                    TablaDePeriodo(
                        periodo = periodo,
                        asignaturas = asignaturas,
                        resumen = ResumenDePeriodo(creditosMatriculados = 6, promedioSemestral = 4.0),
                    ),
                ),
        )

    private fun asignatura(
        periodo: PeriodoAcademico,
        codigo: String,
        grupo: String,
        nombre: String = "ASIGNATURA $codigo",
        nota: Double? = 4.0,
        estado: EstadoAsignatura = EstadoAsignatura.CURSADA,
        fechaCancelacion: String? = null,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            nombre = nombre,
            creditos = 3,
            nota = nota,
            estado = estado,
            fechaCancelacion = fechaCancelacion,
        )

    private fun periodo(): PeriodoAcademico =
        PeriodoAcademico(
            anioInicio = 2025,
            mesInicio = MesAcademico.AGOSTO,
            anioFin = 2025,
            mesFin = MesAcademico.DICIEMBRE,
        )
}
