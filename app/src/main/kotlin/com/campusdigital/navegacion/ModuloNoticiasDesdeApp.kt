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
                    sincronizador.leerSoloCache(ahora)?.let {
                        CargaDeNoticias(entradas = it.vigentes, desdeCache = true)
                    }
                },
                sincronizarRed = {
                    val ahora = System.currentTimeMillis() / 1_000L
                    when (val res = sincronizador.sincronizar(ahora)) {
                        is Resultado.Fallo -> res
                        is Resultado.Exito ->
                            Resultado.Exito(
                                CargaDeNoticias(
                                    entradas = res.valor.vigentes,
                                    desdeCache = res.valor.desdeCache,
                                ),
                            )
                    }
                },
                cargarImagen = { imagen, permitir ->
                    when (val res = sincronizador.obtenerImagen(imagen, permitir)) {
                        is Resultado.Exito -> res.valor
                        is Resultado.Fallo -> null
                    }
                },
                esWifiActivo = { FeedApp.esWifiActivo(contexto) },
                ajustesRepo = componente.ajustesFeed,
            )
        }

    LaunchedEffect(controlador) {
        controlador.iniciar()
    }

    val estado by controlador.estado.collectAsState()
    ModuloNoticiasFeed(
        estado = estado,
        alAlternarDesplegado = controlador::alternarDesplegado,
        alActualizar = controlador::actualizar,
        alAbrirAjustes = controlador::abrirAjustes,
        alGuardarAjustes = controlador::guardarAjustes,
    )
}
