// Adaptado del minimapa de PsicoRuta, revisión 04.
package com.campusdigital.feature.campus.melendez

import com.campusdigital.core.domain.campus.DireccionPeatonal
import com.campusdigital.core.domain.campus.GrafoPeatonal
import com.campusdigital.core.domain.campus.NodoPeatonal
import com.campusdigital.core.domain.campus.ResultadoRutaPeatonal
import com.campusdigital.core.domain.campus.TramoPeatonal
import java.io.Reader
import java.text.Normalizer
import kotlin.math.*

internal data class Punto(val x: Double, val y: Double) {
    fun distancia(p: Punto) = hypot(x - p.x, y - p.y)
    companion object {
        fun gps(lat: Double, lon: Double) = Punto((lon + 76.538) * 111120, (3.381 - lat) * 110580)
    }
}

internal fun codigo(espacio: String): String? =
    Regex("^([A-Z])\\s*-?\\s*(\\d+)(?=\\s|-|$)").find(espacio.trim().uppercase())
        ?.let { it.groupValues[1] + it.groupValues[2] }

private fun clave(s: String) = Normalizer.normalize(s.uppercase(), Normalizer.Form.NFD)
    .replace(Regex("[^A-Z0-9]"), "")

internal data class Edificio(val id: String, val nombre: String, val nodo: Int, val forma: List<Punto>) {
    val centro = Punto(forma.map { it.x }.average(), forma.map { it.y }.average())
    val indice = clave(nombre)
}

internal data class Entrada(val nombre: String, val nodo: Int)
internal data class Tramo(val a: Int, val b: Int, val servicio: Boolean)
internal data class Ruta(val puntos: List<Punto>, val metros: Int, val servicio: Boolean)

internal class Campus(archivo: Reader) {
    val edificios = linkedMapOf<String, Edificio>()
    val puertas = mutableListOf<Entrada>()
    val puntos = mutableListOf<Punto>()
    val tramos = mutableListOf<Tramo>()
    val lagos = mutableListOf<List<Punto>>()
    var limite = emptyList<Punto>()
        private set
    private val grafo: GrafoPeatonal

    init {
        fun forma(s: String) = s.split(' ').map {
            Punto(it.substringBefore(',').toDouble(), it.substringAfter(',').toDouble())
        }
        archivo.forEachLine { linea ->
            val f = linea.split('\t')
            when (f.first()) {
                "C" -> limite = forma(f[1])
                "L" -> lagos.add(forma(f[1]))
                "P" -> puntos.add(Punto(f[1].toDouble(), f[2].toDouble()))
                "R" -> tramos.add(Tramo(f[1].toInt(), f[2].toInt(), f[3] == "1"))
                "G" -> puertas.add(Entrada(f[1], f[2].toInt()))
                "B" -> edificios[f[1]] = Edificio(f[1], f[2], f[3].toInt(), forma(f[4]))
            }
        }
        require(limite.size > 3 && puertas.isNotEmpty() && edificios.isNotEmpty())
        require(edificios.size == 70 && puertas.size == 4 && puntos.size == 2333 && tramos.size == 2391)
        require(puntos.all { it.x.isFinite() && it.y.isFinite() })
        require(edificios.values.all { it.forma.size >= 3 && it.forma.first() == it.forma.last() })
        // El TSV 04 no codifica sentido. El grafo dirigido original de CampusDigital sigue intacto.
        grafo = GrafoPeatonal(
            puntos.mapIndexed { id, p -> NodoPeatonal(id.toString(), p.x / 111120 - 76.538, 3.381 - p.y / 110580) },
            tramos.mapIndexedNotNull { id, t ->
                if (t.a in nodosEnRevision || t.b in nodosEnRevision) return@mapIndexedNotNull null
                val metros = puntos[t.a].distancia(puntos[t.b])
                val coste = metros * if (t.servicio) 1.8 else 1.0
                TramoPeatonal(id.toString(), t.a.toString(), t.b.toString(),
                    (coste * 1000).roundToLong(), DireccionPeatonal.AMBOS)
            },
        )
        require(edificios.values.all { it.nodo in puntos.indices } && puertas.all { it.nodo in puntos.indices })
    }

    fun buscar(texto: String): List<Edificio> {
        val q = clave(texto)
        if (q.isEmpty()) return edificios.values.toList()
        val exacto = codigo(texto)
        return edificios.values.filter { it.id == exacto || it.id.startsWith(q) || q in it.indice }
            .sortedBy { when {
                it.id == exacto || it.id == q -> 0
                it.indice == q -> 1
                it.id.startsWith(q) -> 2
                it.indice.startsWith(q) -> 3
                else -> 4
            } }
    }

    fun dentro(p: Punto): Boolean {
        var interior = false
        for (i in 1 until limite.size) {
            val a = limite[i - 1]
            val b = limite[i]
            if ((a.y > p.y) != (b.y > p.y) &&
                p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) interior = !interior
        }
        return interior
    }

    fun cercano(p: Punto) = puntos.indices.filterNot { it in nodosEnRevision }.minByOrNull { puntos[it].distancia(p) }
        ?.takeIf { dentro(p) && puntos[it].distancia(p) <= 45 }

    // En este adaptador, el coste interno usa la penalización. La UI solo recibe distancia física.
    fun ruta(inicio: Int, fin: Int, cancelar: () -> Boolean = { false }): Ruta? {
        if (inicio in nodosEnRevision || fin in nodosEnRevision) return null
        val resultado = grafo.calcular(inicio.toString(), fin.toString(), cancelar = cancelar)
        if (resultado !is ResultadoRutaPeatonal.Encontrada) return null
        val ids = resultado.nodos.map { it.id.toInt() }
        val linea = ids.map { puntos[it] }
        return Ruta(
            linea,
            linea.zipWithNext { a, b -> a.distancia(b) }.sum().roundToInt(),
            resultado.pasos.any { tramos[it.tramo.id.toInt()].servicio },
        )
    }

    fun aviso(e: Edificio, ruta: Ruta): String = buildList {
        add("El cálculo excluye el paso en revisión de E20.")
        if (ruta.servicio) add("Incluye vías de servicio. Verifica el paso peatonal.")
        val otros = edificios.values.filter { it.id != e.id && it.nodo == e.nodo }
        if (otros.isNotEmpty()) add("Comparte el punto final con " + otros.joinToString { it.id } + ".")
        if (e.id in finalesLejanos) add("El final queda a más de 12 m del contorno.")
        add("Ruta orientativa hasta las inmediaciones. Comprueba el acceso.")
    }.joinToString(" ")

    companion object {
        // Resultados de tools/campus-map/verificar_psicoruta.py, fijados a la huella del TSV.
        const val SHA = "507e885bee692d6a16f0c132b26dd5a8d890f24a6c3f4265d45bbb4640547222"
        val nodosEnRevision = setOf(2187, 2188)
        val enRevision = setOf("A2", "C7")
        val finalesLejanos = setOf("A7","B17","B18","B19","B20","C7","C9","D16",
            "E9","E28","E29","E32","E44","E46","E50","E52")
    }
}
