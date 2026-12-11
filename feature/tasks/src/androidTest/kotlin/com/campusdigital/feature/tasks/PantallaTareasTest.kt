package com.campusdigital.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.tiempo.MomentoLocal
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de la pantalla de tareas (requieren dispositivo). */
@RunWith(AndroidJUnit4::class)
class PantallaTareasTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun muestraPeriodoIndicadoresYLasQuinceAsignaturas() {
        regla.setContent {
            TemaCampusDigital {
                pantalla()
            }
        }

        regla.onNodeWithText("II-2026 · AGOSTO/2026 - DICIEMBRE/2026").assertIsDisplayed()
        regla.onNodeWithText("Semestre 1 · Programa de prueba").assertIsDisplayed()
        regla.onNodeWithText("Materias matriculadas").assertIsDisplayed()
        regla.onNodeWithText("Tareas activas").assertIsDisplayed()
        regla.onNodeWithText("Materia 1").assertIsDisplayed()
        regla.onNodeWithText("07:00–09:00", substring = true).assertIsDisplayed()
        regla.onNodeWithText("Taller 1", substring = true).assertIsDisplayed()
        regla.onNodeWithText("Materia cancelada").assertDoesNotExist()

        regla.onNodeWithTag("lista-de-asignaturas").performScrollToNode(hasText("Materia 15"))
        regla.onNodeWithText("Materia 15").assertIsDisplayed()
    }

    @Test
    fun sinMatriculaMuestraElEstadoVacio() {
        regla.setContent {
            TemaCampusDigital {
                PantallaTareas(
                    cargarHistorial = { Resultado.Exito(emptyList()) },
                    cargarTareas = { _, _ -> Resultado.Exito(emptyList()) },
                    cargarHorario = { Resultado.Exito(emptyList()) },
                    reloj = Reloj { AHORA },
                    alAbrirAsignatura = { _, _ -> },
                    alVolver = {},
                )
            }
        }

        regla.onNodeWithText("Sin matrícula todavía").assertIsDisplayed()
        regla.onNodeWithText("Importa el tabulado del SIRA para consultar tus tareas.").assertIsDisplayed()
    }

    @Composable
    private fun pantalla() {
        PantallaTareas(
            cargarHistorial = { Resultado.Exito(listOf(matricula())) },
            cargarTareas = { _, _ -> Resultado.Exito(tareas()) },
            cargarHorario = { Resultado.Exito(bloques()) },
            reloj = Reloj { AHORA },
            alAbrirAsignatura = { _, _ -> },
            alVolver = {},
        )
    }

    private fun matricula(): MatriculaSemestre =
        MatriculaSemestre(
            periodo = PERIODO,
            programa = ProgramaAcademico("1000", "Programa de prueba"),
            asignaturas =
                (1..15).map { numero ->
                    asignatura("40$numero", "Materia $numero")
                } +
                    asignatura("4099", "Materia cancelada", estado = EstadoAsignatura.CANCELADA),
        )

    private fun tareas(): List<Tarea> =
        listOf(
            Tarea(
                id = "tarea-1",
                periodo = PERIODO,
                codigo = "401",
                grupo = "01",
                titulo = "Taller 1",
                fechaEntrega = "2026-10-20T23:59",
            ),
        )

    private fun bloques(): List<BloqueHorario> =
        listOf(
            BloqueHorario(
                periodo = PERIODO,
                codigo = "401",
                grupo = "01",
                asignatura = "Materia 1",
                dia = DiaDeHorario.LUNES,
                inicio = 7,
                fin = 9,
                edificio = "E23",
                aula = "SALA 2",
                tipo = TipoDeBloqueHorario.AULA,
            ),
        )

    private fun asignatura(
        codigo: String,
        nombre: String,
        estado: EstadoAsignatura = EstadoAsignatura.CURSADA,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = PERIODO,
            codigo = codigo,
            grupo = "01",
            nombre = nombre,
            creditos = 3,
            estado = estado,
        )

    private companion object {
        val PERIODO =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
        val AHORA =
            MomentoLocal(
                fechaHora = "2026-10-21T10:30",
                anio = 2026,
                mes = MesAcademico.OCTUBRE,
                indiceDia = 2,
                hora = 10,
                minuto = 30,
            )
    }
}
