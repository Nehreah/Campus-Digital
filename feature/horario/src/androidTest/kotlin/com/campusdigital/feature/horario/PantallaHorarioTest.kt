package com.campusdigital.feature.horario

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.academico.horario.AsignaturaEnHorario
import com.campusdigital.core.domain.academico.horario.ChoqueHorario
import com.campusdigital.core.domain.academico.horario.HorarioEmparejado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz del horario (requieren dispositivo/emulador). */
@RunWith(AndroidJUnit4::class)
class PantallaHorarioTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun muestraLasColumnasDeLosDiasYLasCapsulas() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoDelHorario(horario())
            }
        }

        regla.onNodeWithText("LUN").assertIsDisplayed()
        regla.onNodeWithText("MAR").assertIsDisplayed()
        regla.onNodeWithText("Cálculo I").assertIsDisplayed()
        regla.onNodeWithText("7–9").assertIsDisplayed()
    }

    @Test
    fun avisaDelChoqueYDeLasAsignaturasSinHorario() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoDelHorario(horario())
            }
        }

        regla.onNodeWithText("1 choque(s) de horario").assertIsDisplayed()
        regla.onNodeWithText("Sin horario fijo").assertIsDisplayed()
        regla.onNodeWithText("Sin horario en la fuente").assertIsDisplayed()
    }

    @Test
    fun muestraLaPracticaDeDiaCompletoYElBloqueSinEspacio() {
        val practica = asignatura("402224M", "Práctica I")
        val sinEspacio = asignatura("402181M", "Cálculo I")
        val conEspacio = asignatura("402182M", "Física I")
        val bloquePractica =
            BloqueHorario(
                periodo,
                practica.codigo,
                practica.grupo,
                practica.nombre,
                DiaDeHorario.MARTES,
                8,
                17,
                null,
                null,
                TipoDeBloqueHorario.PRACTICA,
            )
        val bloqueSinEspacio =
            BloqueHorario(
                periodo,
                sinEspacio.codigo,
                sinEspacio.grupo,
                sinEspacio.nombre,
                DiaDeHorario.LUNES,
                7,
                9,
                null,
                null,
                TipoDeBloqueHorario.AULA,
            )
        val bloqueConEspacio = bloque(conEspacio, DiaDeHorario.MIERCOLES, 7, 9)

        regla.setContent {
            TemaCampusDigital {
                ContenidoDelHorario(
                    horario =
                        HorarioEmparejado(
                            periodo = periodo,
                            asignaturas =
                                listOf(
                                    AsignaturaEnHorario(practica, listOf(bloquePractica)),
                                    AsignaturaEnHorario(sinEspacio, listOf(bloqueSinEspacio)),
                                    AsignaturaEnHorario(conEspacio, listOf(bloqueConEspacio)),
                                ),
                            choques = emptyList(),
                        ),
                )
            }
        }

        regla.onNodeWithText("Práctica de día completo · Práctica I").assertIsDisplayed()
        regla.onAllNodesWithText("Sin espacio (por asignar)").assertCountEquals(2)
        regla.onNodeWithText("E23-SALA 2").assertIsDisplayed()
        regla.onAllNodesWithText("Ir al edificio").assertCountEquals(1)
    }

    @Test
    fun listaElHorarioManualDeRespaldo() {
        val manual = bloque(asignatura("402181M", "Cálculo I"), DiaDeHorario.JUEVES, 14, 16)

        regla.setContent {
            TemaCampusDigital {
                ContenidoDelHorario(
                    horario = horario(),
                    manuales = listOf(manual),
                )
            }
        }

        regla.onNodeWithText("Horario manual de respaldo").assertIsDisplayed()
        regla.onNodeWithText("Bloque manual").assertIsDisplayed()
    }

    private fun horario(): HorarioEmparejado {
        val calculo = asignatura("402181M", "Cálculo I")
        val fisica = asignatura("402182M", "Física I")
        val sinFijo = asignatura("990001C", "Trabajo de grado")
        val ausente = asignatura("402183M", "Estadística")
        val primero = bloque(calculo, DiaDeHorario.LUNES, 7, 9)
        val segundo = bloque(fisica, DiaDeHorario.LUNES, 8, 10)
        val tercero = bloque(fisica, DiaDeHorario.MARTES, 7, 9)
        return HorarioEmparejado(
            periodo = periodo,
            asignaturas =
                listOf(
                    AsignaturaEnHorario(calculo, listOf(primero)),
                    AsignaturaEnHorario(fisica, listOf(segundo, tercero)),
                    AsignaturaEnHorario(
                        sinFijo,
                        listOf(
                            BloqueHorario(
                                periodo,
                                "990001C",
                                "01",
                                "Trabajo de grado",
                                null,
                                null,
                                null,
                                null,
                                null,
                                TipoDeBloqueHorario.SIN_HORARIO,
                            ),
                        ),
                    ),
                    AsignaturaEnHorario(ausente, emptyList()),
                ),
            choques = listOf(ChoqueHorario(DiaDeHorario.LUNES, primero, segundo)),
        )
    }

    private fun asignatura(
        codigo: String,
        nombre: String,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodo,
            codigo = codigo,
            grupo = "01",
            nombre = nombre,
            creditos = 3,
        )

    private fun bloque(
        asignatura: AsignaturaCursada,
        dia: DiaDeHorario,
        inicio: Int,
        fin: Int,
    ): BloqueHorario =
        BloqueHorario(
            periodo = periodo,
            codigo = asignatura.codigo,
            grupo = asignatura.grupo,
            asignatura = asignatura.nombre,
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = "E23",
            aula = "SALA 2",
            tipo = TipoDeBloqueHorario.AULA,
        )

    private companion object {
        val periodo =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
    }
}
