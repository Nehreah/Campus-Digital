package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoDetectiveMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DetectiveMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private fun id(s: String) = IdMemoria(s)
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val f = FuenteMemoria(id("f"), "Fixture", listOf("Autor"), TipoFuente.ARCHIVO, "APA sintética", revision = ok)
    private val es = (1..2).map { AcontecimientoMemoria(id("e$it"), FechaHistorica("199$it"), TerritorioMemoria.COLOMBIA, "Fixture $it", revision = ok) }
    private val a = AfirmacionMemoria(id("a"), es[0].id, TipoAfirmacion.HECHO, "Hecho sintético", ok)
    private val c = CatalogoMemoria(acontecimientos = es, fuentes = listOf(f), afirmaciones = listOf(a), evidencias = listOf(EvidenciaMemoria(a.id, f.id, PapelEvidencia.RESPALDA, "p. 1", revision = ok)))
    private val p = PreguntaEducativa(id("p"), ok, 1, a.id, 1, f.id, 1, 1, "p. 1", "Identifica el hecho", es.map { OpcionEducativa(it.id,it.titulo) }, setOf(es[0].id), listOf("Pista sintética"), "Explicación sintética")
    private val banco = listOf(ExpedienteDetective(p, es.associate { it.id to 1 }))
    @Test fun sin_expedientes() {
        val sesion = MotorDetectiveDeArchivo.iniciar(c,1,emptyList(),1)
        regla.setContent { TemaMemoria { ContenidoDetectiveMemoria(sesion, {}, {}, {}) } }
        regla.onNodeWithText("Todavía no hay expedientes de archivo revisados y autorizados.").assertExists()
        regla.onNodeWithTag("detective_pista").assertDoesNotExist()
    }
    @Test fun pista_respuesta_repeticion() {
        val sesion = MotorDetectiveDeArchivo.iniciar(c,1,banco,1)
        regla.setContent { TemaMemoria { ContenidoDetectiveMemoria(sesion, {}, {}, {}) } }
        val lista = regla.onNodeWithTag("memoria_detective_lista")
        lista.performScrollToNode(hasTestTag("detective_pista"))
        regla.onNodeWithTag("detective_pista").performClick()
        regla.onNodeWithText("Pista 1: Pista sintética").assertExists()
        lista.performScrollToNode(hasTestTag("detective_opcion_e1"))
        regla.onNodeWithTag("detective_opcion_e1").performClick()
        lista.performScrollToNode(hasText("Identificación correcta"))
        regla.onNodeWithText("Identificación correcta").assertExists()
        lista.performScrollToNode(hasTestTag("detective_repetir"))
        regla.onNodeWithTag("detective_repetir").performClick()
        regla.onNodeWithText("Identificación correcta").assertDoesNotExist()
    }
}
