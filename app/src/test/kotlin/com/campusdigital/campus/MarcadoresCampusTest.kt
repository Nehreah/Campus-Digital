package com.campusdigital.campus

import com.campusdigital.core.model.campus.*
import com.campusdigital.feature.campus.*
import org.junit.jupiter.api.Test
import kotlin.test.*

class MarcadoresCampusTest {
    private val limites = LimitesCampus(-76.55, 3.35, -76.50, 3.40)
    private fun edificio(codigo: String, lat: Double = 3.374, lon: Double = -76.531, futuro: Boolean = false) =
        EdificioCampus(codigo, ZonaCampus.D, "D", 1, null, codigo, codigo, null,
            EstadoEdificio.EXISTENTE, if (futuro) EstadoEdificio.PROYECTADO else EstadoEdificio.EXISTENTE,
            emptyList(), emptyList(), "", listOf(CategoriaCampus.ACADEMICO, CategoriaCampus.INVESTIGACION),
            UbicacionCampus(lat, lon, "referencial", "prueba"))

    @Test fun soloCoordenadasValidasYUnicas() {
        val e = edificio("D1")
        assertEquals(listOf("D1"), puntosCampus(listOf(e, edificio("D2", 0.0), edificio("D3", Double.NaN),
            edificio("D4").copy(ubicacion = null), edificio("D5"), edificio("D5")), limites).map { it.edificio.codigo })
    }
    @Test fun proyectadosYDiscrepancias() {
        val e = edificio("D1", futuro = true)
        assertTrue(puntosCampus(listOf(e), limites).isEmpty())
        assertEquals("proyectado", puntosCampus(listOf(e), limites, FiltrosCampus(ocultarProyectados = false)).single().icono)
    }
    @Test fun categoriaActiva() {
        val p = puntosCampus(listOf(edificio("D1")), limites, FiltrosCampus(categoria = CategoriaCampus.INVESTIGACION)).single()
        assertEquals("investigacion", p.icono)
        assertTrue(puntosCampus(listOf(edificio("D1")), limites, FiltrosCampus(categoria = CategoriaCampus.SALUD)).isEmpty())
    }
    @Test fun coberturaDePlanoUsaSoloCoordenadasValidasYExistentes() {
        val e1 = edificio("D1")
        val e2 = edificio("D2", lat = 3.375, lon = -76.532)
        val b = assertNotNull(limitesPlanoCampus(listOf(e1, e2, edificio("P1", 3.39, futuro = true), edificio("X1", 0.0))))
        assertTrue(b.sur < 3.374 && b.norte > 3.375 && b.norte < 3.39)
        assertTrue(b.oeste < -76.532 && b.este > -76.531)
        assertNull(limitesPlanoCampus(listOf(e1)))
    }
}
