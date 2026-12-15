package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.*
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetalleMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val evento = AcontecimientoMemoria(IdMemoria("prueba"), FechaHistorica("1990", FechaParcial(1990)), TerritorioMemoria.COLOMBIA, "Hito sintético", revision = ok)
    private val fuente = FuenteMemoria(IdMemoria("fuente"), "Fuente sintética", listOf("Autor"), TipoFuente.LIBRO, "Autor (1990). Fuente sintética.", notaAcceso = "Archivo", revision = ok)
    private val hecho = AfirmacionMemoria(IdMemoria("hecho"), evento.id, TipoAfirmacion.HECHO, "Afirmación sintética", ok)
    private val evidencia = EvidenciaMemoria(hecho.id, fuente.id, PapelEvidencia.RESPALDA, "p. 3", revision = ok)
    private val detalle = checkNotNull(CatalogoMemoria(acontecimientos = listOf(evento), fuentes = listOf(fuente), afirmaciones = listOf(hecho), evidencias = listOf(evidencia)).detalle(evento.id))
    @Test fun presenta_hecho_y_evidencia() {
        regla.setContent { TemaMemoria { ContenidoDetalleMemoria(detalle, {}, {}) } }
        regla.onNodeWithTag("memoria_detalle_lista").performScrollToNode(hasText("Afirmación sintética"))
        regla.onNodeWithText("Afirmación sintética").assertExists()
        regla.onNodeWithText("Respalda · p. 3").assertExists()
    }
    @Test fun marcador_es_explicito() {
        var marcado = false
        regla.setContent { TemaMemoria { ContenidoDetalleMemoria(detalle, {}, {}, habilitado = true, alMarcar = { marcado = true }) } }
        regla.onNodeWithTag("memoria_detalle_lista").performScrollToNode(hasTestTag("memoria_detalle_marcar"))
        regla.onNodeWithTag("memoria_detalle_marcar").performClick()
        regla.runOnIdle { assertTrue(marcado) }
    }
}
