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

data class AccesoCercanoCampus(val acceso: AccesoRutaCampus, val metros: Double)

/** Candidato por distancia directa; no une GPS con el grafo ni certifica transitabilidad. */
fun accesoCercanoCampus(accesos: List<AccesoRutaCampus>, posicion: PosicionCampusLocal): AccesoCercanoCampus? {
    if (posicion.latitud !in -90.0..90.0 || posicion.longitud !in -180.0..180.0 ||
        !posicion.precisionMetros.isFinite() || posicion.precisionMetros !in 0.01f..50f) return null
    return accesoPorCoordenadas(accesos, posicion.longitud, posicion.latitud)
}

private fun accesoPorCoordenadas(accesos: List<AccesoRutaCampus>, longitud: Double, latitud: Double): AccesoCercanoCampus? {
    val r = PI / 180
    return accesos.map { acceso ->
        val n = acceso.nodo
        val h = sin((n.latitud-latitud)*r/2).pow(2) +
            cos(latitud*r)*cos(n.latitud*r)*sin((n.longitud-longitud)*r/2).pow(2)
        AccesoCercanoCampus(acceso, 6371008.8 * 2 * asin(sqrt(h.coerceIn(0.0,1.0))))
    }.minWithOrNull(compareBy({ it.metros }, { it.acceso.id }))?.takeIf { it.metros <= 100.0 }
}

/** Punto del grafo próximo a una lectura fiable; sigue requiriendo confirmación del usuario.
 * No se construye un tramo desde la posición GPS ni se infiere una entrada a un edificio.
 */
fun puntoSenderoCercanoCampus(grafo: GrafoPeatonal, posicion: PosicionCampusLocal, permitidos: Set<String>? = null): AccesoCercanoCampus? {
    if (posicion.precisionMetros !in 0.01f..25f) return null
    val conectados = grafo.tramosDisponibles().flatMap { listOf(it.desde,it.hasta) }.toSet()
    val puntos = grafo.nodosDisponibles().filter { it.id in conectados && (permitidos == null || it.id in permitidos) }.map { n ->
        AccesoRutaCampus("sendero-${n.id}", null, "Punto de partida", n, "Nodo OSM de la red peatonal; no es una entrada")
    }
    return accesoCercanoCampus(puntos, posicion)?.takeIf { it.metros <= 25.0 }
}

/** Selección aproximada a un edificio catalogado, nunca un acceso autorizado. */
fun puntoSenderoCercaEdificioCampus(grafo: GrafoPeatonal, longitud: Double, latitud: Double, permitidos: Set<String>? = null): AccesoCercanoCampus? {
    if (longitud !in -180.0..180.0 || latitud !in -90.0..90.0) return null
    val conectados = grafo.tramosDisponibles().flatMap { listOf(it.desde,it.hasta) }.toSet()
    val puntos = grafo.nodosDisponibles().filter { it.id in conectados && (permitidos == null || it.id in permitidos) }.map { n ->
        AccesoRutaCampus("sendero-${n.id}", null, "Sendero próximo al edificio", n, "Cercanía geométrica; no es una entrada")
    }
    return accesoPorCoordenadas(puntos,longitud,latitud)?.takeIf { it.metros <= 35.0 }
}
