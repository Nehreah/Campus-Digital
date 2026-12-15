package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoCronologiaMemoria
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComparadaMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val a = AcontecimientoMemoria(IdMemoria("a"), FechaHistorica("1990", FechaParcial(1990)), TerritorioMemoria.AMERICA_LATINA, "Evento A", revision = ok)
    private val b = AcontecimientoMemoria(IdMemoria("b"), FechaHistorica("2000", FechaParcial(2000)), TerritorioMemoria.COLOMBIA, "Evento B", revision = ok)
    private val fuente = FuenteMemoria(IdMemoria("f"), "Fixture", listOf("Autor"), TipoFuente.ARCHIVO, "APA sintética", revision = ok)
    private val hechos = listOf(a,b).map { AfirmacionMemoria(IdMemoria("hecho_${it.id.valor}"), it.id, TipoAfirmacion.HECHO, "Hecho sintético", ok) }
    private val cat = CatalogoMemoria(acontecimientos = listOf(a,b), fuentes = listOf(fuente), afirmaciones = hechos,
        evidencias = hechos.map { EvidenciaMemoria(it.id, fuente.id, PapelEvidencia.RESPALDA, "p. 1", revision = ok) },
        relaciones = listOf(RelacionMemoria(a.id,b.id,TipoRelacion.TEMPORAL,"Fundamento sintético",listOf(fuente.id),ok)))
    @Test fun compara_y_abre_atlas() {
        var seleccionado: IdMemoria? = null
        regla.setContent { TemaMemoria { ContenidoCronologiaMemoria(cat, {}, { seleccionado = it }) } }
        regla.onNodeWithTag("memoria_cronologia_modo_1").performClick()
        val lista = regla.onNodeWithTag("memoria_comparada_lista")
        lista.performScrollToNode(hasTestTag("memoria_comparada_a"))
        regla.onNodeWithTag("memoria_comparada_a").performClick()
        regla.runOnIdle { assertEquals(a.id, seleccionado) }
        regla.onNodeWithTag("memoria_cronologia_modo_0").performClick()
        regla.onNodeWithTag("memoria_cronologia_lista").assertExists()
    }
    @Test fun explora_constelacion_sin_grafico() {
        regla.setContent { TemaMemoria { ContenidoCronologiaMemoria(cat, {}, {}) } }
        regla.onNodeWithTag("memoria_cronologia_modo_2").performClick()
        val lista = regla.onNodeWithTag("memoria_constelacion_lista")
        lista.performScrollToNode(hasTestTag("memoria_constelacion_ACONTECIMIENTO_b"))
        regla.onNodeWithText("APA sintética").assertExists()
        regla.onNodeWithTag("memoria_constelacion_ACONTECIMIENTO_b").performClick()
        lista.performScrollToNode(hasText("Nodo central: Evento B"))
        regla.onNodeWithText("Nodo central: Evento B").assertExists()
    }
}
