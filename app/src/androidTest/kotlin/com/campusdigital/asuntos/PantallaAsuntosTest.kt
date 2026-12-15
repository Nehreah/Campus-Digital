package com.campusdigital.asuntos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.feature.asuntos.PantallaAsuntos
import com.campusdigital.feature.asuntos.SeccionAsuntos
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantallaAsuntosTest {
    @get:Rule
    val regla = createComposeRule()

    private fun iniciar() {
        regla.setContent {
            var seccion by remember { mutableStateOf(SeccionAsuntos.INICIO) }
            TemaCampusDigital { PantallaAsuntos(seccion, { seccion = it }) }
        }
    }

    @Test
    fun denunciasYConsejeriaNoPrometenServicios() {
        iniciar()
        regla.onNodeWithTag("asuntos_denuncias").performScrollTo().performClick()
        regla.onNodeWithText("En construcción").assertExists()
        regla.onNodeWithText("Por ahora no recibe", substring = true).assertExists()
        regla.onNodeWithTag("asuntos_volver").performClick()
        regla.onNodeWithTag("asuntos_consejeria").performScrollTo().performClick()
        regla.onNodeWithText("Por ahora no presta atención", substring = true).assertExists()
    }

    @Test
    fun asambleaPermiteLeerMociones() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_asamblea").performScrollTo().performClick()
        regla.onNodeWithTag("asamblea_ficha_enmienda").performScrollTo().performClick()
        regla.onNodeWithText("Propone modificar el texto de una propuesta pendiente.").assertExists()
    }

    @Test
    fun temporizadorPermitePerfilExtensionYCola() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_asamblea").performScrollTo().performClick()
        regla.onNodeWithTag("moderacion_perfil_2").performScrollTo().performClick()
        regla.onNodeWithText("02:00").assertExists()
        regla.onNodeWithTag("moderacion_extender").performScrollTo().performClick()
        regla.onNodeWithText("02:30").assertExists()
        regla.onNodeWithTag("moderacion_agregar").performScrollTo().performClick()
        regla.onNodeWithTag("moderacion_agregar").performClick()
        regla.onNodeWithTag("moderacion_quitar_2").performScrollTo().performClick()
        regla.onNodeWithTag("moderacion_siguiente").performScrollTo().performClick()
        regla.onNodeWithText("Turno 3").assertExists()
        regla.onNodeWithText("02:00").assertExists()
    }

    @Test
    fun relatoriaConservaDescargaYValidaFormulario() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_asamblea").performScrollTo().performClick()
        regla.onNodeWithTag("asamblea_descargar_plantilla").performScrollTo().assertExists()
        regla.onNodeWithTag("relatoria_abrir").performScrollTo().performClick()
        regla.onNodeWithTag("relatoria_agregar_agenda").performScrollTo().performClick()
        regla.onNodeWithTag("relatoria_agenda_0_AGENDA_TEMA").assertExists()
        regla.onNodeWithTag("relatoria_generar").performScrollTo().performClick()
        regla.onNodeWithText("Escribe el nombre de la asamblea.").performScrollTo().assertExists()
    }

    @Test
    fun representacionPermiteLeerYConsultarSeccionRelacionada() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_consejos").performScrollTo().performClick()
        regla.onNodeWithTag("representacion_ficha_ceu").performScrollTo().performClick()
        regla.onNodeWithText("Es distinto de los órganos", substring = true).assertExists()
        regla.onNodeWithTag("representacion_relacionada").performScrollTo().performClick()
        regla.onNodeWithTag("representacion_representantes").assertExists()
        regla.onNodeWithTag("asuntos_volver").performClick()
        regla.onNodeWithTag("asuntos_consejos").assertExists()
    }

    @Test
    fun organizacionesPermiteConsultarFichas() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_organizaciones").performScrollTo().performClick()
        regla.onNodeWithTag("representacion_ficha_grupos_trabajo").performScrollTo().performClick()
        regla.onNodeWithText("No equivalen a los órganos", substring = true).assertExists()
    }

    @Test
    fun autosuficienciaNavegaYRegresa() {
        iniciar()
        regla.onNodeWithTag("asuntos_autosuficiencia").performScrollTo().performClick()
        for (id in listOf("asamblea", "consejos", "representantes", "organizaciones")) {
            regla.onNodeWithTag("asuntos_$id").performScrollTo().performClick()
            if (id == "asamblea") {
                regla.onNodeWithTag("asamblea_contenido").assertExists()
            } else if (id in listOf("consejos", "representantes", "organizaciones")) {
                regla.onNodeWithTag("representacion_$id").assertExists()
            } else {
                regla.onNodeWithText("En construcción").assertExists()
            }
            regla.onNodeWithTag("asuntos_volver").performClick()
        }
        regla.onNodeWithTag("asuntos_volver").performClick()
        regla.onNodeWithText("Asuntos estudiantiles").assertExists()
    }
    @Test
    fun objetosSinConfiguracionNoPermiteEnviar() {
        iniciar()
        regla.onNodeWithTag("asuntos_objetos").performScrollTo().performClick()
        regla.onNodeWithText("Catálogo aún no configurado.").assertExists()
        regla.onNodeWithText("El buzón de recepción todavía no está configurado.").performScrollTo().assertExists()
        regla.onNodeWithTag("asuntos_volver").performScrollTo().performClick()
        regla.onNodeWithTag("asuntos_objetos").assertExists()
    }
}
