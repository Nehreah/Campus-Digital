package com.campusdigital.feature.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.ZonaCampus

/** La discrepancia entre inventario y carpetas no se resuelve por inferencia. */
fun EdificioCampus.esProyectadoOPendiente(): Boolean =
    estado == EstadoEdificio.PROYECTADO || estadoSegunCarpetas == EstadoEdificio.PROYECTADO

data class FiltrosCampus(
    val zona: ZonaCampus? = null,
    val categoria: CategoriaCampus? = null,
    val ocultarProyectados: Boolean = true,
    val soloProyectados: Boolean = false,
) {
    fun aplicar(edificios: List<EdificioCampus>): List<EdificioCampus> =
        edificios.filter { edificio ->
            (zona == null || edificio.zona == zona) &&
                (categoria == null || categoria in edificio.categorias) &&
                (!ocultarProyectados || !edificio.esProyectadoOPendiente()) &&
                (!soloProyectados || edificio.esProyectadoOPendiente())
        }.sortedWith(compareBy({ it.zona.clave }, { it.numero }, { it.codigo }))
}

/** Prioriza el código canónico; una nomenclatura anterior ambigua no selecciona un edificio al azar. */
fun resolverEdificioCampus(edificios: List<EdificioCampus>, codigo: String?): EdificioCampus? {
    val clave = codigo?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return edificios.singleOrNull { it.codigo.equals(clave, ignoreCase = true) }
        ?: edificios.singleOrNull { it.nomenclaturaPrevia?.trim().equals(clave, ignoreCase = true) }
}

sealed interface EstadoCatalogoCampus {
    data object Cargando : EstadoCatalogoCampus

    data object NoDisponible : EstadoCatalogoCampus

    data object Error : EstadoCatalogoCampus

    data class Listo(val edificios: List<EdificioCampus>) : EstadoCatalogoCampus
}
