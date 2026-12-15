package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.TipoContenidoMemoria
import com.campusdigital.core.model.memoria.*

/** Parámetros internos; no se interpolan en rutas ni se leen enlaces externos. */
data class SeleccionAtlas(val consulta: String = "", val territorio: TerritorioMemoria? = null, val acontecimiento: IdMemoria? = null) {
    init { require(consulta.length <= 256) }
}

fun nombreTerritorioMemoria(territorio: TerritorioMemoria): String = when (territorio) {
    TerritorioMemoria.CALI_UNIVALLE -> "Cali y Univalle"
    TerritorioMemoria.COLOMBIA -> "Colombia"
    TerritorioMemoria.AMERICA_LATINA -> "América Latina"
}

/** El progreso nunca autoriza contenido: solo se cruzan IDs con el catálogo público vigente. */
fun ultimoAcontecimientoMemoria(publicos: List<AcontecimientoMemoria>, progreso: ProgresoMemoria?): AcontecimientoMemoria? {
    val porId = publicos.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    return progreso?.exploraciones.orEmpty().asSequence()
        .filter { it.contenido.tipo == TipoContenidoMemoria.ACONTECIMIENTO && it.contenido.id in porId }
        .sortedWith(compareByDescending<com.campusdigital.core.domain.memoria.ExploracionMemoria> { it.ultima }.thenBy { it.contenido.id.valor })
        .firstOrNull()?.let { porId[it.contenido.id] }
}

fun conteosTerritoriosMemoria(publicos: List<AcontecimientoMemoria>): Map<TerritorioMemoria, Int> =
    TerritorioMemoria.entries.associateWith { territorio -> publicos.count { it.territorio == territorio && it.revision.estado == EstadoEditorial.APROBADO } }
