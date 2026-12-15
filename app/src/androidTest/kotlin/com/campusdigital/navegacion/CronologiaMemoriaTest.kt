package com.campusdigital.navegacion

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoCronologiaMemoria
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CronologiaMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val aprobado = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val eventos = (1..30).map { i ->
        val territorio = if (i % 2 == 0) TerritorioMemoria.COLOMBIA else TerritorioMemoria.CALI_UNIVALLE
        AcontecimientoMemoria(IdMemoria("prueba_$i"), FechaHistorica("${1980+i}", FechaParcial(1980+i)), territorio,
            "Acontecimiento sintético $i", revision = aprobado)
    }
    private val catalogo = CatalogoMemoria(acontecimientos = eventos)
    private fun desplazar(tag: String) {
        regla.onNodeWithTag("memoria_cronologia_lista").performScrollToNode(hasTestTag(tag))
    }
    @Test fun combina_territorio_y_decada_y_limpia() {
        regla.setContent { TemaMemoria { ContenidoCronologiaMemoria(catalogo, {}, {}) } }
        desplazar("memoria_cronologia_territorio")
        regla.onNodeWithTag("memoria_cronologia_territorio").performClick()
        regla.onNodeWithTag("memoria_cronologia_territorio_opcion_2").performClick()
        desplazar("memoria_cronologia_decada")
        regla.onNodeWithTag("memoria_cronologia_decada").performClick()
        regla.onNodeWithText("1990–1999", substring = false).performClick()
        desplazar("memoria_cronologia_total")
        regla.onNodeWithText("5 de 30 acontecimientos").assertIsDisplayed()
        desplazar("memoria_cronologia_limpiar")
        regla.onNodeWithTag("memoria_cronologia_limpiar").performClick()
        desplazar("memoria_cronologia_total")
        regla.onNodeWithText("30 de 30 acontecimientos").assertIsDisplayed()
    }
    @Test fun conserva_scroll_y_seleccion_y_emite_id() {
        var abierto: IdMemoria? = null
        val restauracion = StateRestorationTester(regla)
        restauracion.setContent { TemaMemoria { ContenidoCronologiaMemoria(catalogo, {}, { abierto = it }) } }
        val tag = "memoria_cronologia_evento_prueba_25"
        desplazar(tag)
        regla.onNodeWithTag(tag).performClick()
        regla.onNodeWithTag(tag).assertIsSelected()
        restauracion.emulateSavedInstanceStateRestore()
        regla.onNodeWithTag(tag).assertIsDisplayed().assertIsSelected()
        desplazar("memoria_cronologia_atlas")
        regla.onNodeWithTag("memoria_cronologia_atlas").performClick()
        regla.runOnIdle { assertEquals(IdMemoria("prueba_25"), abierto) }
    }
    @Test fun distingue_catalogo_vacio() {
        regla.setContent { TemaMemoria { ContenidoCronologiaMemoria(CatalogoMemoria(), {}, {}) } }
        desplazar("memoria_cronologia_total")
        regla.onNodeWithText("0 de 0 acontecimientos").assertIsDisplayed()
        regla.onNodeWithText("Todavía no hay contenido").assertExists()
    }
}
