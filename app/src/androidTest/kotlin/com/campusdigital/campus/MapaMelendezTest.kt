package com.campusdigital.campus

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.feature.campus.PantallaCampus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapaMelendezTest {
    @get:Rule val regla = createComposeRule()

    @Test
    fun abreSinCatalogoYSinPedirGps() {
        regla.setContent {
            TemaCampusDigital {
                PantallaCampus(
                    cargarCatalogo = { emptyList() },
                    iniciarEnMapa = true,
                    edificioSeleccionado = "E26-2003",
                )
            }
        }
        regla.waitUntil(10_000) {
            regla.onAllNodes(androidx.compose.ui.test.hasText("Cómo llegar")).fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("Cómo llegar").performScrollTo().performClick()
        regla.waitUntil(10_000) {
            regla.onAllNodes(androidx.compose.ui.test.hasText("Carrera 86")).fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("Calle 13 · norte").performScrollTo().performClick()
        regla.waitUntil(10_000) {
            regla.onAllNodes(androidx.compose.ui.test.hasText("Desde Calle 13 · norte · 1212 m", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("Menor distancia").performScrollTo().performClick()
        regla.onNodeWithText("Carrera 86").performScrollTo().performClick()
        regla.waitUntil(10_000) {
            regla.onAllNodes(androidx.compose.ui.test.hasText("Desde Carrera 86 · 603 m", substring = true)).fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("Detener").performScrollTo().performClick()
        regla.onNodeWithText("Cómo llegar").assertExists()
        regla.onNodeWithText("Listado").performClick()
        regla.onNodeWithText("Catálogo no disponible").assertExists()
    }
}
