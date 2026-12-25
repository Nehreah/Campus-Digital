package com.campusdigital.feature.feed

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.model.feed.AjustesDelFeed
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
    private val actualizacionDisponible: Boolean = true,
    private val ahoraEpochSeg: () -> Long = { System.currentTimeMillis()/1000L },
) {
    private val _estado = MutableStateFlow(EstadoNoticiasFeed(actualizacionDisponible = actualizacionDisponible))
    private val operaciones = Mutex()
    val estado: StateFlow<EstadoNoticiasFeed> = _estado.asStateFlow()

    fun iniciar() {
        ambito.launch {
            operaciones.withLock {
                try {
                    val ajustes = ajustesRepo.obtener()
                    _estado.update { it.copy(ajustes = ajustes) }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { _estado.update { it.copy(mensajeAviso = "No se pudieron leer los ajustes locales.") } }
                try {
                    val cache = leerCache()
                    if (cache != null) {
                        aplicar(cache)
                        // La primera consulta nunca necesita red, ni siquiera para imágenes.
                        cargarImagenes(permitirRed = false)
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { _estado.update { it.copy(mensajeAviso = "No se pudo leer la copia local.") } }
            }
            if (actualizacionDisponible) actualizar()
        }
    }

    private fun aplicar(carga: CargaDeNoticias) {
        val hashes = (carga.entradas + carga.archivadas).mapNotNull { it.imagen?.sha256 }.toSet()
        _estado.update { it.copy(
            entradas = carga.entradas, archivadas = carga.archivadas, desdeCache = carga.desdeCache,
            recuperado = carga.recuperado, expiraEpochSeg = carga.expiraEpochSeg,
            actualizadoEpochSeg = carga.actualizadoEpochSeg, copiaDisponible = true,
            imagenesPorHash = it.imagenesPorHash.filterKeys { h -> h in hashes }
        ) }
        refrescarVigenciaLocal()
    }

    fun refrescarVigenciaLocal() {
        val ahora = ahoraEpochSeg()
        _estado.update { e ->
            val todoVencido = e.recuperado || e.expiraEpochSeg?.let { ahora >= it } == true
            val caducadas = e.entradas.filter { todoVencido || it.venceEpochSeg?.let { vence -> ahora >= vence } == true }
            if (caducadas.isEmpty()) e else e.copy(
                entradas = e.entradas.filterNot { it in caducadas },
                archivadas = (e.archivadas + caducadas).distinctBy { it.id }
            )
        }
    }

    fun alternarDesplegado() {
        refrescarVigenciaLocal()
        _estado.update { it.copy(desplegado = !it.desplegado) }
    }

    fun abrirAjustes(visible: Boolean) {
        _estado.update { it.copy(mostrandoAjustes = visible) }
    }

    fun guardarAjustes(nuevos: AjustesDelFeed) {
        ambito.launch {
            operaciones.withLock {
                try {
                    ajustesRepo.guardar(nuevos)
                    _estado.update { it.copy(ajustes = nuevos, mostrandoAjustes = false, mensajeAviso = null) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _estado.update { it.copy(mensajeAviso = "No se pudieron guardar los ajustes.") }
                    return@withLock
                }
                try {
                    cargarImagenes(permitirRed = actualizacionDisponible)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _estado.update { it.copy(mensajeAviso = "Ajustes guardados, pero no se pudieron cargar las imágenes.") }
                }
            }
        }
    }

    fun actualizar() {
        refrescarVigenciaLocal()
        if (!actualizacionDisponible || _estado.value.cargando) return
        _estado.update { it.copy(cargando = true, mensajeAviso = null) }
        ambito.launch {
            operaciones.withLock {
                try {
                    val res = sincronizarRed()
                    when (res) {
                        is Resultado.Exito -> aplicar(res.valor)
                        is Resultado.Fallo -> _estado.update { e ->
                            e.copy(desdeCache = e.copiaDisponible,
                                mensajeAviso = if (e.copiaDisponible) "No se pudo actualizar: mostrando noticias guardadas." else res.error.mensaje)
                        }
                    }
                    refrescarVigenciaLocal()
                    cargarImagenes(permitirRed = res is Resultado.Exito)
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) {
                    _estado.update { it.copy(mensajeAviso = "No se pudo actualizar. Se conserva la copia local disponible.") }
                } finally { _estado.update { it.copy(cargando = false) } }
            }
        }
    }

    private suspend fun cargarImagenes(permitirRed: Boolean) {
        val estado = _estado.value
        val permitirDescarga = permitirRed && actualizacionDisponible && (!estado.ajustes.imagenesSoloWifi || esWifiActivo())
        val activas = estado.entradas.mapNotNull { it.imagen?.sha256 }.toSet()
        val imagenes = (estado.entradas + estado.archivadas).mapNotNull { it.imagen }.distinctBy { it.sha256 }
        val mapa = estado.imagenesPorHash.filterKeys { h -> imagenes.any { it.sha256 == h } }.toMutableMap()
        var bytesTotales = mapa.values.sumOf { it.size.toLong() }
        for (img in imagenes) {
            if (img.sha256 in mapa || bytesTotales + img.bytes > MAX_IMAGENES_MEMORIA) continue
            val bytes = cargarImagen(img, permitirDescarga && img.sha256 in activas)
            if (bytes != null && bytesTotales + bytes.size <= MAX_IMAGENES_MEMORIA) {
                mapa[img.sha256] = bytes
                bytesTotales += bytes.size
            }
        }
        _estado.update { it.copy(imagenesPorHash = mapa) }
    }

    companion object { private const val MAX_IMAGENES_MEMORIA = 12L * 1024 * 1024 }
}
