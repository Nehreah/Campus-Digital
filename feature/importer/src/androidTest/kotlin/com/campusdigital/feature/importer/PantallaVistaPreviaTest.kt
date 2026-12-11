package com.campusdigital.feature.importer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de interfaz de la vista previa editable (plan 4.8).
 *
 * Se compilan con `./gradlew check`; para ejecutarlas hace falta un emulador o
 * un dispositivo. La aceptación de la fase es que una advertencia se vea sin
 * impedir el guardado.
 */
@RunWith(AndroidJUnit4::class)
class PantallaVistaPreviaTest {
    @get:Rule
    val regla = createComposeRule()

    private val periodo =
        PeriodoAcademico(
            anioInicio = 2025,
            mesInicio = MesAcademico.AGOSTO,
            anioFin = 2025,
            mesFin = MesAcademico.DICIEMBRE,
        )

    private val asignatura =
        AsignaturaCursada(
            periodo = periodo,
            codigo = "750001",
            grupo = "01",
            nombre = "PROGRAMACIÓN I",
            creditos = 4,
            nota = 4.5,
        )

    @Test
    fun unaAdvertenciaSeMuestraYPermiteGuardar() {
        var guardado = false
        regla.setContent {
            TemaCampusDigital {
                ContenidoVistaPrevia(
                    estado = estadoConAdvertencia(),
                    alCambiarNombre = { _, _ -> },
                    alCambiarCreditos = { _, _ -> },
                    alCambiarNota = { _, _ -> },
                    alGuardar = { guardado = true },
                )
            }
        }

        regla.onNodeWithText("Revisa estos avisos").assertIsDisplayed()
        regla.onNodeWithText("• Nota de ejemplo fuera de rango.").assertIsDisplayed()

        regla.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Guardar importación"))
        regla.onNodeWithText("Guardar importación").assertIsEnabled().performClick()

        assertTrue(guardado)
    }

    @Test
    fun editarElNombreAvisaConLaClaveDeLaFila() {
        var claveRecibida: String? = null
        var nombreRecibido: String? = null
        regla.setContent {
            TemaCampusDigital {
                ContenidoVistaPrevia(
                    estado = estadoConAdvertencia(),
                    alCambiarNombre = { clave, texto ->
                        claveRecibida = "${clave.periodo}-${clave.codigo}-${clave.grupo}"
                        nombreRecibido = texto
                    },
                    alCambiarCreditos = { _, _ -> },
                    alCambiarNota = { _, _ -> },
                    alGuardar = {},
                )
            }
        }

        val campo = hasSetTextAction() and hasText("PROGRAMACIÓN I")
        regla.onNode(hasScrollToIndexAction()).performScrollToNode(campo)
        regla.onNode(campo).performTextReplacement("PROGRAMACIÓN II")

        assertEquals("PROGRAMACIÓN II", nombreRecibido)
        assertEquals("${periodo.clave}-750001-01", claveRecibida)
    }

    private fun estadoConAdvertencia(): EstadoVistaPrevia =
        EstadoVistaPrevia(
            periodos =
                listOf(
                    PeriodoEditable(
                        periodo = periodo,
                        filas = listOf(FilaEditable(asignatura)),
                        resumen = ResumenDePeriodo(creditosMatriculados = 4),
                    ),
                ),
            advertencias =
                listOf(
                    AdvertenciaDeImportacion(
                        codigo = "nota_invalida",
                        mensaje = "Nota de ejemplo fuera de rango.",
                    ),
                ),
        )
}
