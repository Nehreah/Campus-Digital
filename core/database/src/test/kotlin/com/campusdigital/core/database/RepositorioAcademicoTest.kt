package com.campusdigital.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Criterio de aceptación de la fase 4.7: reimportar dos veces no duplica. */
class RepositorioAcademicoTest {
    @Test
    fun `reimportar el mismo tabulado no duplica filas`() =
        runBlocking {
            conBase { base, repositorio ->
                val periodo = periodo()
                val programa = programa()
                val tabla = tabla(periodo)

                val primera = repositorio.importar(tabla, programa)
                val segunda = repositorio.importar(tabla, programa)

                assertIs<Resultado.Exito<ResultadoDeFusion>>(primera)
                assertEquals(2, primera.valor.nuevas)
                assertIs<Resultado.Exito<ResultadoDeFusion>>(segunda)
                assertEquals(0, segunda.valor.nuevas)
                assertEquals(0, segunda.valor.actualizadas)
                assertEquals(2, segunda.valor.sinCambios)
                assertEquals(2L, base.academicoQueries.contarAsignaturas().executeAsOne())
                assertEquals(1L, base.academicoQueries.contarMatriculas().executeAsOne())
                assertEquals(1L, base.academicoQueries.contarPeriodos().executeAsOne())
            }
        }

    @Test
    fun `una fila editada a mano sobrevive a la reimportacion`() =
        runBlocking {
            conBase { _, repositorio ->
                val periodo = periodo()
                val programa = programa()
                repositorio.importar(tabla(periodo), programa)
                val original =
                    repositorio
                        .asignaturas(periodo, programa.codigo)
                        .first { asignatura -> asignatura.codigo == "750001" }

                val edicion = repositorio.guardarEdicion(original.copy(nombre = "NOMBRE CORREGIDO"), programa.codigo)
                assertIs<Resultado.Exito<Unit>>(edicion)

                val segunda = repositorio.importar(tabla(periodo), programa)
                assertIs<Resultado.Exito<ResultadoDeFusion>>(segunda)
                assertEquals(1, segunda.valor.editadasConservadas)

                val corregida =
                    repositorio
                        .asignaturas(periodo, programa.codigo)
                        .first { asignatura -> asignatura.codigo == "750001" }
                assertEquals("NOMBRE CORREGIDO", corregida.nombre)
                assertTrue(corregida.editadoManual)
            }
        }

    @Test
    fun `guarda las sumas de control y el estimulo del periodo`() =
        runBlocking {
            conBase { base, repositorio ->
                val periodo = periodo()
                val programa = programa()

                repositorio.importar(tabla(periodo), programa)

                val matricula = base.academicoQueries.obtenerMatricula(periodo.clave, programa.codigo).executeAsOne()
                assertEquals(6, matricula.creditos_matriculados)
                assertEquals(3, matricula.creditos_aprobados)
                assertEquals(6, matricula.creditos_acumulados)
                assertEquals(4.5, matricula.promedio_semestral)
                assertEquals(1, matricula.estimulo_puesto)
            }
        }

    private suspend fun conBase(bloque: suspend (CampusDigitalBase, RepositorioAcademico) -> Unit) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            CampusDigitalBase.Schema.create(driver)
            val base = CampusDigitalBase(driver)
            bloque(base, RepositorioAcademicoSql(base))
        } finally {
            driver.close()
        }
    }

    private fun tabla(periodo: PeriodoAcademico): TablaDeTabulado =
        TablaDeTabulado(
            periodos =
                listOf(
                    TablaDePeriodo(
                        periodo = periodo,
                        asignaturas =
                            listOf(
                                asignatura(periodo, "750001", "01", nota = 4.5),
                                asignatura(periodo, "750002", "02", nota = 4.5),
                            ),
                        resumen =
                            ResumenDePeriodo(
                                creditosMatriculados = 6,
                                creditosAprobados = 3,
                                creditosAcumulados = 6,
                                promedioSemestral = 4.5,
                                estimuloPuesto = 1,
                            ),
                    ),
                ),
            promedioAcumulado = 4.5,
        )

    private fun asignatura(
        periodo: PeriodoAcademico,
        codigo: String,
        grupo: String,
        nota: Double?,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            nombre = "ASIGNATURA $codigo",
            creditos = 3,
            nota = nota,
        )

    private fun periodo(): PeriodoAcademico =
        PeriodoAcademico(
            anioInicio = 2025,
            mesInicio = MesAcademico.AGOSTO,
            anioFin = 2025,
            mesFin = MesAcademico.DICIEMBRE,
        )

    private fun programa(): ProgramaAcademico =
        ProgramaAcademico(
            codigo = "2724",
            nombre = "TECNOLOGÍA EN DESARROLLO DE SOFTWARE",
            jornada = "NOC",
        )
}
