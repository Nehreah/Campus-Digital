package com.campusdigital.core.domain.campus

import com.campusdigital.core.common.resultado.Resultado
import kotlin.test.*

class LectorGrafoPeatonalTest {
    // Salida sintética de construir() de M13.4, con metadatos de prueba; no es cartografía real.
    private val fixture = """{"type":"FeatureCollection","bbox":[-76.55,3.35,-76.5,3.4],"features":[{"type":"Feature","id":"n:1","geometry":{"type":"Point","coordinates":[-76.53,3.37]},"properties":{"clase":"nodo","id":"1"}},{"type":"Feature","id":"n:2","geometry":{"type":"Point","coordinates":[-76.5299,3.37]},"properties":{"clase":"nodo","id":"2"}},{"type":"Feature","id":"osm:20:0","geometry":{"type":"LineString","coordinates":[[-76.53,3.37],[-76.5299,3.37]]},"properties":{"desde":"1","hasta":"2","direccion":"ambos","metros":11.1,"osm_way":20,"tipo":"footway","superficie":"paved","silla_ruedas":"unknown","escaleras":false,"capa":null,"puente":null,"tunel":null,"clase":"tramo"}}],"campus_graph":{"version":1,"nodos":2,"tramos":1,"conexo_dirigido":true,"fuente":"Prueba sintética","osm_sha256":"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa","correcciones_sha256":null,"licencia":"ODbL 1.0","atribucion":"© OpenStreetMap contributors"}}"""
    private fun leer(s: String) = LectorGrafoPeatonal.leer(s.encodeToByteArray())

    @Test fun leeContratoYCalculaEnAmbosSentidos() {
        val g = assertIs<Resultado.Exito<GrafoPeatonal>>(leer(fixture)).valor
        val ida = assertIs<ResultadoRutaPeatonal.Encontrada>(g.calcular("1", "2"))
        val vuelta = assertIs<ResultadoRutaPeatonal.Encontrada>(g.calcular("2", "1"))
        assertEquals(ida.milimetros, vuelta.milimetros)
        assertEquals(listOf("2", "1"), vuelta.nodos.map { it.id })
        assertEquals("paved", ida.pasos.single().tramo.superficie)
        assertEquals("ODbL 1.0", g.procedencia?.licencia)
    }

    @Test fun rechazaSentidoQueRompeConectividad() {
        assertIs<Resultado.Fallo>(leer(fixture.replace("\"direccion\":\"ambos\"", "\"direccion\":\"ida\"")))
    }

    @Test fun aceptaSentidoRealDeclaradoSinInventarRetorno() {
        val texto = fixture.replace("\"direccion\":\"ambos\"", "\"direccion\":\"ida\"")
            .replace("\"conexo_dirigido\":true", "\"conexo_dirigido\":false")
        val g = assertIs<Resultado.Exito<GrafoPeatonal>>(leer(texto)).valor
        assertIs<ResultadoRutaPeatonal.Encontrada>(g.calcular("1", "2"))
        assertIs<ResultadoRutaPeatonal.SinRuta>(g.calcular("2", "1"))
        assertIs<Resultado.Fallo>(leer(fixture.replace("\"conexo_dirigido\":true", "\"conexo_dirigido\":false")))
    }

    @Test fun rechazaMetadatosGeometriaYPesos() {
        assertIs<Resultado.Fallo>(leer(fixture.replace("\"version\":1", "\"version\":2")))
        assertIs<Resultado.Fallo>(leer(fixture.replace("\"hasta\":\"2\"", "\"hasta\":\"1\"")))
        assertIs<Resultado.Fallo>(leer(fixture.replace(Regex("\"metros\":[0-9.]+"), "\"metros\":1")))
        assertIs<Resultado.Fallo>(leer(fixture.replace("\"nodos\":2", "\"nodos\":3")))
    }

    @Test fun rechazaEntradaInvalida() {
        assertIs<Resultado.Fallo>(leer("[]"))
        assertIs<Resultado.Fallo>(leer("{"))
        assertIs<Resultado.Fallo>(LectorGrafoPeatonal.leer(byteArrayOf(0xc3.toByte(), 0x28)))
        assertIs<Resultado.Fallo>(LectorGrafoPeatonal.leer(ByteArray(8 * 1024 * 1024 + 1)))
    }
}
