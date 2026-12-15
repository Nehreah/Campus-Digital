package com.campusdigital.core.domain.campus

import kotlin.test.*

class ProgresoRutaPeatonalTest {
    private val ns = listOf(NodoPeatonal("a",-76.53,3.37), NodoPeatonal("b",-76.529,3.37), NodoPeatonal("c",-76.529,3.371))
    private val ts = listOf(TramoPeatonal("ab","a","b",111000,DireccionPeatonal.AMBOS,true),
        TramoPeatonal("bc","b","c",111000,DireccionPeatonal.AMBOS))
    private val g = GrafoPeatonal(ns,ts)
    private val r = assertIs<ResultadoRutaPeatonal.Encontrada>(g.calcular("a","c"))
    @Test fun progresoYGiro() {
        val p = assertIs<ProgresoRutaPeatonal.EnRuta>(estimarProgresoRuta(r,-76.5295,3.37,5.0))
        assertEquals(166.5,p.restantesMetros,0.1)
        assertEquals(GiroRutaPeatonal.IZQUIERDA,p.proximoGiro)
        assertEquals(55.5,p.hastaGiroMetros!!,0.1)
        assertFalse(p.cercaDestino)
    }
    @Test fun precisionYDesvio() {
        assertIs<ProgresoRutaPeatonal.SinPrecision>(estimarProgresoRuta(r,-76.5295,3.37,21.0))
        assertIs<ProgresoRutaPeatonal.Fuera>(estimarProgresoRuta(r,-76.5295,3.369,5.0))
        assertTrue(assertIs<ProgresoRutaPeatonal.EnRuta>(estimarProgresoRuta(r,-76.529,3.371,5.0)).cercaDestino)
    }
    @Test fun escaleras() {
        assertEquals(ResultadoRutaPeatonal.SinRuta,g.calcular("a","c",evitarEscaleras=true))
        val g2=GrafoPeatonal(ns,ts+TramoPeatonal("ac","a","c",250000,DireccionPeatonal.AMBOS))
        val alternativa=assertIs<ResultadoRutaPeatonal.Encontrada>(g2.calcular("a","c",evitarEscaleras=true))
        assertEquals(250000L,alternativa.milimetros)
        assertFalse(alternativa.pasos.any { it.tramo.escaleras })
    }
    @Test fun senderosParalelosAmbiguos() {
        val nodos=ns.take(2)+listOf(NodoPeatonal("d",-76.529,3.37004),NodoPeatonal("e",-76.53,3.37004))
        val tramos=listOf(ts[0],TramoPeatonal("bd","b","d",4500,DireccionPeatonal.AMBOS),
            TramoPeatonal("de","d","e",111000,DireccionPeatonal.AMBOS))
        val vuelta=assertIs<ResultadoRutaPeatonal.Encontrada>(GrafoPeatonal(nodos,tramos).calcular("a","e"))
        assertIs<ProgresoRutaPeatonal.Ambiguo>(estimarProgresoRuta(vuelta,-76.5295,3.37002,6.0))
    }
}
