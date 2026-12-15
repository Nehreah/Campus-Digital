package com.campusdigital.feature.campus

import com.campusdigital.core.domain.campus.GrafoPeatonal
import com.campusdigital.core.domain.campus.NodoPeatonal
import kotlin.math.*

/** Accesos revisados: nunca se infiere la conexión de un edificio al grafo. */
data class AccesoRutaCampus(val id: String, val codigo: String?, val nombre: String, val nodo: NodoPeatonal, val fuente: String)

fun leerAccesosRutaCampus(texto: String, shaGrafo: String, grafo: GrafoPeatonal,
                          limites: ArchivoMapaCampus.Cabecera): List<AccesoRutaCampus> {
    require(shaGrafo.matches(Regex("[a-f0-9]{64}")))
    val lineas = texto.lineSequence().filter { it.isNotBlank() }.toList()
    require(lineas.firstOrNull() == "grafo_sha256\t$shaGrafo")
    require(lineas.getOrNull(1) == "id\ttipo\tcodigo\tnombre\tnodo\tfuente")
    require(lineas.size in 3..5002)
    val ids = mutableSetOf<String>()
    return lineas.drop(2).map { linea ->
        val c = linea.split('\t'); require(c.size == 6)
        require(c[0].matches(Regex("[a-zA-Z0-9_-]{1,80}")) && ids.add(c[0]))
        require(c[1] in setOf("entrada", "edificio"))
        require(if (c[1] == "entrada") c[2].isEmpty() else c[2].isNotBlank() && c[2].length <= 80)
        require(c[3].isNotBlank() && c[3].length <= 200 && c[5].isNotBlank() && c[5].length <= 1000)
        val nodo = requireNotNull(grafo.nodo(c[4]))
        require(nodo.latitud in limites.sur..limites.norte && nodo.longitud in limites.oeste..limites.este)
        AccesoRutaCampus(c[0], c[2].ifBlank { null }, c[3], nodo, c[5])
    }
}

/** Sugiere una entrada revisada por distancia geodésica, no una ruta desde fuera. */
fun entradaCercanaCampus(accesos: List<AccesoRutaCampus>, lat: Double, lon: Double): AccesoRutaCampus? {
    if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
    fun distancia(n: NodoPeatonal): Double {
        val r = PI / 180
        val h = sin((n.latitud-lat)*r/2).pow(2) + cos(lat*r)*cos(n.latitud*r)*sin((n.longitud-lon)*r/2).pow(2)
        return asin(sqrt(h.coerceIn(0.0,1.0)))
    }
    return accesos.filter { it.codigo == null }.minWithOrNull(compareBy({ distancia(it.nodo) }, { it.id }))
}

fun rutaDentroMapa(nodos: List<NodoPeatonal>, limites: ArchivoMapaCampus.Cabecera): Boolean =
    nodos.isNotEmpty() && nodos.all { it.latitud in limites.sur..limites.norte && it.longitud in limites.oeste..limites.este }
