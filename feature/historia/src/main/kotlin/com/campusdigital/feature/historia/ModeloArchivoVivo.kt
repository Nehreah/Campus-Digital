package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*

/** Un catálogo ausente no impide consultar las lecturas generales ni el progreso privado. */
fun piezasDisponiblesArchivo(catalogo: CatalogoMemoria?): List<PiezaArchivoVivo> {
    val eventos = catalogo?.takeIf { it.versionEsquema == 1 }?.let { cat ->
        cat.acontecimientos.groupBy { it.id }.values.mapNotNull { grupo ->
            val evento = grupo.singleOrNull() ?: return@mapNotNull null
            cat.detalle(evento.id)?.let { PiezaArchivoVivo(ClaveContenidoMemoria(evento.id, TipoContenidoMemoria.ACONTECIMIENTO), evento.titulo, evento.fecha.etiqueta) }
        }
    }.orEmpty()
    return eventos + capitulosLecturaMemoria.map { cap ->
        PiezaArchivoVivo(ClaveContenidoMemoria(cap.id, TipoContenidoMemoria.LECTURA), cap.titulo, "Lectura crítica")
    }
}
