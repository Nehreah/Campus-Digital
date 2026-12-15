package com.campusdigital.campus

import com.campusdigital.core.domain.campus.*
import com.campusdigital.feature.campus.*
import org.junit.jupiter.api.Test
import kotlin.test.*

class AccesosRutaCampusTest {
    private val b = ArchivoMapaCampus.Cabecera(-76.55,3.35,-76.50,3.40,14,20,0,1,1)
    private val a = NodoPeatonal("1",-76.54,3.37)
    private val z = NodoPeatonal("2",-76.53,3.38)
    private val fuera = NodoPeatonal("3",-76.56,3.37)
    private val grafo = GrafoPeatonal(listOf(a,z,fuera), emptyList())
    private val sha = "a".repeat(64)
    private val cabecera = "grafo_sha256\t$sha\nid\ttipo\tcodigo\tnombre\tnodo\tfuente\n"
    private val entrada = "e1\tentrada\t\tEntrada de prueba\t1\tFuente de prueba"
    private val edificio = "b1\tedificio\tD1\tAcceso de prueba\t2\tFuente de prueba"
    private fun leer(vararg filas: String) = leerAccesosRutaCampus(cabecera + filas.joinToString("\n"), sha, grafo, b)

    @Test fun accesosDocumentados() {
        val r = leer(entrada, edificio)
        assertNull(r[0].codigo); assertEquals("D1",r[1].codigo); assertEquals(z,r[1].nodo)
    }
    @Test fun rechazaVersionDistinta() {
        assertFails { leerAccesosRutaCampus(cabecera+entrada, "b".repeat(64), grafo, b) }
    }
    @Test fun rechazaDuplicadosYReferenciasInvalidas() {
        assertFails { leer(entrada,entrada) }
        assertFails { leer(entrada.replace("\t1\t","\t4\t")) }
        assertFails { leer(entrada.replace("\t1\t","\t3\t")) }
        assertFails { leer(entrada.substringBeforeLast('\t')+"\t") }
        assertFails { leer(edificio.replace("\tD1\t","\t\t")) }
    }
    @Test fun entradaCercanaNuncaEsEdificio() {
        val r = leer(entrada,edificio)
        assertEquals("e1",entradaCercanaCampus(r,z.latitud,z.longitud)?.id)
        assertNull(entradaCercanaCampus(r,Double.NaN,z.longitud))
        assertNull(entradaCercanaCampus(listOf(r[1]),a.latitud,a.longitud))
    }
    @Test fun sugerenciaSenderoExigeNodoConTramoYLecturaCercana() {
        val conTramo = GrafoPeatonal(listOf(a,z,fuera), listOf(TramoPeatonal("t",a.id,z.id,1500000,DireccionPeatonal.AMBOS)))
        val p = PosicionCampusLocal(a.latitud,a.longitud,8f,1L)
        assertEquals(a, puntoSenderoCercanoCampus(conTramo,p)?.acceso?.nodo)
        assertNull(puntoSenderoCercanoCampus(conTramo,p.copy(precisionMetros=26f)))
        assertNull(puntoSenderoCercanoCampus(conTramo,p.copy(latitud=fuera.latitud,longitud=fuera.longitud)))
        assertNull(puntoSenderoCercanoCampus(grafo,p))
    }
    @Test fun coberturaDelRecorrido() {
        assertTrue(rutaDentroMapa(listOf(a,z),b))
        assertFalse(rutaDentroMapa(listOf(a,fuera,z),b))
        assertFalse(rutaDentroMapa(emptyList(),b))
    }
    @Test fun sugerenciaGpsSoloAccesosDocumentadosYPrecisos() {
        val accesos = leer(entrada, edificio)
        val p = PosicionCampusLocal(z.latitud, z.longitud, 8f, 1L)
        assertEquals("b1", accesoCercanoCampus(accesos, p)?.acceso?.id)
        assertNull(accesoCercanoCampus(accesos, p.copy(precisionMetros = 60f)))
        assertNull(accesoCercanoCampus(accesos, p.copy(latitud = 3.39)))
    }
}
