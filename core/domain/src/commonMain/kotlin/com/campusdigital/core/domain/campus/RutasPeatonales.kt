package com.campusdigital.core.domain.campus

import kotlin.math.*

data class NodoPeatonal(val id: String, val longitud: Double, val latitud: Double)
enum class DireccionPeatonal { AMBOS, IDA, VUELTA }
data class TramoPeatonal(
    val id: String, val desde: String, val hasta: String, val milimetros: Long,
    val direccion: DireccionPeatonal, val escaleras: Boolean = false,
    val superficie: String? = null, val sillaRuedas: String = "unknown",
)

data class PasoPeatonal(val tramo: TramoPeatonal, val desde: String, val hasta: String)

sealed interface ResultadoRutaPeatonal {
    data class Encontrada(val nodos: List<NodoPeatonal>, val pasos: List<PasoPeatonal>, val milimetros: Long) : ResultadoRutaPeatonal {
        val metros: Double get() = milimetros / 1000.0
    }
    data object ExtremoDesconocido : ResultadoRutaPeatonal
    data object SinRuta : ResultadoRutaPeatonal
    data object Cancelada : ResultadoRutaPeatonal
}

/** Grafo de solo lectura; los extremos son IDs documentados, nunca inferidos por cercanía. */
data class ProcedenciaGrafo(val fuente: String, val licencia: String, val atribucion: String, val osmSha256: String, val correccionesSha256: String?)

class GrafoPeatonal(
    nodos: List<NodoPeatonal>, tramos: List<TramoPeatonal>, val procedencia: ProcedenciaGrafo? = null,
) {
    private val porId = nodos.associateBy { it.id }
    private val salidas = porId.keys.associateWith { mutableListOf<PasoPeatonal>() }
    private val escala: Double

    init {
        require(nodos.isNotEmpty() && porId.size == nodos.size && nodos.size <= 50_000)
        require(tramos.size <= 100_000 && tramos.map { it.id }.toSet().size == tramos.size)
        require(nodos.all { it.id.isNotBlank() && it.longitud in -180.0..180.0 && it.latitud in -90.0..90.0 })
        var minimo = 1.0
        for (t in tramos.sortedBy { it.id }) {
            val a = requireNotNull(porId[t.desde]); val b = requireNotNull(porId[t.hasta])
            require(t.id.isNotBlank() && t.desde != t.hasta && t.milimetros in 1..40_100_000_000L)
            val recta = distanciaMm(a, b)
            if (recta > 0) minimo = min(minimo, t.milimetros / recta)
            if (t.direccion != DireccionPeatonal.VUELTA) salidas.getValue(a.id).add(PasoPeatonal(t, a.id, b.id))
            if (t.direccion != DireccionPeatonal.IDA) salidas.getValue(b.id).add(PasoPeatonal(t, b.id, a.id))
        }
        // La escala mínima conserva una cota inferior aun con pesos redondeados a mm.
        // Margen numérico; si la cota se degrada, A* se aproxima a Dijkstra.
        escala = minimo * 0.999999
    }

    fun nodo(id: String): NodoPeatonal? = porId[id]
    fun nodosDisponibles(): List<NodoPeatonal> = porId.values.toList()
    fun tramosDisponibles(): List<TramoPeatonal> = salidas.values.flatten().map { it.tramo }.distinctBy { it.id }

    /** Nodos alcanzables desde un origen o que pueden llegar al destino, incluyendo restricciones. */
    fun nodosAlcanzables(id: String, hacia: Boolean = false, evitarEscaleras: Boolean = false): Set<String> {
        if (id !in porId) return emptySet()
        val pasos = if (hacia) salidas.values.flatten().groupBy { it.hasta } else salidas
        val vistos = mutableSetOf(id)
        val cola = ArrayDeque<String>()
        cola.addLast(id)
        while (cola.isNotEmpty()) {
            val actual = cola.removeFirst()
            for (paso in pasos[actual].orEmpty()) {
                if (evitarEscaleras && paso.tramo.escaleras) continue
                val otro = if (hacia) paso.desde else paso.hasta
                if (vistos.add(otro)) cola.addLast(otro)
            }
        }
        return vistos
    }

    /** Ruta de menor longitud por tramos admitidos, no una certificación de accesibilidad. */
    fun calcular(origen: String, destino: String, evitarEscaleras: Boolean = false, cancelar: () -> Boolean = { false }): ResultadoRutaPeatonal {
        val inicio = porId[origen] ?: return ResultadoRutaPeatonal.ExtremoDesconocido
        val meta = porId[destino] ?: return ResultadoRutaPeatonal.ExtremoDesconocido
        if (cancelar()) return ResultadoRutaPeatonal.Cancelada
        if (origen == destino) return ResultadoRutaPeatonal.Encontrada(listOf(inicio), emptyList(), 0)
        val costos = mutableMapOf(origen to 0L)
        val previos = mutableMapOf<String, PasoPeatonal>()
        val cola = ColaRuta()
        fun estimar(id: String) = distanciaMm(porId.getValue(id), meta) * escala
        cola.agregar(EntradaRuta(origen, 0L, estimar(origen)))
        while (true) {
            if (cancelar()) return ResultadoRutaPeatonal.Cancelada
            val actual = cola.sacar() ?: return ResultadoRutaPeatonal.SinRuta
            if (costos[actual.id] != actual.g) continue // entrada obsoleta; permite reabrir nodos
            if (actual.id == destino) {
                val pasos = mutableListOf<PasoPeatonal>()
                var id = destino
                while (id != origen) {
                    val paso = previos.getValue(id)
                    pasos.add(paso); id = paso.desde
                }
                pasos.reverse()
                return ResultadoRutaPeatonal.Encontrada(listOf(inicio) + pasos.map { porId.getValue(it.hasta) }, pasos.toList(), actual.g)
            }
            for (paso in salidas.getValue(actual.id)) {
                if (evitarEscaleras && paso.tramo.escaleras) continue
                if (cancelar()) return ResultadoRutaPeatonal.Cancelada
                val nuevo = actual.g + paso.tramo.milimetros
                if (nuevo >= (costos[paso.hasta] ?: Long.MAX_VALUE)) continue
                costos[paso.hasta] = nuevo; previos[paso.hasta] = paso
                cola.agregar(EntradaRuta(paso.hasta, nuevo, nuevo + estimar(paso.hasta)))
            }
        }
    }
}

internal fun distanciaMm(a: NodoPeatonal, b: NodoPeatonal): Double {
    val rad = PI / 180.0
    val lat1 = a.latitud * rad; val lat2 = b.latitud * rad
    val h = sin((lat2 - lat1) / 2).pow(2) + cos(lat1) * cos(lat2) * sin((b.longitud - a.longitud) * rad / 2).pow(2)
    return 6_371_008_800.0 * 2 * asin(sqrt(h.coerceIn(0.0, 1.0)))
}

private data class EntradaRuta(val id: String, val g: Long, val f: Double)

/** Montículo binario portable, sin java.util ni dependencia Android. */
private class ColaRuta {
    private val datos = mutableListOf<EntradaRuta>()
    private fun menor(a: EntradaRuta, b: EntradaRuta) = compareValuesBy(a, b, { it.f }, { it.g }, { it.id }) < 0
    fun agregar(e: EntradaRuta) {
        datos.add(e)
        var i = datos.lastIndex
        while (i > 0) {
            val p = (i - 1) / 2
            if (!menor(datos[i], datos[p])) break
            val x = datos[p]; datos[p] = datos[i]; datos[i] = x; i = p
        }
    }
    fun sacar(): EntradaRuta? {
        if (datos.isEmpty()) return null
        val raiz = datos.first(); val ultimo = datos.removeAt(datos.lastIndex)
        if (datos.isEmpty()) return raiz
        datos[0] = ultimo
        var i = 0
        while (true) {
            val izq = i * 2 + 1
            if (izq >= datos.size) break
            val der = izq + 1
            val hijo = if (der < datos.size && menor(datos[der], datos[izq])) der else izq
            if (!menor(datos[hijo], datos[i])) break
            val x = datos[i]; datos[i] = datos[hijo]; datos[hijo] = x; i = hijo
        }
        return raiz
    }
}
