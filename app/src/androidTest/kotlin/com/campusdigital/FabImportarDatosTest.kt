package com.campusdigital

import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.componentes.ETIQUETA_FAB_IMPORTAR
import com.campusdigital.core.designsystem.componentes.FabImportarDatos
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de interfaz del botón flotante (fase 1.4).
 *
 * Criterio de aceptación del plan: «FAB visible solo sin importación».
 * Se consulta por descripción accesible porque Material 3 limpia la semántica
 * del texto visible del FAB extendido; el texto se comprueba aparte.
 */
@RunWith(AndroidJUnit4::class)
class FabImportarDatosTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun seMuestraCuandoTodaviaNoHayImportacion() {
        regla.setContent {
            TemaCampusDigital {
                FabImportarDatos(visible = true, onClick = {})
            }
        }

        regla.onNodeWithContentDescription(ETIQUETA_FAB_IMPORTAR).assertIsDisplayed()
    }

    @Test
    fun seOcultaCuandoYaHayUnaImportacion() {
        regla.setContent {
            TemaCampusDigital {
                FabImportarDatos(visible = false, onClick = {})
            }
        }

        regla.onNodeWithContentDescription(ETIQUETA_FAB_IMPORTAR).assertDoesNotExist()
    }

    @Test
    fun laVarianteCompactaConsDescripcionAccesible() {
        regla.setContent {
            TemaCampusDigital {
                FabImportarDatos(visible = true, onClick = {}, contraido = true)
            }
        }

        regla.onNodeWithContentDescription(ETIQUETA_FAB_IMPORTAR).assertIsDisplayed()
    }

    @Test
    fun elTextoVisibleCoincideConLaDescripcionAccesible() {
        regla.setContent {
            TemaCampusDigital {
                FabImportarDatos(visible = true, onClick = {})
            }
        }

        regla
            .onNodeWithText(ETIQUETA_FAB_IMPORTAR, useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun elAreaDeToqueCumpleElMinimoDeAccesibilidad() {
        regla.setContent {
            TemaCampusDigital {
                FabImportarDatos(visible = true, onClick = {})
            }
        }

        // 48 dp es el mínimo de zona táctil de las guías de accesibilidad.
        regla
            .onNodeWithContentDescription(ETIQUETA_FAB_IMPORTAR)
            .assertHeightIsAtLeast(48.dp)
    }
}
