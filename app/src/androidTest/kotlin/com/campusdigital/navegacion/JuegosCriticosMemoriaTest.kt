package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoJuegoCriticoMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JuegosCriticosMemoriaTest {
    @get:Rule val regla = createComposeRule()
    @Test fun sin_fichas_autorizadas() {
        val juego=MotorJuegosCriticosMemoria.iniciar(CatalogoMemoria(),JuegoMemoriaII.FUENTES,1,emptyList(),1)
        regla.setContent { TemaMemoria { ContenidoJuegoCriticoMemoria(juego,{},{},{}) } }
        regla.onNodeWithText("Rastreador de fuentes").assertExists()
        regla.onNodeWithText("Todavía no hay fichas revisadas y autorizadas para este juego.").assertExists()
        regla.onNodeWithTag("juego_ii_pista").assertDoesNotExist()
    }
    @Test fun anatomia_no_califica_lecturas() {
        fun id(s:String)=IdMemoria(s)
        val ok=RevisionMemoria(estado=EstadoEditorial.APROBADO)
        val e=AcontecimientoMemoria(id("e"),FechaHistorica("1990",FechaParcial(1990)),TerritorioMemoria.COLOMBIA,"Fixture",revision=ok)
        val f=FuenteMemoria(id("f"),"Fixture",listOf("Autor"),TipoFuente.LIBRO,"APA sintética",revision=ok)
        val a=AfirmacionMemoria(id("a"),e.id,TipoAfirmacion.HECHO,"Escena sintética",ok)
        val cs=listOf(ConceptoMemoria(id("uno"),"Concepto uno","Definición uno",f.id,ok),ConceptoMemoria(id("dos"),"Concepto dos","Definición dos",f.id,ok))
        val c=CatalogoMemoria(acontecimientos=listOf(e),fuentes=listOf(f),afirmaciones=listOf(a),evidencias=listOf(EvidenciaMemoria(a.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)),conceptos=cs,vinculosConceptos=listOf(VinculoConceptoMemoria(e.id,cs[0].id,a.id,"Fundamento sintético",ok)))
        val p=PreguntaEducativa(id("p"),ok,1,a.id,1,f.id,1,1,"p. 1","Fixture",cs.map{OpcionEducativa(it.id,it.titulo)},setOf(cs[0].id),listOf("Pista sintética"),"Explicación sintética")
        val ficha=FichaJuegoII.Anatomia(p,1,cs.associate{it.id to 1},cs.associate{it.id to 1},mapOf(cs[0].id to 1))
        val juego=MotorJuegosCriticosMemoria.iniciar(c,JuegoMemoriaII.ANATOMIA,1,listOf(ficha),1)
        regla.setContent { TemaMemoria { ContenidoJuegoCriticoMemoria(juego,{},{},{}) } }
        val lista=regla.onNodeWithTag("memoria_juego_ii_lista")
        lista.performScrollToNode(hasTestTag("juego_ii_pista")); regla.onNodeWithTag("juego_ii_pista").performClick()
        regla.onNodeWithText("Pista 1: Pista sintética").assertExists()
        lista.performScrollToNode(hasTestTag("juego_ii_opcion_dos")); regla.onNodeWithTag("juego_ii_opcion_dos").performClick()
        lista.performScrollToNode(hasText("Lecturas documentadas")); regla.onNodeWithText("Lecturas documentadas").assertExists()
        regla.onNodeWithText("Consulta la evidencia y vuelve a intentarlo").assertDoesNotExist()
        lista.performScrollToNode(hasTestTag("juego_ii_repetir")); regla.onNodeWithTag("juego_ii_repetir").performClick()
        regla.onNodeWithText("Lecturas documentadas").assertDoesNotExist()
    }
}
