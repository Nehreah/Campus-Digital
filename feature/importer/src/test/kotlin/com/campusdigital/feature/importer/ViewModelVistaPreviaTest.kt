package com.campusdigital.feature.importer

import com.campusdigital.core.common.resultado.ErrorDeOperacion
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Criterio de aceptación de la fase 4.8: una advertencia no aborta la importación. */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelVistaPreviaTest {
    private lateinit var repositorio: RepositorioFalso
    private lateinit var modelo: ViewModelVistaPrevia

    @BeforeEach
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = RepositorioFalso()
        modelo = ViewModelVistaPrevia()
    }

    @AfterEach
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `una advertencia no aborta la vista previa ni el guardado`() =
        runTest {
            modelo.cargar(tablaConNotaInvalida())

            val estado = modelo.estado.value
            assertNull(estado.errorGeneral)
            assertEquals(1, estado.totalAsignaturas)
            assertTrue(estado.advertencias.any { advertencia -> advertencia.codigo == "nota_invalida" })
            assertTrue(estado.puedeGuardar)

            guardar()

            assertEquals(true, modelo.estado.value.guardado)
            assertNotNull(repositorio.tabla)
        }

    @Test
    fun `editar un campo marca la fila como manual y la guarda asi`() =
        runTest {
            modelo.cargar(tablaValida())
            val estadoActual = modelo.estado.value
            val periodoEditable = estadoActual.periodos.single()
            val filaEditable = periodoEditable.filas.single()
            val clave = filaEditable.clave

            modelo.cambiarNombre(clave, "NOMBRE CORREGIDO")
            modelo.cambiarNota(clave, "4,7")
            guardar()

            val tablaGuardada = repositorio.tabla
            assertNotNull(tablaGuardada)
            val periodoGuardado = tablaGuardada.periodos.single()
            val guardada = periodoGuardado.asignaturas.single()
            assertEquals("NOMBRE CORREGIDO", guardada.nombre)
            assertEquals(4.7, guardada.nota)
            assertTrue(guardada.editadoManual)
        }

    @Test
    fun `un fallo del repositorio conserva las filas y muestra el error`() =
        runTest {
            repositorio.fallar = true
            modelo.cargar(tablaValida())

            guardar()

            val estado = modelo.estado.value
            assertEquals(1, estado.totalAsignaturas)
            assertEquals("importacion_fallida", estado.errorGeneral?.codigo)
            assertEquals(false, estado.guardando)
        }

    @Test
    fun `borrar la nota la deja sin calificar`() =
        runTest {
            modelo.cargar(tablaValida())
            val estadoActual = modelo.estado.value
            val periodoEditable = estadoActual.periodos.single()
            val filaEditable = periodoEditable.filas.single()
            val clave = filaEditable.clave

            modelo.cambiarNota(clave, "")

            val estadoActualizado = modelo.estado.value
            val periodoActualizado = estadoActualizado.periodos.single()
            val filaActualizada = periodoActualizado.filas.single()
            assertEquals(null, filaActualizada.aDominio().nota)
        }

    private fun tablaConNotaInvalida(): TablaDeTabulado = tabla(nota = 7.0)

    @Test
    fun `un texto que no es una nota se corrige antes de guardar`() =
        runTest {
            modelo.cargar(tablaValida())
            val estadoActual = modelo.estado.value
            val periodo = estadoActual.periodos.single()
            val clave = periodo.filas.single().clave
            modelo.cambiarNota(clave, "NaN")

            guardar()
            assertNull(repositorio.tabla)

            modelo.cambiarNota(clave, "4,5")
            guardar()
            assertTrue(modelo.estado.value.guardado)
        }

    private fun tablaValida(): TablaDeTabulado = tabla(nota = 4.5)

    private fun guardar() {
        modelo.guardar { tabla -> repositorio.importar(tabla, programa()) }
    }

    private fun tabla(nota: Double?): TablaDeTabulado =
        TablaDeTabulado(
            periodos =
                listOf(
                    TablaDePeriodo(
                        periodo = periodo(),
                        asignaturas =
                            listOf(
                                AsignaturaCursada(
                                    periodo = periodo(),
                                    codigo = "750001",
                                    grupo = "01",
                                    nombre = "PROGRAMACIÓN I",
                                    creditos = 4,
                                    nota = nota,
                                ),
                            ),
                        resumen = ResumenDePeriodo(creditosMatriculados = 4, promedioSemestral = 4.5),
                    ),
                ),
            promedioAcumulado = 4.5,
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

    private class RepositorioFalso : RepositorioAcademico {
        var tabla: TablaDeTabulado? = null
        var fallar: Boolean = false

        override suspend fun importar(
            tabla: TablaDeTabulado,
            programa: ProgramaAcademico,
        ): Resultado<ResultadoDeFusion> {
            this.tabla = tabla
            return if (fallar) {
                Resultado.Fallo(ErrorDeOperacion("importacion_fallida", "No se pudo guardar."))
            } else {
                Resultado.Exito(
                    ResultadoDeFusion(
                        asignaturas = tabla.periodos.flatMap { periodo -> periodo.asignaturas },
                        nuevas = tabla.totalAsignaturas,
                    ),
                )
            }
        }

        override suspend fun asignaturas(
            periodo: PeriodoAcademico,
            programaCodigo: String,
        ): List<AsignaturaCursada> = emptyList()

        override suspend fun guardarEdicion(
            asignatura: AsignaturaCursada,
            programaCodigo: String,
        ): Resultado<Unit> = Resultado.Exito(Unit)
    }
}
