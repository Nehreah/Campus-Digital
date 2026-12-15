package com.campusdigital.feature.campus

import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.CategoriaCampus
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan
import kotlin.math.cos

/** Datos puros: no estima coordenadas ausentes ni resuelve discrepancias del inventario. */
data class PuntoCampus(val edificio: EdificioCampus, val latitud: Double, val longitud: Double,
                       val categoriaActiva: CategoriaCampus? = null) {
    val icono: String get() = if (edificio.esProyectadoOPendiente()) "proyectado" else
        (categoriaActiva ?: edificio.categorias.firstOrNull())?.clave ?: "general"
}

data class GrupoCampus(val id: String, val puntos: List<PuntoCampus>) {
    val latitud: Double get() = puntos.map { it.latitud }.average()
    val longitud: Double get() = puntos.map { it.longitud }.average()
    val icono: String get() = if (puntos.size == 1) puntos.single().icono else "grupo-${puntos.size.coerceAtMost(100)}"
}

fun puntosCampus(edificios: List<EdificioCampus>, limites: ArchivoMapaCampus.Cabecera,
                 filtros: FiltrosCampus = FiltrosCampus()): List<PuntoCampus> =
    filtros.aplicar(edificios.groupBy { it.codigo }.values.mapNotNull { it.singleOrNull() }).mapNotNull { edificio ->
        val ubicacion = edificio.ubicacion ?: return@mapNotNull null
        if (ubicacion.latitud !in limites.sur..limites.norte || ubicacion.longitud !in limites.oeste..limites.este) null
        else PuntoCampus(edificio, ubicacion.latitud, ubicacion.longitud, filtros.categoria)
    }

/** Cuadrícula Web Mercator anclada al mundo, independiente del orden o desplazamiento de cámara.
 * Una celda de 64 px agrupa a zoom entero; a zoom máximo se conservan los solapamientos
 * seleccionables en el resumen. No es un algoritmo de distancia ni una ruta peatonal.
 */
fun agruparCampus(puntos: List<PuntoCampus>, zoom: Double): List<GrupoCampus> {
    val escala = 512.0 * 2.0.pow(floor(if (zoom.isFinite()) zoom.coerceIn(0.0, 22.0) else 0.0)) / 64.0
    fun celda(p: PuntoCampus): Pair<Long, Long> {
        val rad = p.latitud.coerceIn(-85.05112878, 85.05112878) * PI / 180
        return floor((p.longitud + 180) / 360 * escala).toLong() to
            floor((1 - ln(tan(rad) + 1 / cos(rad)) / PI) / 2 * escala).toLong()
    }
    return puntos.groupBy(::celda).entries.sortedWith(compareBy({ it.key.first }, { it.key.second })).map { (c, ps) ->
        GrupoCampus("${c.first}:${c.second}", ps.sortedBy { it.edificio.codigo })
    }
}

/** Cobertura del plano de puntos: envolvente de coordenadas catalogadas, no perímetro oficial.
 * No se dibujan vías, rutas ni edificios inferidos.
 */
fun limitesPlanoCampus(edificios: List<EdificioCampus>): ArchivoMapaCampus.Cabecera? {
    val ubicaciones = edificios.groupBy { it.codigo }.values.mapNotNull { it.singleOrNull() }
        .filterNot { it.esProyectadoOPendiente() }.mapNotNull { it.ubicacion }
        .filter { it.latitud in 3.2..3.6 && it.longitud in -76.7..-76.4 }
    if (ubicaciones.size < 2) return null
    val margen = 0.0015 // margen de visualización, no límite de propiedad
    val oeste = ubicaciones.minOf { it.longitud } - margen
    val sur = ubicaciones.minOf { it.latitud } - margen
    val este = ubicaciones.maxOf { it.longitud } + margen
    val norte = ubicaciones.maxOf { it.latitud } + margen
    if (este - oeste > 0.08 || norte - sur > 0.08) return null
    return ArchivoMapaCampus.Cabecera(oeste, sur, este, norte, 14, 20, 0L, 0, 1)
}
