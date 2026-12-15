package com.campusdigital.feature.feed

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.model.feed.AjustesDelFeed
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordina la caché offline, la actualización por red y los ajustes del feed (plan 9.6).
 */
class ControladorDeFeed(
    private val ambito: CoroutineScope,
    private val leerCache: suspend () -> CargaDeNoticias?,
    private val sincronizarRed: suspend () -> Resultado<CargaDeNoticias>,
    private val cargarImagen: suspend (ImagenFeed, Boolean) -> ByteArray?,
    private val esWifiActivo: () -> Boolean,
    private val ajustesRepo: RepositorioAjustesFeed,
) {
    private val _estado = MutableStateFlow(EstadoNoticiasFeed())
    val estado: StateFlow<EstadoNoticiasFeed> = _estado.asStateFlow()

    fun iniciar() {
        ambito.launch {
            val ajustes = ajustesRepo.obtener()
            val cache = leerCache()
            if (cache != null) {
                _estado.update {
                    it.copy(
                        entradas = cache.entradas,
                        desdeCache = true,
                        ajustes = ajustes,
                    )
                }
                cargarImagenes(cache.entradas, ajustes)
            } else {
                _estado.update { it.copy(ajustes = ajustes) }
            }
            actualizar()
        }
    }

    fun alternarDesplegado() {
        _estado.update { it.copy(desplegado = !it.desplegado) }
    }

    fun abrirAjustes(visible: Boolean) {
        _estado.update { it.copy(mostrandoAjustes = visible) }
    }

    fun guardarAjustes(nuevos: AjustesDelFeed) {
        ambito.launch {
            ajustesRepo.guardar(nuevos)
            _estado.update { it.copy(ajustes = nuevos, mostrandoAjustes = false) }
            cargarImagenes(_estado.value.entradas, nuevos)
        }
    }

    fun actualizar() {
        if (_estado.value.cargando) return
        ambito.launch {
            _estado.update { it.copy(cargando = true, mensajeAviso = null) }
            when (val res = sincronizarRed()) {
                is Resultado.Exito -> {
                    val carga = res.valor
                    _estado.update {
                        it.copy(
                            cargando = false,
                            entradas = carga.entradas,
                            desdeCache = carga.desdeCache,
                            mensajeAviso = null,
                        )
                    }
                    cargarImagenes(carga.entradas, _estado.value.ajustes)
                }
                is Resultado.Fallo -> {
                    val hayCache = _estado.value.entradas.isNotEmpty()
                    _estado.update {
                        it.copy(
                            cargando = false,
                            desdeCache = hayCache,
                            mensajeAviso =
                                if (hayCache) {
                                    "Sin conexión: mostrando noticias guardadas."
                                } else {
                                    res.error.mensaje
                                },
                        )
                    }
                }
            }
        }
    }

    private suspend fun cargarImagenes(
        entradas: List<EntradaFeed>,
        ajustes: AjustesDelFeed,
    ) {
        val permitirDescarga = !ajustes.imagenesSoloWifi || esWifiActivo()
        val mapa = _estado.value.imagenesPorHash.toMutableMap()
        entradas.mapNotNull { it.imagen }.forEach { img ->
            if (img.sha256 !in mapa) {
                val bytes = cargarImagen(img, permitirDescarga)
                if (bytes != null) mapa[img.sha256] = bytes
            }
        }
        _estado.update { it.copy(imagenesPorHash = mapa) }
    }
}
