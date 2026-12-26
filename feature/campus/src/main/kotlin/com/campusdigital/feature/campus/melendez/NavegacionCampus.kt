package com.campusdigital.feature.campus.melendez

import kotlin.math.*

internal data class Acceso(val puerta: Entrada, val camino: Ruta)

internal fun Campus.accesos(
    fin: Int, preferirSenderos: Boolean = true, cancelar: () -> Boolean = { false },
): List<Acceso> = puertas.mapNotNull { puerta ->
    ruta(puerta.nodo, fin, preferirSenderos, cancelar)?.let { Acceso(puerta, it) }
}.sortedWith(compareBy<Acceso> { it.camino.costeMm }.thenBy { it.camino.metros }.thenBy { it.puerta.nombre })

internal fun Ruta.minutosAPie(): Int = (metros + 74) / 75

// El plano tiene Y positiva hacia el sur. El giro se aplica al terreno, no al texto.
internal fun giroCamino(puntos: List<Punto>): Float? {
    val inicio = puntos.firstOrNull() ?: return null
    val frente = puntos.firstOrNull { inicio.distancia(it) >= 16.0 }
        ?: puntos.lastOrNull { inicio.distancia(it) > .5 } ?: return null
    return -Math.toDegrees(atan2(frente.x - inicio.x, inicio.y - frente.y)).toFloat()
}

internal fun giroCorto(actual: Float, objetivo: Float): Float =
    actual + (((objetivo - actual) % 360f + 540f) % 360f - 180f)


/** Proyección sobre un tramo real. La distancia al sendero nunca se dibuja como camino. */
internal data class Ajuste(val tramo: Tramo, val punto: Punto)

internal fun Campus.ajustar(gps: Punto): Ajuste? {
    if (!dentro(gps)) return null
    var mejor: Ajuste? = null
    var minimo = 25.0 * 25.0
    for (t in tramos) {
        if (t.a in Campus.nodosEnRevision || t.b in Campus.nodosEnRevision) continue
        val a = puntos[t.a]
        val b = puntos[t.b]
        val dx = b.x - a.x
        val dy = b.y - a.y
        val largo2 = dx * dx + dy * dy
        if (largo2 == 0.0) continue
        val u = (((gps.x - a.x) * dx + (gps.y - a.y) * dy) / largo2).coerceIn(0.0, 1.0)
        val x = a.x + u * dx
        val y = a.y + u * dy
        val distancia2 = (gps.x - x).pow(2) + (gps.y - y).pow(2)
        if (distancia2 < minimo) {
            minimo = distancia2
            mejor = Ajuste(t, Punto(x, y))
        }
    }
    return mejor
}

// En este TSV los tramos son bidireccionales. Compara ambas salidas del segmento.
internal fun Campus.desdeSendero(
    inicio: Ajuste, fin: Int, preferir: Boolean, cancelar: () -> Boolean = { false },
): Ruta? {
    val t = inicio.tramo
    val factor = if (preferir && t.servicio) 1.8 else 1.0
    val opciones = listOf(t.a, t.b).mapNotNull { nodo ->
        val resto = ruta(nodo, fin, preferir, cancelar) ?: return@mapNotNull null
        val parcial = inicio.punto.distancia(puntos[nodo])
        if (parcial < .001) return@mapNotNull resto
        val puntosRuta = listOf(inicio.punto) + resto.puntos
        Ruta(puntosRuta, puntosRuta.zipWithNext { a,b -> a.distancia(b) }.sum().roundToInt(),
            t.servicio || resto.servicio, resto.costeMm + (parcial * factor * 1000).roundToLong())
    }
    return if (cancelar()) null else opciones.minByOrNull { it.costeMm }
}
