package com.campusdigital.core.designsystem.componentes

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de interfaz de los componentes base (requieren dispositivo/emulador). */
@RunWith(AndroidJUnit4::class)
class ComponentesTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun elBotonMuestraSuTexto() {
        regla.setContent {
            TemaCampusDigital {
                BotonCampus(texto = "Importar datos", onClick = {})
            }
        }
        regla.onNodeWithText("Importar datos").assertIsDisplayed()
    }

    @Test
    fun laTarjetaMuestraTituloYDetalle() {
        regla.setContent {
            TemaCampusDigital {
                TarjetaCampus {
                    TextoTarjeta(titulo = "Edificio E23", detalle = "Núcleo académico")
                }
            }
        }
        regla.onNodeWithText("Edificio E23").assertIsDisplayed()
        regla.onNodeWithText("Núcleo académico").assertIsDisplayed()
    }

    @Test
    fun laCapsulaMuestraHoraYEspacio() {
        regla.setContent {
            TemaCampusDigital {
                CapsulaHorario(titulo = "Cálculo I", hora = "07:00–09:00", espacio = "E23-SALA 2")
            }
        }
        regla.onNodeWithText("07:00–09:00").assertIsDisplayed()
        regla.onNodeWithText("E23-SALA 2").assertIsDisplayed()
    }

    @Test
    fun elEncabezadoMuestraSubtitulo() {
        regla.setContent {
            TemaCampusDigital {
                EncabezadoSeccion(titulo = "Campus", subtitulo = "Meléndez")
            }
        }
        regla.onNodeWithText("Campus").assertIsDisplayed()
        regla.onNodeWithText("Meléndez").assertIsDisplayed()
    }

    @Test
    fun elEstadoVacioOfreceUnaAccion() {
        regla.setContent {
            TemaCampusDigital {
                EstadoVacio(
                    titulo = "Sin horario",
                    mensaje = "Importa el tabulado del SIRA.",
                    textoAccion = "Importar",
                    onAccion = {},
                )
            }
        }
        regla.onNodeWithText("Sin horario").assertIsDisplayed()
        regla.onNodeWithText("Importar").assertIsDisplayed()
    }
}
