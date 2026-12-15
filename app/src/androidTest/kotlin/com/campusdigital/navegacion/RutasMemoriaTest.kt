package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.CatalogoMemoria
import com.campusdigital.feature.historia.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RutasMemoriaTest {
    @get:Rule val regla = createComposeRule()
    @Test fun capitulos_libres_y_nota_temporal() {
        regla.setContent { TemaMemoria { ContenidoLecturasMemoria({}) } }
        val lista = regla.onNodeWithTag("memoria_lecturas_lista")
        val cap = "memoria_lectura_lectura_critica_convivencia"
        lista.performScrollToNode(hasTestTag(cap))
        regla.onNodeWithTag(cap).performClick()
        lista.performScrollToNode(hasTestTag("memoria_reflexion"))
        regla.onNodeWithTag("memoria_reflexion").performTextInput("Texto sintético")
        lista.performScrollToNode(hasTestTag(cap))
        regla.onNodeWithTag(cap).performClick()
        regla.onNodeWithTag(cap).performClick()
        lista.performScrollToNode(hasTestTag("memoria_reflexion"))
        regla.onNodeWithTag("memoria_reflexion").assertTextContains("Nota temporal")
        regla.onNodeWithText("Texto sintético").assertDoesNotExist()
        regla.onNodeWithTag("memoria_lectura_marcar_lectura_critica_convivencia").assertDoesNotExist()
    }
    @Test fun catalogo_vacio_no_muestra_rutas_retenidas() {
        regla.setContent { TemaMemoria { ContenidoRutasMemoria(CatalogoMemoria(), {}, {}) } }
        regla.onNodeWithText("No hay rutas históricas con contenido autorizado", substring = true).assertExists()
        regla.onNodeWithText("Abrir recorrido").assertDoesNotExist()
    }
}
