package com.campusdigital.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.ZonaCampus
import com.campusdigital.feature.campus.FiltrosCampus
import com.campusdigital.feature.campus.resolverEdificioCampus
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FiltrosCampusTest {
    private val deporte = edificio("C2", ZonaCampus.C, 2, CategoriaCampus.DEPORTE, anterior = "200")
    private val arte = edificio("A10", ZonaCampus.A, 10, CategoriaCampus.ARTE_Y_CULTURA, anterior = "100")
    private val aula = edificio("D3", ZonaCampus.D, 3, CategoriaCampus.ACADEMICO)
    private val futuro = deporte.copy(codigo = "C4", numero = 4, estado = EstadoEdificio.PROYECTADO)
    private val discrepante = arte.copy(codigo = "A1", numero = 1, estadoSegunCarpetas = EstadoEdificio.PROYECTADO)
    private val catalogo = listOf(futuro, deporte, discrepante, aula, arte)

    @Test
    fun `oculta proyectados y discrepancias por defecto y ordena por zona y numero`() {
        assertEquals(listOf(arte, deporte, aula), FiltrosCampus().aplicar(catalogo))
    }

    @Test
    fun `mostrar proyectados conserva ambos estados`() {
        assertEquals(listOf(discrepante, arte, deporte, futuro, aula),
            FiltrosCampus(ocultarProyectados = false).aplicar(catalogo))
    }

    @Test
    fun `combina zona y categoria sin sustituir filtros`() {
        assertEquals(listOf(deporte), FiltrosCampus(ZonaCampus.C, CategoriaCampus.DEPORTE).aplicar(catalogo))
        assertEquals(emptyList(), FiltrosCampus(ZonaCampus.C, CategoriaCampus.ARTE_Y_CULTURA).aplicar(catalogo))
    }

    @Test
    fun `resuelve codigo canonico con espacios y mayusculas`() {
        assertEquals(deporte, resolverEdificioCampus(catalogo, " c2 "))
    }

    @Test
    fun `no resuelve alias ambiguo ni desconocido`() {
        assertNull(resolverEdificioCampus(catalogo, "200"))
        assertNull(resolverEdificioCampus(catalogo, "999"))
        assertNull(resolverEdificioCampus(catalogo, " "))
        assertNull(resolverEdificioCampus(catalogo, null))
        assertEquals(arte, resolverEdificioCampus(listOf(arte, deporte), "100"))
    }

    @Test
    fun `codigo canonico prevalece sobre alias anterior`() {
        assertEquals(deporte, resolverEdificioCampus(listOf(deporte, arte.copy(nomenclaturaPrevia = "C2")), "C2"))
    }

    @Test
    fun `solo proyectados incluye discrepancias de ambas fuentes`() {
        assertEquals(listOf(discrepante, futuro),
            FiltrosCampus(ocultarProyectados = false, soloProyectados = true).aplicar(catalogo))
        assertEquals(emptyList(), FiltrosCampus(soloProyectados = true).aplicar(catalogo))
    }

    private fun edificio(
        codigo: String,
        zona: ZonaCampus,
        numero: Int,
        categoria: CategoriaCampus,
        anterior: String? = null,
    ) = EdificioCampus(
        codigo = codigo,
        zona = zona,
        nombreZona = zona.descripcion,
        numero = numero,
        nomenclaturaPrevia = anterior,
        nombreCompleto = "Edificio de prueba $codigo",
        edificioPrincipal = "Edificio de prueba",
        nombrePropio = null,
        estado = EstadoEdificio.EXISTENTE,
        estadoSegunCarpetas = EstadoEdificio.EXISTENTE,
        dependencias = emptyList(),
        dependenciasLeyenda = emptyList(),
        descripcion = "",
        categorias = listOf(categoria),
    )
}
