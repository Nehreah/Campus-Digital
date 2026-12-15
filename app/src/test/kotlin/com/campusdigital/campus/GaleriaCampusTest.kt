package com.campusdigital.campus

import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.feature.campus.enlaceFuenteCampus
import com.campusdigital.feature.campus.fotosDeEdificio
import com.campusdigital.feature.campus.rutaFotoCampus
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class GaleriaCampusTest {
    private val foto = FotoCampus("C1", "C1/C1_1.thumb.webp", "C1/C1_1.webp", "", "", 1, 1, "",
        "Autor de prueba", "CC BY 4.0", "Archivo de prueba", "https://example.org/foto", "2020")

    @Test fun rutasDelGenerador() {
        assertEquals("campus/imagenes/C1/C1_1.webp", rutaFotoCampus("C1", foto.archivoDetalle))
        assertEquals("campus/imagenes/C1/C1_1.thumb.webp", rutaFotoCampus("C1", foto.archivoMiniatura))
    }

    @Test fun rutasAjenasOInvalidas() {
        listOf("../C1/C1_1.webp", "/C1/C1_1.webp", "C2/C2_1.webp", "C1/C2_1.webp", "C1/C1_1.jpg",
            "C1/C1_1.webp?x=1", "C1/../C1_1.webp").forEach { assertNull(rutaFotoCampus("C1", it)) }
        assertNull(rutaFotoCampus("../C1", foto.archivoDetalle))
    }

    @Test fun urlsDeFuente() {
        assertEquals("https://example.org/foto", enlaceFuenteCampus(" https://example.org/foto "))
        assertEquals("http://example.org/foto", enlaceFuenteCampus("http://example.org/foto"))
        listOf("javascript:alert(1)", "file:///tmp/foto", "https:///foto", "https://usuario@example.org/", "").forEach {
            assertNull(enlaceFuenteCampus(it))
        }
    }

    @Test fun excluyeFotosAjenasSinAtribucionYDuplicadas() {
        val fotos = listOf(foto, foto, foto.copy(codigoEdificio = "C2"), foto.copy(autor = ""),
            foto.copy(licencia = " "), foto.copy(fecha = ""), foto.copy(fuente = ""),
            foto.copy(urlFuente = "file:///x"), foto.copy(archivoMiniatura = "C2/C2_1.thumb.webp"))
        assertEquals(listOf(foto), fotosDeEdificio("C1", fotos))
    }

    @Test fun mantieneOrdenDeCatalogo() {
        val otra = foto.copy(archivoDetalle = "C1/C1_2.webp", archivoMiniatura = "C1/C1_2.thumb.webp")
        assertEquals(listOf(otra, foto), fotosDeEdificio("C1", listOf(otra, foto)))
    }
}
