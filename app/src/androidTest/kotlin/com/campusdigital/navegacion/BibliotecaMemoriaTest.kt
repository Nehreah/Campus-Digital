package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.*
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BibliotecaMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val evento = AcontecimientoMemoria(IdMemoria("hito"), FechaHistorica("1990", FechaParcial(1990)), TerritorioMemoria.COLOMBIA,"Hito sintético",revision=ok)
    private val fuente = FuenteMemoria(IdMemoria("fuente"),"Educación sintética",listOf("García"),TipoFuente.LIBRO,"García (1990). Educación sintética.",1990,urlOriginal="https://example.org/prueba",revision=ok)
    private val hecho = AfirmacionMemoria(IdMemoria("hecho"),evento.id,TipoAfirmacion.HECHO,"Afirmación sintética",ok)
    private val cat = CatalogoMemoria(acontecimientos=listOf(evento),fuentes=listOf(fuente),afirmaciones=listOf(hecho),evidencias=listOf(EvidenciaMemoria(hecho.id,fuente.id,PapelEvidencia.RESPALDA,"p. 3",revision=ok)))
    @Test fun busca_sin_tildes_y_abre_detalle() {
        var destino: IdMemoria? = null
        regla.setContent { TemaMemoria { ContenidoBibliotecaMemoria(cat,{}, { destino = it }) } }
        val lista = regla.onNodeWithTag("memoria_biblioteca_lista")
        lista.performScrollToNode(hasTestTag("memoria_biblioteca_autor"))
        regla.onNodeWithTag("memoria_biblioteca_autor").performTextInput("garcia")
        lista.performScrollToNode(hasTestTag("memoria_biblioteca_expandir_fuente"))
        regla.onNodeWithTag("memoria_biblioteca_expandir_fuente").performClick()
        lista.performScrollToNode(hasTestTag("memoria_biblioteca_evento_fuente_hito"))
        regla.onNodeWithTag("memoria_biblioteca_evento_fuente_hito").performClick()
        regla.runOnIdle { assertEquals(evento.id,destino) }
    }
    @Test fun enlace_requiere_confirmacion() {
        regla.setContent { TemaMemoria { ContenidoBibliotecaMemoria(cat,{}, {},fuente.id) } }
        regla.onNodeWithTag("memoria_biblioteca_lista").performScrollToNode(hasTestTag("memoria_biblioteca_enlace_fuente"))
        regla.onNodeWithTag("memoria_biblioteca_enlace_fuente").performClick()
        regla.onNodeWithText("Abrir fuente externa").assertExists()
        regla.onNodeWithText("Cancelar").performClick()
        regla.onNodeWithText("Abrir fuente externa").assertDoesNotExist()
    }
}
