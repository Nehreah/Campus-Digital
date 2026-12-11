package com.campusdigital.feature.tasks

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import com.campusdigital.core.model.tiempo.MomentoLocal
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz del detalle y edición de tareas (plan 6.11). */
@RunWith(AndroidJUnit4::class)
class PantallaTareaTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun unaTareaNuevaUsaLaFechaDeHoyYLasOnceYMedia() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(tareaInicial = null)
            }
        }

        regla.onNodeWithText("Nueva tarea").assertIsDisplayed()
        regla.onNodeWithText("Materia de prueba").assertIsDisplayed()
        regla.onNodeWithText("2026-10-21").assertIsDisplayed()
        regla.onNodeWithText("23:59").assertIsDisplayed()
        regla.onNodeWithText("Crear tarea").assertIsDisplayed()
    }

    @Test
    fun alEditarSeCargaLaTareaExistente() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(tareaInicial = tarea)
            }
        }

        regla.onNodeWithText("Editar tarea").assertIsDisplayed()
        regla.onNodeWithText("Taller 5").assertIsDisplayed()
        regla.onNodeWithText("Guardar cambios").assertIsDisplayed()
        regla.onNodeWithText("Pendiente").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun marcarEntregadaHabilitaReabrir() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(tareaInicial = tarea)
            }
        }

        regla.onNodeWithText("Marcar entregada").performScrollTo().performClick()

        regla.onNodeWithText("Reabrir").assertIsDisplayed()
    }

    @Test
    fun losAnexosSeListanYElEnlaceMuestraSuDominioAntesDeAbrir() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(tareaInicial = tareaConAnexos)
            }
        }

        regla.onNodeWithText("Anexos").performScrollTo().assertIsDisplayed()
        regla.onNodeWithText("https://example.com/taller").performScrollTo().assertIsDisplayed()
        regla.onNodeWithText("guia.pdf").performScrollTo().assertIsDisplayed()
        regla.onAllNodesWithText("Abrir")[0].performScrollTo().performClick()

        regla.onNodeWithText("Vas a abrir example.com en el navegador.", substring = true).assertIsDisplayed()
        regla.onNodeWithText("Cancelar").assertIsDisplayed()
    }

    @Test
    fun quitarUnAnexoPideConfirmacion() {
        regla.setContent {
            TemaCampusDigital {
                pantalla(tareaInicial = tareaConAnexos)
            }
        }

        regla.onAllNodesWithText("Quitar")[0].performScrollTo().performClick()

        regla.onNodeWithText("Se quitará el enlace de la tarea.").assertIsDisplayed()
        regla.onNodeWithText("Cancelar").performClick()
        regla.onNodeWithText("https://example.com/taller").assertIsDisplayed()
    }

    @Composable
    private fun pantalla(tareaInicial: Tarea?) {
        PantallaTarea(
            matricula = matricula(),
            asignatura = asignatura(),
            tareaInicial = tareaInicial,
            ahora = AHORA,
            guardar = { Resultado.Exito(Unit) },
            archivos = ACCIONES,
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

    private val tarea: Tarea
        get() =
            Tarea(
                id = "tarea-1",
                periodo = PERIODO,
                codigo = "401",
                grupo = "01",
                titulo = "Taller 5",
                fechaEntrega = "2026-10-25T18:00",
                estado = EstadoDeTarea.PENDIENTE,
            )

    private val tareaConAnexos: Tarea
        get() =
            tarea.copy(
                anexos =
                    listOf(
                        Anexo(tipo = TipoDeAnexo.ENLACE, url = "https://example.com/taller"),
                        Anexo(
                            tipo = TipoDeAnexo.PDF,
                            nombreArchivo = "guia.pdf",
                            tamanoBytes = 2048,
                        ),
                    ),
            )

    private companion object {
        val ACCIONES =
            AccionesSobreArchivos(
                importar = {
                    _,
                    _,
                    _,
                    ->
                    Resultado.Fallo(ErrorDeOperacion("sin_archivos", "Sin archivos en la prueba."))
                },
                abrir = { Resultado.Fallo(ErrorDeOperacion("sin_visor", "Sin visor en la prueba.")) },
                borrar = { _, _ -> Resultado.Exito(Unit) },
            )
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
