package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.feature.historia.PantallaRetosMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Humo de los nueve accesos con el catálogo de distribución 17.32 vacío.
 * Ejecutar en instalación limpia y con conectividad desactivada por el operador.
 * Si se autoriza un catálogo posterior, sustituir este fixture de distribución por uno vacío.
 */
@RunWith(AndroidJUnit4::class)
class CierreMemoriaTest {
    @get:Rule val regla = createComposeRule()

    @Test fun nueve_retos_abren_y_regresan_sin_contenido_autorizado() {
        val titulos = listOf(
            "Huellas del tiempo", "Detective de archivo", "Conexiones vivas",
            "Fragmentos", "Adivina la época", "Historias paralelas",
            "Hecho o interpretación", "Rastreador de fuentes", "Anatomía del movimiento y del campus",
        )
        regla.setContent { PantallaRetosMemoria({}, { error("Un catálogo vacío no puede abrir un detalle") }) }
        for (titulo in titulos) {
            val boton = "Abrir $titulo"
            regla.onNodeWithTag("memoria_retos_menu").performScrollToNode(hasText(boton))
            regla.onNodeWithText(boton).performClick()
            regla.waitUntil(timeoutMillis = 10_000) {
                regla.onAllNodesWithText("Todavía no hay contenido").fetchSemanticsNodes().isNotEmpty()
            }
            regla.onNodeWithText(titulo).assertExists()
            regla.onNodeWithTag("memoria_volver").performClick()
            regla.onNodeWithTag("memoria_retos_menu").assertExists()
        }
    }
}
