package com.campusdigital.feature.perfil.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de interfaz del onboarding (plan 3.2).
 *
 * Se compilan con `./gradlew check`; para ejecutarlas hace falta un emulador o
 * un dispositivo.
 */
@RunWith(AndroidJUnit4::class)
class PantallaOnboardingTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun `recuerda que solo el nombre es obligatorio`() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoOnboarding(EstadoOnboarding(), alCambiarNombre = {}, alGuardar = {})
            }
        }

        regla.onNodeWithText("Solo el nombre es obligatorio.").assertIsDisplayed()
    }

    @Test
    fun `el boton esta deshabilitado sin nombre`() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoOnboarding(EstadoOnboarding(), alCambiarNombre = {}, alGuardar = {})
            }
        }

        regla.onNodeWithText("Guardar y continuar").assertIsNotEnabled()
    }

    @Test
    fun `el campo informa el error de nombre`() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoOnboarding(
                    estado =
                        EstadoOnboarding(
                            errorNombre =
                                ErrorDeOperacion(
                                    codigo = "nombre_obligatorio",
                                    mensaje = "El nombre es obligatorio.",
                                ),
                        ),
                    alCambiarNombre = {},
                    alGuardar = {},
                )
            }
        }

        regla.onNodeWithText("El nombre es obligatorio.").assertIsDisplayed()
    }

    @Test
    fun `escribir en el campo avisa del cambio`() {
        var escrito = ""
        regla.setContent {
            TemaCampusDigital {
                ContenidoOnboarding(
                    estado = EstadoOnboarding(),
                    alCambiarNombre = { escrito = it },
                    alGuardar = {},
                )
            }
        }

        regla.onNode(hasSetTextAction()).performTextInput("Ana")

        assertEquals("Ana", escrito)
    }
}
