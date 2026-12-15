package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoJuegoAdicionalMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JuegosAdicionalesMemoriaTest {
    @get:Rule val regla = createComposeRule()
    @Test fun modo_sin_fichas() {
        val juego = MotorJuegosAdicionalesMemoria.iniciar(CatalogoMemoria(), JuegoMemoriaI.EPOCA, 1, emptyList(), 1)
        regla.setContent { TemaMemoria { ContenidoJuegoAdicionalMemoria(juego, {}, {}, {}) } }
        regla.onNodeWithText("Adivina la época").assertExists()
        regla.onNodeWithText("Todavía no hay fichas revisadas y autorizadas para este juego.").assertExists()
        regla.onNodeWithTag("juego_i_pista").assertDoesNotExist()
    }
    @Test fun fragmento_pista_respuesta_y_repeticion() {
        fun id(s: String) = IdMemoria(s)
        val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
        val e = AcontecimientoMemoria(id("e"), FechaHistorica("1991", FechaParcial(1991)), TerritorioMemoria.COLOMBIA, "Fixture", revision = ok)
        val f = FuenteMemoria(id("f"), "Fixture", listOf("Autor"), TipoFuente.LIBRO, "APA sintética", revision = ok)
        val a = AfirmacionMemoria(id("a"), e.id, TipoAfirmacion.HECHO, "Texto alfa final", ok)
        val c = CatalogoMemoria(acontecimientos = listOf(e), fuentes = listOf(f), afirmaciones = listOf(a), evidencias = listOf(EvidenciaMemoria(a.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)))
        val p = PreguntaEducativa(id("p"),ok,1,a.id,1,f.id,1,1,"p. 1","Fixture",listOf(OpcionEducativa(id("uno"),"alfa"),OpcionEducativa(id("dos"),"beta")),setOf(id("uno")),listOf("Pista sintética"),"Explicación sintética")
        val juego = MotorJuegosAdicionalesMemoria.iniciar(c,JuegoMemoriaI.FRAGMENTOS,1,listOf(FichaJuegoI.Fragmento(p,1,"Texto ","alfa"," final")),1)
        regla.setContent { TemaMemoria { ContenidoJuegoAdicionalMemoria(juego, {}, {}, {}) } }
        val lista = regla.onNodeWithTag("memoria_juego_i_lista")
        lista.performScrollToNode(hasTestTag("juego_i_pista")); regla.onNodeWithTag("juego_i_pista").performClick()
        regla.onNodeWithText("Pista 1: Pista sintética").assertExists()
        lista.performScrollToNode(hasTestTag("juego_i_opcion_uno")); regla.onNodeWithTag("juego_i_opcion_uno").performClick()
        lista.performScrollToNode(hasText("Respuesta correcta")); regla.onNodeWithText("Respuesta correcta").assertExists()
        lista.performScrollToNode(hasTestTag("juego_i_repetir")); regla.onNodeWithTag("juego_i_repetir").performClick()
        regla.onNodeWithText("Respuesta correcta").assertDoesNotExist()
    }
}
