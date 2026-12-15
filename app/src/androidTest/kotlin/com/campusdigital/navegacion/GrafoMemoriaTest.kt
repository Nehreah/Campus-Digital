package com.campusdigital.navegacion

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.memoria.ClaveContenidoMemoria
import com.campusdigital.core.domain.memoria.IntentoMemoria
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.domain.memoria.SelloMemoria
import com.campusdigital.feature.historia.SeccionMemoria
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GrafoMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private lateinit var controlador: NavHostController
    private val progreso = object : RepositorioProgresoMemoria {
        override suspend fun obtener() = ProgresoMemoria()
        override suspend fun explorar(contenido: ClaveContenidoMemoria, instante: Long) = Unit
        override suspend fun marcar(contenido: ClaveContenidoMemoria, activo: Boolean, instante: Long) = Unit
        override suspend fun registrar(intento: IntentoMemoria) = Unit
        override suspend fun otorgar(sello: SelloMemoria) = Unit
        override suspend fun borrar() = Unit
    }

    private fun iniciar(restauracion: StateRestorationTester = StateRestorationTester(regla)) {
        restauracion.setContent {
            TemaCampusDigital {
                val nav = rememberNavController()
                controlador = nav
                val entrada by nav.currentBackStackEntryAsState()
                Column {
                    NavHost(navController = nav, startDestination = Destino.PERFIL.ruta, modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Destino.entries.filter { it != Destino.HISTORIA }.forEach { destino ->
                            composable(destino.ruta) { Text("Destino ${destino.etiqueta}") }
                        }
                        grafoMemoria(nav, progreso)
                    }
                    BarraInferior(nav, entrada?.destination?.hierarchy?.mapNotNull { it.route }?.toSet().orEmpty())
                }
            }
        }
    }

    private fun abrir(seccion: SeccionMemoria) {
        val tag = "memoria_abrir_${seccion.name.lowercase()}"
        regla.onNodeWithTag("memoria_indice").performScrollToNode(hasTestTag(tag))
        regla.onNodeWithTag(tag).performClick()
    }

    private fun ruta(esperada: SeccionMemoria) {
        regla.runOnIdle { assertEquals(esperada.ruta, controlador.currentDestination?.route) }
    }

    @Test fun territorio_se_transfiere_y_se_puede_limpiar() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        val tag = "memoria_territorio_colombia"
        regla.onNodeWithTag("memoria_indice").performScrollToNode(hasTestTag(tag))
        regla.onNodeWithTag(tag).performClick()
        ruta(SeccionMemoria.ATLAS)
        regla.waitUntil(10_000) { regla.onAllNodes(androidx.compose.ui.test.hasText("Territorio: Colombia")).fetchSemanticsNodes().isNotEmpty() }
        regla.onNodeWithText("Ver todos los acontecimientos").performClick()
        regla.onNodeWithText("Territorio: Colombia").assertDoesNotExist()
    }

    @Test fun busqueda_se_transfiere_al_atlas() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        regla.onNodeWithTag("memoria_indice").performScrollToNode(hasTestTag("memoria_busqueda_inicio"))
        regla.onNodeWithTag("memoria_busqueda_inicio").performTextInput("Córdoba")
        regla.onNodeWithTag("memoria_indice").performScrollToNode(hasTestTag("memoria_buscar"))
        regla.onNodeWithTag("memoria_buscar").performClick()
        ruta(SeccionMemoria.ATLAS)
        regla.waitUntil(10_000) { regla.onAllNodes(hasTestTag("memoria_consulta_atlas")).fetchSemanticsNodes().isNotEmpty() }
        regla.onNodeWithTag("memoria_consulta_atlas").assertTextContains("Córdoba")
    }

    @Test fun jerarquia_y_regreso() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        abrir(SeccionMemoria.CRONOLOGIAS)
        ruta(SeccionMemoria.CRONOLOGIAS)
        regla.onNodeWithText("Memoria").assertIsSelected()
        regla.onNodeWithText("Memoria").performClick() // no reinicia la pantalla
        ruta(SeccionMemoria.CRONOLOGIAS)
        regla.onNodeWithTag("memoria_volver").performClick()
        ruta(SeccionMemoria.INICIO)
        abrir(SeccionMemoria.BIBLIOTECA)
        pressBack()
        ruta(SeccionMemoria.INICIO)
    }

    @Test fun cambio_de_pestana_restaura_hijo() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        abrir(SeccionMemoria.LECTURAS)
        regla.onNodeWithText("Carrera").performClick()
        regla.onNodeWithText("Destino Carrera").assertExists()
        regla.onNodeWithText("Memoria").performClick()
        ruta(SeccionMemoria.LECTURAS)
    }

    @Test fun restauracion_de_estado_guardado() {
        val restauracion = StateRestorationTester(regla)
        iniciar(restauracion)
        regla.onNodeWithText("Memoria").performClick()
        abrir(SeccionMemoria.PASAPORTE)
        ruta(SeccionMemoria.PASAPORTE)
        restauracion.emulateSavedInstanceStateRestore()
        ruta(SeccionMemoria.PASAPORTE)
        regla.onNodeWithTag("memoria_volver").performClick()
        ruta(SeccionMemoria.INICIO)
    }
    @Test fun pasaporte_lecturas_regresa_al_pasaporte() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        abrir(SeccionMemoria.PASAPORTE)
        regla.onNodeWithText("Ir a Lecturas").performClick()
        ruta(SeccionMemoria.LECTURAS)
        regla.onNodeWithTag("memoria_volver").performClick()
        ruta(SeccionMemoria.PASAPORTE)
    }

    @Test fun pasaporte_borrado_puede_cancelarse() {
        iniciar()
        regla.onNodeWithText("Memoria").performClick()
        abrir(SeccionMemoria.PASAPORTE)
        regla.onNodeWithTag("memoria_pasaporte_lista").performScrollToNode(hasTestTag("memoria_pasaporte_borrar"))
        regla.onNodeWithTag("memoria_pasaporte_borrar").performClick()
        regla.onNodeWithText("Borrar progreso local").assertExists()
        regla.onNodeWithText("Cancelar").performClick()
        regla.onNodeWithText("Borrar progreso local").assertDoesNotExist()
        ruta(SeccionMemoria.PASAPORTE)
    }
}
