package com.campusdigital.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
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

    @Test
    fun `el historial ordena periodos y separa asignaturas de distintos programas`() =
        runBlocking {
            conBase { _, repositorio ->
                val anterior = periodo()
                val reciente = anterior.copy(anioInicio = 2026, anioFin = 2026)
                val programa = programa()
                val otroPrograma = programa.copy(codigo = "9999")
                val otroPeriodo = tabla(anterior).periodos.single()
                val cancelada = otroPeriodo.asignaturas.first().copy(estado = EstadoAsignatura.CANCELADA)

                repositorio.importar(tabla(reciente), programa)
                repositorio.importar(tabla(anterior), programa)
                repositorio.importar(
                    TablaDeTabulado(listOf(otroPeriodo.copy(asignaturas = listOf(cancelada)))),
                    otroPrograma,
                )

                val historial = assertIs<Resultado.Exito<List<MatriculaSemestre>>>(repositorio.historial()).valor
                assertEquals(listOf(anterior, anterior, reciente), historial.map { it.periodo })
                assertEquals(listOf(programa, otroPrograma, programa), historial.map { it.programa })
                assertEquals(listOf(2, 1, 2), historial.map { it.asignaturas.size })
                assertEquals(listOf(cancelada), historial[1].asignaturas)
                assertEquals(1, historial.last().estimuloPuesto)
            }
        }

    @Test
    fun `la importacion guarda el perfil y conserva las correcciones de la vista previa`() =
        runBlocking {
            conBase { base, repositorio ->
                val perfiles = RepositorioDePerfilSql(base)
                perfiles.guardar(Perfil(nombre = "Inicial", telefono = "3001234567"))
                val revisado = Perfil(nombre = "Ana", apellido = "Pérez", codigo = "202500001")
                val periodo = periodo()
                val programa = programa()
                val original = tabla(periodo)
                val grupo = original.periodos.single()
                val corregida = grupo.asignaturas.first().copy(nombre = "CORREGIDA", editadoManual = true)
                val editada = original.copy(periodos = listOf(grupo.copy(asignaturas = listOf(corregida))))

                val repoFijo = RepositorioAcademicoSql(base) { 2026 to MesAcademico.DICIEMBRE }
                assertIs<Resultado.Exito<ResultadoDeFusion>>(repoFijo.importar(editada, programa, revisado))
                val reimportacion =
                    assertIs<Resultado.Exito<ResultadoDeFusion>>(repoFijo.importar(original, programa, revisado))
                assertEquals(1, reimportacion.valor.editadasConservadas)
                assertEquals(2, reimportacion.valor.total)
                assertTrue(repoFijo.hayImportacion())
                assertEquals(
                    revisado.copy(carrera = programa.nombre, telefono = "3001234567", semestre = 3),
                    perfiles.obtener(),
                )
            }
        }

    @Test
    fun `un fallo al insertar asignaturas revierte el perfil y los periodos`() =
        runBlocking {
            conBase(configurar = { driver ->
                driver.execute(
                    null,
                    """
                    CREATE TRIGGER interrumpir_importacion BEFORE INSERT ON asignatura_cursada
                    WHEN NEW.codigo = '750002'
                    BEGIN SELECT RAISE(ABORT, 'prueba de transaccion'); END
                    """.trimIndent(),
                    0,
                )
            }) { base, repositorio ->
                val perfiles = RepositorioDePerfilSql(base)
                val original = Perfil(nombre = "Inicial")
                perfiles.guardar(original)

                val resultado = repositorio.importar(tabla(periodo()), programa(), Perfil(nombre = "Ana"))

                assertIs<Resultado.Fallo>(resultado)
                assertEquals(original, perfiles.obtener())
                assertEquals(0L, base.academicoQueries.contarPeriodos().executeAsOne())
                assertEquals(0L, base.academicoQueries.contarMatriculas().executeAsOne())
                assertTrue(!repositorio.hayImportacion())
            }
        }

    @Test
    fun `al importar tabulado actualiza el semestre del perfil y sincroniza perfiles previos`() =
        runBlocking {
            conBase { base, _ ->
                val perfiles = RepositorioDePerfilSql(base)
                perfiles.guardar(Perfil(nombre = "Ana", semestre = 1))

                val repoEnDiciembre2026 = RepositorioAcademicoSql(base) { 2026 to MesAcademico.DICIEMBRE }
                val resultado = repoEnDiciembre2026.importar(tabla(periodo()), programa(), Perfil(nombre = "Ana"))

                assertIs<Resultado.Exito<*>>(resultado)
                assertEquals(3, perfiles.obtener()?.semestre)

                perfiles.guardar(Perfil(nombre = "Ana", semestre = 1))
                val sincronizado = repoEnDiciembre2026.sincronizarSemestreActual(2026, MesAcademico.DICIEMBRE)
                assertEquals(3, sincronizado)
                assertEquals(3, perfiles.obtener()?.semestre)
            }
        }

    private suspend fun conBase(
        configurar: (JdbcSqliteDriver) -> Unit = {},
        bloque: suspend (CampusDigitalBase, RepositorioAcademicoSql) -> Unit,
    ) {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            CampusDigitalBase.Schema.create(driver)
            configurar(driver)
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
