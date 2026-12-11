package com.campusdigital.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Companero
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import com.campusdigital.core.model.tiempo.MomentoLocal
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de la asignatura dentro de Tareas (plan 6.10). */
@RunWith(AndroidJUnit4::class)
class PantallaAsignaturaTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun muestraInformacionHorarioYTareasAgrupadas() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(
                    bloques =
                        listOf(
                            bloque(
                                dia = DiaDeHorario.LUNES,
                                inicio = 7,
                                fin = 9,
                                edificio = "E23",
                                aula = "SALA 2",
                            ),
                        ),
                )
            }
        }

        regla.onNodeWithText("Materia de prueba").assertIsDisplayed()
        regla.onNodeWithText("401 · Grupo 01").assertIsDisplayed()
        regla.onNodeWithText("Información").assertIsDisplayed()
        regla.onNodeWithText("Créditos: 3").assertIsDisplayed()
        regla.onNodeWithText("Lunes · 07:00–09:00").assertIsDisplayed()
        regla.onNodeWithText("E23 · SALA 2").assertIsDisplayed()
        regla.onNodeWithText("Ir al edificio").assertIsDisplayed()
        regla.onNodeWithText("1 activa(s) · 1 entregada(s)").assertIsDisplayed()
        regla.onNodeWithText("Activas · 1").assertIsDisplayed()
        regla.onNodeWithText("Taller 1").assertIsDisplayed()
        regla.onNodeWithText("Con 1 compañero").assertIsDisplayed()
        regla.onNodeWithContentDescription("Con anexos").assertIsDisplayed()
        regla.onNodeWithText("Vencida").assertIsDisplayed()
        regla.onNodeWithText("Entregadas · 1").assertIsDisplayed()
        regla.onNodeWithText("Quiz 1").assertIsDisplayed()
        regla.onNodeWithText("Entregada: 9 oct · 18:00").assertIsDisplayed()
    }

    @Test
    fun unaAsignaturaSinHorarioLoExplica() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(bloques = emptyList())
            }
        }

        regla.onNodeWithText("La asignatura no aparece en el horario de este periodo.").assertIsDisplayed()
    }

    @Test
    fun unaPracticaDeDiaCompletoSeMuestraAparte() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(
                    bloques =
                        listOf(
                            bloque(
                                dia = DiaDeHorario.SABADO,
                                inicio = 6,
                                fin = 17,
                                tipo = TipoDeBloqueHorario.PRACTICA,
                            ),
                        ),
                )
            }
        }

        regla.onNodeWithText("Práctica de día completo").assertIsDisplayed()
        regla.onNodeWithText("Sin espacio (por asignar)").assertIsDisplayed()
    }

    @Composable
    private fun pantalla(bloques: List<BloqueHorario>) {
        PantallaAsignatura(
            matricula = matricula(),
            asignatura = asignatura(),
            cargarTareas = { _, _, _, _ -> Resultado.Exito(tareas()) },
            cargarHorario = { Resultado.Exito(bloques) },
            reloj = Reloj { AHORA },
            alIrAlEdificio = {},
            alCrearTarea = {},
            alAbrirTarea = {},
            alVolver = {},
        )
    }

    private fun matricula(): MatriculaSemestre =
        MatriculaSemestre(
            periodo = PERIODO,
            programa = ProgramaAcademico("1000", "Programa de prueba"),
            asignaturas = listOf(asignatura()),
        )

    private fun asignatura(): AsignaturaCursada =
        AsignaturaCursada(
            periodo = PERIODO,
            codigo = "401",
            grupo = "01",
            nombre = "Materia de prueba",
            creditos = 3,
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
                companeros = listOf(Companero("Ana")),
                anexos =
                    listOf(
                        Anexo(
                            tipo = TipoDeAnexo.PDF,
                            nombreArchivo = "guia.pdf",
                            tamanoBytes = 1024,
                        ),
                    ),
            ),
            Tarea(
                id = "tarea-2",
                periodo = PERIODO,
                codigo = "401",
                grupo = "01",
                titulo = "Quiz 1",
                fechaEntrega = "2026-10-10T10:00",
                fechaEntregaReal = "2026-10-09T18:00",
                estado = EstadoDeTarea.ENTREGADA,
            ),
        )

    private fun bloque(
        dia: DiaDeHorario,
        inicio: Int,
        fin: Int,
        edificio: String? = null,
        aula: String? = null,
        tipo: TipoDeBloqueHorario = TipoDeBloqueHorario.AULA,
    ): BloqueHorario =
        BloqueHorario(
            periodo = PERIODO,
            codigo = "401",
            grupo = "01",
            asignatura = "Materia de prueba",
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = edificio,
            aula = aula,
            tipo = tipo,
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
