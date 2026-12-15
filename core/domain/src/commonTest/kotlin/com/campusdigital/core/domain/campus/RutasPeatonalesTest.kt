package com.campusdigital.core.domain.campus

import kotlin.random.Random
import kotlin.test.*

class RutasPeatonalesTest {
    private val ns = listOf(NodoPeatonal("A", -76.53, 3.37), NodoPeatonal("B", -76.529, 3.37),
        NodoPeatonal("C", -76.528, 3.37), NodoPeatonal("D", -76.53, 3.371))
    private fun t(id: String, a: String, b: String, mm: Long, d: DireccionPeatonal = DireccionPeatonal.AMBOS) =
        TramoPeatonal(id, a, b, mm, d)
    private fun ruta(g: GrafoPeatonal, a: String, b: String) = assertIs<ResultadoRutaPeatonal.Encontrada>(g.calcular(a, b))

    @Test fun conjuntosAlcanzablesRespetanSentidoYEscaleras() {
        val g = GrafoPeatonal(ns, listOf(t("ab", "A", "B", 1000, DireccionPeatonal.IDA),
            t("bc", "B", "C", 1000).copy(escaleras = true)))
        assertEquals(setOf("A","B","C"), g.nodosAlcanzables("A"))
        assertEquals(setOf("A","B"), g.nodosAlcanzables("A", evitarEscaleras = true))
        assertEquals(setOf("A","B","C"), g.nodosAlcanzables("C", hacia = true))
        assertEquals(setOf("C"), g.nodosAlcanzables("C", hacia = true, evitarEscaleras = true))
        assertEquals(setOf("D"), g.nodosAlcanzables("D"))
        assertEquals(emptySet(), g.nodosAlcanzables("X"))
    }

    @Test fun paresDeEdificiosSinteticos() {
        val g = GrafoPeatonal(ns, listOf(t("ab", "A", "B", 111000), t("bc", "B", "C", 111000),
            t("ac", "A", "C", 350000), t("ad", "A", "D", 111000)))
        // IDs de entradas de prueba, no edificios reales ni enlaces inferidos.
        val entradas = mapOf("edificio1" to "A", "edificio2" to "C", "edificio3" to "D")
        val r = ruta(g, entradas.getValue("edificio1"), entradas.getValue("edificio2"))
        assertEquals(222000L, r.milimetros); assertEquals(222.0, r.metros)
        assertEquals(listOf("A", "B", "C"), r.nodos.map { it.id })
        assertEquals(listOf("ab", "bc"), r.pasos.map { it.tramo.id })
        assertEquals(333000L, ruta(g, "C", "D").milimetros)
    }

    @Test fun respetaSentidoYGeometriaInversa() {
        val g = GrafoPeatonal(ns, listOf(t("ab", "A", "B", 111000, DireccionPeatonal.IDA),
            t("cb", "C", "B", 111000, DireccionPeatonal.VUELTA)))
        assertEquals(listOf("A", "B", "C"), ruta(g, "A", "C").nodos.map { it.id })
        assertEquals("B", ruta(g, "A", "C").pasos.last().desde)
        assertEquals(ResultadoRutaPeatonal.SinRuta, g.calcular("C", "A"))
    }

    @Test fun extremosYCasoTrivial() {
        val g = GrafoPeatonal(ns, emptyList())
        assertEquals(ResultadoRutaPeatonal.ExtremoDesconocido, g.calcular("X", "B"))
        assertEquals(ResultadoRutaPeatonal.SinRuta, g.calcular("A", "B"))
        assertEquals(0L, ruta(g, "A", "A").milimetros)
        assertEquals(emptyList(), ruta(g, "A", "A").pasos)
        assertEquals(ResultadoRutaPeatonal.Cancelada, g.calcular("A", "A") { true })
    }

    @Test fun noUneCoordenadasCoincidentes() {
        val g = GrafoPeatonal(ns + ns[0].copy(id = "X"), listOf(t("ab", "A", "B", 111000)))
        assertEquals(ResultadoRutaPeatonal.SinRuta, g.calcular("X", "B"))
    }

    @Test fun rechazaGrafoInvalido() {
        assertFailsWith<IllegalArgumentException> { GrafoPeatonal(ns + ns[0], emptyList()) }
        assertFailsWith<IllegalArgumentException> { GrafoPeatonal(ns, listOf(t("a", "A", "X", 1))) }
        assertFailsWith<IllegalArgumentException> { GrafoPeatonal(ns, listOf(t("a", "A", "B", 0))) }
        assertFailsWith<IllegalArgumentException> { GrafoPeatonal(ns + NodoPeatonal("X", Double.NaN, 0.0), emptyList()) }
    }

    @Test fun determinismoYCancelacion() {
        val ts = listOf(t("ab", "A", "B", 20), t("bc", "B", "C", 20), t("ad", "A", "D", 20), t("dc", "D", "C", 20))
        assertEquals(ruta(GrafoPeatonal(ns, ts), "A", "C"), ruta(GrafoPeatonal(ns.reversed(), ts.reversed()), "A", "C"))
        var consultas = 0
        assertEquals(ResultadoRutaPeatonal.Cancelada, GrafoPeatonal(ns, ts).calcular("A", "C") { ++consultas > 3 })
    }

    @Test fun coincideConOraculoDeCaminosMinimos() {
        val random = Random(135)
        repeat(24) {
            val n = List(12) { i -> NodoPeatonal(i.toString(), -76.53 + random.nextDouble() / 1000, 3.37 + random.nextDouble() / 1000) }
            val ts = buildList {
                for (i in n.indices) for (j in n.indices) if (i != j && random.nextInt(4) == 0) {
                    add(t("$i-$j", "$i", "$j", random.nextLong(1, 300000), DireccionPeatonal.IDA))
                }
            }
            val g = GrafoPeatonal(n, ts)
            val costos = Array(n.size) { i -> LongArray(n.size) { j -> if (i == j) 0 else Long.MAX_VALUE / 4 } }
            ts.forEach { costos[it.desde.toInt()][it.hasta.toInt()] = it.milimetros }
            for (k in n.indices) for (i in n.indices) for (j in n.indices) costos[i][j] = minOf(costos[i][j], costos[i][k] + costos[k][j])
            for (i in n.indices) for (j in n.indices) {
                val r = g.calcular("$i", "$j")
                if (costos[i][j] == Long.MAX_VALUE / 4) assertEquals(ResultadoRutaPeatonal.SinRuta, r)
                else assertEquals(costos[i][j], assertIs<ResultadoRutaPeatonal.Encontrada>(r).milimetros)
            }
        }
    }
}
