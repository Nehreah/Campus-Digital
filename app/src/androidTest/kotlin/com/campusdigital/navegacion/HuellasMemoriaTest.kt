package com.campusdigital.navegacion

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.ContenidoHuellasMemoria
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HuellasMemoriaTest {
    @get:Rule val regla = createComposeRule()
    private val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    private val f = FuenteMemoria(IdMemoria("f"), "Fixture", listOf("Autor"), TipoFuente.LIBRO, "APA sintética", revision = ok)
    private val eventos = (1..2).map { AcontecimientoMemoria(IdMemoria("e$it"), FechaHistorica("199$it", FechaParcial(1990+it)), TerritorioMemoria.COLOMBIA, "Fixture $it", revision = ok) }
    private val hechos = eventos.mapIndexed { i,e -> AfirmacionMemoria(IdMemoria("a$i"),e.id,TipoAfirmacion.HECHO,"Fecha sintética",ok) }
    private val catalogo = CatalogoMemoria(acontecimientos=eventos, fuentes=listOf(f), afirmaciones=hechos, evidencias=hechos.map{EvidenciaMemoria(it.id,f.id,PapelEvidencia.RESPALDA,"p. 1",revision=ok)})
    private val banco = eventos.mapIndexed{i,e -> FechaRevisadaHuellas(e.id,ok,1,1,e.fecha,hechos[i].id,1,f.id,1,1,"p. 1")}
    @Test fun estado_vacio_sin_publicacion() {
        val sesion = MotorHuellasDelTiempo.iniciar(catalogo,emptyList(),1)
        regla.setContent { TemaMemoria { ContenidoHuellasMemoria(sesion,{}, {}, {}) } }
        regla.onNodeWithText("Todavía no hay suficientes fechas históricas con evidencia revisada y autorizada.").assertExists()
        regla.onNodeWithTag("huellas_comprobar").assertDoesNotExist()
    }
    @Test fun botones_orden_y_repeticion() {
        val sesion = MotorHuellasDelTiempo.iniciar(catalogo,banco,1)
        regla.setContent { TemaMemoria { ContenidoHuellasMemoria(sesion,{}, {}, {}) } }
        val lista = regla.onNodeWithTag("memoria_huellas_lista")
        val primero = sesion.ordenInicial.first()
        lista.performScrollToNode(hasTestTag("huellas_bajar_${primero.valor}"))
        regla.onNodeWithTag("huellas_bajar_${primero.valor}").performClick()
        lista.performScrollToNode(hasTestTag("huellas_comprobar"))
        regla.onNodeWithTag("huellas_comprobar").performClick()
        val esperado = sesion.comprobar(sesion.ordenInicial.reversed())!!.ordenValido
        val mensaje = if (esperado) "El orden es válido." else "Revisa la cronología documentada y vuelve a intentarlo."
        lista.performScrollToNode(hasText(mensaje))
        regla.onNodeWithText(mensaje).assertExists()
        lista.performScrollToNode(hasText("Repetir mismas tarjetas"))
        regla.onNodeWithText("Repetir mismas tarjetas").performClick()
        regla.onNodeWithText(mensaje).assertDoesNotExist()
    }
}
