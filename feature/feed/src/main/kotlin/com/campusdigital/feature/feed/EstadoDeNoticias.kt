package com.campusdigital.feature.feed

import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.model.feed.AjustesDelFeed

/** Resultado de leer o sincronizar las entradas vigentes del feed. */
data class CargaDeNoticias(
    val entradas: List<EntradaFeed>,
    val desdeCache: Boolean,
)

/** Estado inmutable del módulo desplegable «Noticias de la U» (plan 9.6). */
data class EstadoNoticiasFeed(
    val desplegado: Boolean = false,
    val cargando: Boolean = false,
    val entradas: List<EntradaFeed> = emptyList(),
    val imagenesPorHash: Map<String, ByteArray> = emptyMap(),
    val desdeCache: Boolean = false,
    val mensajeAviso: String? = null,
    val ajustes: AjustesDelFeed = AjustesDelFeed(),
    val mostrandoAjustes: Boolean = false,
)
