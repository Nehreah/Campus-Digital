package com.campusdigital.campus

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.campusdigital.feature.campus.FiltrosCampus
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ZonaCampus
import com.campusdigital.feature.campus.PantallaCampus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantallaCampusTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun catalogoAusenteNoInventaEdificios() {
        regla.setContent { TemaCampusDigital { PantallaCampus(cargarCatalogo = { emptyList() }) } }
        regla.onNodeWithText("Catálogo no disponible").assertExists()
        regla.onNodeWithText("Reintentar").assertExists()
    }

    @Test
    fun cambiaCantidadDeEspaciosAlMostrarProyectados() {
        val existente = EdificioCampus(
            codigo = "C1",
            zona = ZonaCampus.C,
            nombreZona = ZonaCampus.C.descripcion,
            numero = 1,
            nomenclaturaPrevia = null,
            nombreCompleto = "Edificio de prueba",
            edificioPrincipal = "Edificio de prueba",
            nombrePropio = null,
            estado = EstadoEdificio.EXISTENTE,
            estadoSegunCarpetas = EstadoEdificio.EXISTENTE,
            dependencias = emptyList(),
            dependenciasLeyenda = emptyList(),
            descripcion = "",
            categorias = listOf(CategoriaCampus.DEPORTE),
        )
        val proyectado = existente.copy(codigo = "C2", numero = 2, estado = EstadoEdificio.PROYECTADO)
        val cargar: suspend () -> List<EdificioCampus> = { listOf(existente, proyectado) }
        regla.setContent { TemaCampusDigital { PantallaCampus(cargarCatalogo = cargar) } }
        regla.onNodeWithText("1 de 2 espacios").assertExists()
        regla.onNodeWithContentDescription("Ocultar proyectados").performClick()
        regla.onNodeWithText("2 de 2 espacios").assertExists()
    }
    @Test
    fun busquedaLocalRecibeConsultaYPermiteBorrarla() {
        val edificio = EdificioCampus("C1", ZonaCampus.C, ZonaCampus.C.descripcion, 1, null,
            "Ágora", "Ágora", null, EstadoEdificio.EXISTENTE, EstadoEdificio.EXISTENTE,
            emptyList(), emptyList(), "", listOf(CategoriaCampus.DEPORTE))
        val otro = edificio.copy(codigo = "C2", numero = 2, nombreCompleto = "Biblioteca")
        val catalogo = listOf(edificio, otro)
        val cargar: suspend () -> List<EdificioCampus> = { catalogo }
        val buscar: suspend (String, FiltrosCampus) -> List<EdificioCampus> = { consulta, filtros ->
            if (consulta == "agora") filtros.aplicar(listOf(edificio)) else emptyList()
        }
        regla.setContent { TemaCampusDigital { PantallaCampus(cargarCatalogo = cargar, buscarCatalogo = buscar) } }
        regla.onNodeWithTag("buscar_campus").performTextInput("agora")
        regla.waitUntil(5_000) {
            regla.onAllNodes(androidx.compose.ui.test.hasText("1 de 2 espacios")).fetchSemanticsNodes().isNotEmpty()
        }
        regla.onNodeWithText("1 de 2 espacios").assertExists()
        regla.onNodeWithText("Borrar").performClick()
        regla.onNodeWithText("2 de 2 espacios").assertExists()
    }

    @Test
    fun fichaMuestraAtribucionYVuelveAlListado() {
        val edificio = EdificioCampus("C1", ZonaCampus.C, ZonaCampus.C.descripcion, 1, null,
            "Edificio de prueba", "Principal", null, EstadoEdificio.EXISTENTE, EstadoEdificio.EXISTENTE,
            emptyList(), emptyList(), "Descripción sintética", listOf(CategoriaCampus.DEPORTE))
        val foto = FotoCampus("C1", "C1/C1_1.thumb.webp", "C1/C1_1.webp", "", "", 1, 1, "",
            "Autor sintético", "CC BY 4.0", "Archivo sintético", "https://example.org/foto", "2020")
        val cargar: suspend () -> List<EdificioCampus> = { listOf(edificio) }
        val fotos: suspend (String) -> List<FotoCampus> = { listOf(foto) }
        regla.setContent {
            var detalle by remember { mutableStateOf<String?>(null) }
            TemaCampusDigital {
                PantallaCampus(cargarCatalogo = cargar, codigoDetalle = detalle,
                    alAbrirDetalle = { detalle = it }, alCerrarDetalle = { detalle = null }, cargarFotos = fotos)
            }
        }
        regla.onNodeWithTag("lista_campus").performScrollToIndex(3)
        regla.onNodeWithTag("edificio-C1").performClick()
        regla.onNodeWithTag("detalle-campus").performScrollToIndex(1)
        regla.onNodeWithText("Información referencial").assertExists()
        regla.onNodeWithTag("detalle-campus").performScrollToIndex(2)
        regla.onNodeWithText("Autor: Autor sintético").assertExists()
        regla.onNodeWithText("Licencia: CC BY 4.0").assertExists()
        regla.onNodeWithTag("detalle-campus").performScrollToIndex(0)
        regla.onNodeWithText("Volver al campus").performClick()
        regla.onNodeWithTag("lista_campus").assertExists()
    }
}
