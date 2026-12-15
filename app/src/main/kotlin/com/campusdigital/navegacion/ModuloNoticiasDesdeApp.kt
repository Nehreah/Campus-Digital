package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.datos.FeedApp
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.feed.CargaDeNoticias
import com.campusdigital.feature.feed.ControladorDeFeed
import com.campusdigital.feature.feed.ModuloNoticiasFeed
import com.campusdigital.core.data.feed.ResultadoSincronizacionFeed
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Conecta [ModuloNoticiasFeed] con el grafo de dependencias de `:app` (plan 9.6). */
@Composable
internal fun ModuloNoticiasDesdeApp(componente: ComponenteApp) {
    val ambito = rememberCoroutineScope()
    val contexto = componente.contextoApp
    val sincronizador = componente.sincronizadorFeed
    val controlador =
        remember(componente) {
            ControladorDeFeed(
                ambito = ambito,
                leerCache = {
                    val ahora = System.currentTimeMillis() / 1_000L
                    withContext(Dispatchers.IO) {
                        sincronizador.leerSoloCache(ahora)?.let {
                            it.aCargaNoticias()
                        }
                    }
                },
                sincronizarRed = {
                    val ahora = System.currentTimeMillis() / 1_000L
                    when (val res = sincronizador.sincronizar(ahora)) {
                        is Resultado.Fallo -> res
                        is Resultado.Exito ->
                            Resultado.Exito(
                                res.valor.aCargaNoticias(),
                            )
                    }
                },
                cargarImagen = { imagen, permitir ->
                    withContext(Dispatchers.IO) {
                        when (val res = sincronizador.obtenerImagen(imagen, permitir)) {
                            is Resultado.Exito -> res.valor
                            is Resultado.Fallo -> null
                        }
                    }
                },
                esWifiActivo = { FeedApp.esWifiActivo(contexto) },
                ajustesRepo = componente.ajustesFeed,
                actualizacionDisponible = sincronizador.actualizacionDisponible,
            )
        }

    LaunchedEffect(controlador) {
        controlador.iniciar()
    }

    val estado by controlador.estado.collectAsState()
    // Se actualiza la presentación temporal incluso si la pantalla queda abierta sin internet.
    LaunchedEffect(controlador) {
        while (true) { controlador.refrescarVigenciaLocal(); delay(30_000L) }
    }
    ModuloNoticiasFeed(
        estado = estado,
        alAlternarDesplegado = controlador::alternarDesplegado,
        alActualizar = controlador::actualizar,
        alAbrirAjustes = controlador::abrirAjustes,
        alGuardarAjustes = controlador::guardarAjustes,
    )
}

private fun ResultadoSincronizacionFeed.aCargaNoticias(): CargaDeNoticias {
    val idsVigentes = vigentes.mapTo(hashSetOf()) { it.id }
    return CargaDeNoticias(vigentes, desdeCache, feed.entradas.filterNot { it.id in idsVigentes },
        feed.expiraEpochSeg, recuperado, actualizadoEpochSeg)
}
