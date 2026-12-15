package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoArchivoVisual
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArchivoVisualMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val f = FuenteMemoria(IdMemoria("f"), "Fuente sintética", listOf("Autor"), TipoFuente.ARCHIVO, "Referencia sintética", revision = ok)
    private val a = AcontecimientoMemoria(IdMemoria("a"), FechaHistorica("2000", FechaParcial(2000)), TerritorioMemoria.CALI_UNIVALLE, "Evento sintético", revision = ok)
    private val h = AfirmacionMemoria(IdMemoria("h"), a.id, TipoAfirmacion.HECHO, "Hecho sintético", ok)
    private val l = LugarMemoria(IdMemoria("l"), a.territorio, "Lugar sintético", "Descripción sintética", f.id, ubicacionPublicaConfirmada = true, revision = ok)
    private val cat = CatalogoMemoria(acontecimientos = listOf(a), fuentes = listOf(f), afirmaciones = listOf(h),
        evidencias = listOf(EvidenciaMemoria(h.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)), lugares=listOf(l), vinculosLugares=listOf(VinculoLugarMemoria(a.id,l.id)))
    @Test fun indice_sin_coordenadas_y_navegacion() {
        var seleccionado: IdMemoria? = null
        regla.setContent { TemaMemoria { ContenidoArchivoVisual(cat, {}, { seleccionado = it }) } }
        val lista = regla.onNodeWithTag("memoria_archivo_lista")
        lista.performScrollToNode(hasTestTag("memoria_lugar_l"))
        regla.onNodeWithTag("memoria_lugar_l").performClick()
        lista.performScrollToNode(hasText("2000 · Evento sintético"))
        regla.onNodeWithText("2000 · Evento sintético").performClick()
        regla.runOnIdle { assertEquals(a.id,seleccionado) }
    }
    @Test fun vacio_sin_mapa_ni_fotos() {
        regla.setContent { TemaMemoria { ContenidoArchivoVisual(CatalogoMemoria(), {}, {}) } }
        val lista = regla.onNodeWithTag("memoria_archivo_lista")
        lista.performScrollToNode(hasTestTag("memoria_archivo_mapa"))
        regla.onNodeWithTag("memoria_archivo_mapa").assertIsNotEnabled()
        lista.performScrollToNode(hasText("No hay comparaciones fotográficas autorizadas para este filtro."))
        regla.onNodeWithText("No hay comparaciones fotográficas autorizadas para este filtro.").assertExists()
    }
}
