package com.campusdigital.feature.campus

import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.CategoriaCampus
/** Datos puros: no estima coordenadas ausentes ni resuelve discrepancias del inventario. */
data class PuntoCampus(val edificio: EdificioCampus, val latitud: Double, val longitud: Double,
                       val categoriaActiva: CategoriaCampus? = null) {
    val icono: String get() = if (edificio.esProyectadoOPendiente()) "proyectado" else
        (categoriaActiva ?: edificio.categorias.firstOrNull())?.clave ?: "general"
}

fun puntosCampus(edificios: List<EdificioCampus>, limites: LimitesCampus,
                 filtros: FiltrosCampus = FiltrosCampus()): List<PuntoCampus> =
    filtros.aplicar(edificios.groupBy { it.codigo }.values.mapNotNull { it.singleOrNull() }).mapNotNull { edificio ->
        val ubicacion = edificio.ubicacion ?: return@mapNotNull null
        if (ubicacion.latitud !in limites.sur..limites.norte || ubicacion.longitud !in limites.oeste..limites.este) null
        else PuntoCampus(edificio, ubicacion.latitud, ubicacion.longitud, filtros.categoria)
    }

/** Cobertura del plano de puntos: envolvente de coordenadas catalogadas, no perímetro oficial.
 * No se dibujan vías, rutas ni edificios inferidos.
 */
fun limitesPlanoCampus(edificios: List<EdificioCampus>): LimitesCampus? {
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
    return LimitesCampus(oeste, sur, este, norte)
}
