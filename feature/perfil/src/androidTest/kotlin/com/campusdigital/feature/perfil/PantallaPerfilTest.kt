package com.campusdigital.feature.perfil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.perfil.CampoDePerfil
import com.campusdigital.core.model.Perfil
import com.campusdigital.feature.perfil.edicion.AccionesPerfil
import com.campusdigital.feature.perfil.edicion.EstadoPerfil
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de interfaz del perfil editable (plan 3.3).
 *
 * Se compilan con `./gradlew check`; para ejecutarlas hace falta un emulador o
 * un dispositivo.
 */
@RunWith(AndroidJUnit4::class)
class PantallaPerfilTest {
    @get:Rule
    val regla = createComposeRule()

    private val perfil =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            telefono = "+57 300 123 4567",
            semestre = 4,
        )

    @Test
    fun `la tarjeta oculta correo y telefono por defecto`() {
        val estado = EstadoPerfil(perfil = perfil, original = perfil)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(estado = estado, acciones = AccionesPerfil())
            }
        }

        regla.onNodeWithText("ana@correo.com").assertDoesNotExist()
        regla.onNodeWithText("+57 300 123 4567").assertDoesNotExist()
    }

    @Test
    fun `al activar los interruptores aparecen en la tarjeta`() {
        val visible =
            perfil.copy(
                tarjeta = perfil.tarjeta.copy(mostrarCorreo = true, mostrarTelefono = true),
            )
        val estado = EstadoPerfil(perfil = visible, original = perfil)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(estado = estado, acciones = AccionesPerfil())
            }
        }

        regla.onNodeWithText("ana@correo.com").assertIsDisplayed()
        regla.onNodeWithText("+57 300 123 4567").assertIsDisplayed()
    }

    @Test
    fun `el boton editar abre el formulario`() {
        var estado by mutableStateOf(EstadoPerfil(perfil = perfil, original = perfil))
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(
                    estado = estado,
                    acciones =
                        AccionesPerfil(
                            editar = { estado = estado.copy(editando = true) },
                        ),
                )
            }
        }

        regla.onNodeWithText("Editar").performClick()

        regla.onNodeWithText("Datos").assertIsDisplayed()
        regla.onNodeWithText("Guardar").assertIsDisplayed()
    }

    @Test
    fun `correo y telefono parten ocultos en los interruptores`() {
        val estado = EstadoPerfil(perfil = perfil, original = perfil, editando = true)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(estado = estado, acciones = AccionesPerfil())
            }
        }

        regla.onNode(hasText("Mostrar correo") and isToggleable()).assertIsOff()
        regla.onNode(hasText("Mostrar teléfono") and isToggleable()).assertIsOff()
    }

    @Test
    fun `el error del nombre se muestra junto al campo`() {
        val estado =
            EstadoPerfil(
                perfil = perfil.copy(nombre = ""),
                original = perfil,
                editando = true,
                errores =
                    mapOf(
                        CampoDePerfil.NOMBRE to
                            ErrorDeOperacion(
                                codigo = "nombre_obligatorio",
                                mensaje = "El nombre es obligatorio.",
                            ),
                    ),
            )
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(estado = estado, acciones = AccionesPerfil())
            }
        }

        regla.onNodeWithText("El nombre es obligatorio.").assertIsDisplayed()
    }

    @Test
    fun `el boton guardar avisa al ViewModel`() {
        var guardados = 0
        val estado = EstadoPerfil(perfil = perfil, original = perfil, editando = true)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(
                    estado = estado,
                    acciones = AccionesPerfil(guardar = { guardados++ }),
                )
            }
        }

        regla.onNodeWithText("Guardar").performClick()

        assertEquals(1, guardados)
    }

    @Test
    fun `el enlace de privacidad avisa a la navegacion`() {
        var abierto = 0
        val estado = EstadoPerfil(perfil = perfil, original = perfil)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(
                    estado = estado,
                    acciones = AccionesPerfil(),
                    alAbrirPrivacidad = { abierto++ },
                )
            }
        }

        regla.onNodeWithText("Política de privacidad").performClick()

        assertEquals(1, abierto)
    }

    @Test
    fun `los botones de compartir avisan a la pantalla`() {
        var imagenes = 0
        var textos = 0
        var contactos = 0
        var codigos = 0
        val estado = EstadoPerfil(perfil = perfil, original = perfil)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(
                    estado = estado,
                    acciones = AccionesPerfil(),
                    compartir =
                        EstadoDeCompartir(
                            alCompartirImagen = { imagenes++ },
                            alCompartirTexto = { textos++ },
                            alCompartirContacto = { contactos++ },
                            alMostrarQr = { codigos++ },
                        ),
                )
            }
        }

        regla.onNodeWithText("Compartir imagen").assertDoesNotExist()
        regla.onNodeWithText("Compartir tarjeta").performClick()
        regla.onNodeWithText("Compartir imagen").performClick()
        regla.onNodeWithText("Compartir texto").performClick()
        regla.onNodeWithText("Contacto (.vcf)").performClick()
        regla.onNodeWithText("Código QR").performClick()

        assertEquals(1, imagenes)
        assertEquals(1, textos)
        assertEquals(1, contactos)
        assertEquals(1, codigos)
    }

    @Test
    fun `compartir no aparece mientras se edita`() {
        val estado = EstadoPerfil(perfil = perfil, original = perfil, editando = true)
        regla.setContent {
            TemaCampusDigital {
                ContenidoPerfil(
                    estado = estado,
                    acciones = AccionesPerfil(),
                    compartir =
                        EstadoDeCompartir(
                            alCompartirImagen = {},
                            alCompartirTexto = {},
                            alCompartirContacto = {},
                            alMostrarQr = {},
                        ),
                )
            }
        }

        regla.onNodeWithText("Compartir tarjeta").assertDoesNotExist()
        regla.onNodeWithText("Compartir imagen").assertDoesNotExist()
        regla.onNodeWithText("Compartir texto").assertDoesNotExist()
        regla.onNodeWithText("Contacto (.vcf)").assertDoesNotExist()
        regla.onNodeWithText("Código QR").assertDoesNotExist()
    }
}
