package com.campusdigital.core.designsystem.memoria

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MemoriaVisualTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun temaOscuroAnidadoNoModificaElPadre() {
        var fondoPadre = Color.Unspecified
        var fondoMemoria = Color.Unspecified
        var fondoHermano = Color.Unspecified
        regla.setContent {
            TemaCampusDigital(modoOscuro = true) {
                val padre = MaterialTheme.colorScheme.background
                SideEffect { fondoPadre = padre }
                Column {
                    TemaMemoria {
                        val fondo = MaterialTheme.colorScheme.background
                        SideEffect { fondoMemoria = fondo }
                        EncabezadoMemoria("Memoria", "Historia")
                    }
                    val hermano = MaterialTheme.colorScheme.background
                    SideEffect { fondoHermano = hermano }
                }
            }
        }
        regla.runOnIdle {
            assertEquals(fondoPadre, fondoMemoria)
            assertEquals(fondoPadre, fondoHermano)
            assert(fondoMemoria != Color.Unspecified)
        }
    }

    @Test
    fun filtroConservaSemanticaDeSeleccion() {
        val seleccionado = mutableStateOf(false)
        regla.setContent {
            TemaMemoria(false) {
                FiltroMemoria("América Latina", seleccionado.value, { seleccionado.value = true })
            }
        }
        regla.onNodeWithText("América Latina").performClick().assertIsSelected()
    }

    @Test
    fun estadoOfflineTieneTextoYAccion() {
        var pulsaciones = 0
        regla.setContent {
            TemaMemoria(false) {
                AvisoMemoria(EstadoVisualMemoria.OFFLINE, "Archivo local disponible", textoAccion = "Reintentar", onAccion = { pulsaciones++ })
            }
        }
        regla.onNodeWithText("Sin conexión").assertIsDisplayed()
        regla.onNodeWithText("Archivo local disponible").assertIsDisplayed()
        regla.onNodeWithText("Reintentar").performClick()
        regla.runOnIdle { assertEquals(1, pulsaciones) }
    }
}
