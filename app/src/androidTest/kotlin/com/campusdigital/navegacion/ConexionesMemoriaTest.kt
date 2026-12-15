package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.MotorConexionesVivas
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoConexionesMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConexionesMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private fun id(s: String) = IdMemoria(s)
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val f = FuenteMemoria(id("f"), "Fixture", listOf("Autor"), TipoFuente.ARCHIVO, "APA sintética", revision = ok)
    private val es = (1..3).map { AcontecimientoMemoria(id("e$it"), FechaHistorica("199$it"), TerritorioMemoria.COLOMBIA, "Fixture $it", revision = ok) }
    private val concepto = ConceptoMemoria(id("c"), "Concepto sintético", "Definición sintética", f.id, ok)
    private val asr = es.take(2).mapIndexed { i,e -> AfirmacionMemoria(id("a$i"), e.id, TipoAfirmacion.HECHO, "Hecho $i", ok) }
    private val c = CatalogoMemoria(acontecimientos=es, fuentes=listOf(f), afirmaciones=asr, conceptos=listOf(concepto),
        evidencias=asr.map { EvidenciaMemoria(it.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok) },
        vinculosConceptos=asr.map { VinculoConceptoMemoria(it.acontecimientoId,concepto.id,it.id,"Explicación sintética",ok) })
    @Test fun catalogo_vacio() {
        val s = MotorConexionesVivas.iniciar(CatalogoMemoria(),1)
        regla.setContent { TemaMemoria { ContenidoConexionesMemoria(s, {}, {}, {}) } }
        regla.onNodeWithText("Todavía no hay conexiones suficientes revisadas y autorizadas.").assertExists()
    }
    @Test fun alternativas_y_vista() {
        val s = MotorConexionesVivas.iniciar(c,1)
        regla.setContent { TemaMemoria { ContenidoConexionesMemoria(s, {}, {}, {}) } }
        val lista = regla.onNodeWithTag("memoria_conexiones_lista")
        lista.performScrollToNode(hasTestTag("conexiones_vista"))
        regla.onNodeWithTag("conexiones_vista").performClick()
        lista.performScrollToNode(hasTestTag("conexiones_opcion_e2"))
        regla.onNodeWithTag("conexiones_opcion_e2").performClick()
        lista.performScrollToNode(hasText("Conexión documentada"))
        regla.onNodeWithText("Conexión documentada").assertExists()
        lista.performScrollToNode(hasTestTag("conexiones_repetir"))
        regla.onNodeWithTag("conexiones_repetir").performClick()
        lista.performScrollToNode(hasTestTag("conexiones_opcion_e1"))
        regla.onNodeWithTag("conexiones_opcion_e1").performClick()
        lista.performScrollToNode(hasText("Conexión documentada"))
        regla.onNodeWithText("Conexión documentada").assertExists()
    }
}
