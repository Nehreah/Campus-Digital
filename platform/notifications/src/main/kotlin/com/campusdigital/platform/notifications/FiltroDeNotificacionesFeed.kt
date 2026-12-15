package com.campusdigital.platform.notifications

import android.app.NotificationManager
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.NivelEntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed
import com.campusdigital.core.model.feed.AjustesDelFeed

/**
 * Reglas puras para decidir qué entradas nuevas del feed se notifican y por qué
 * canal (plan 8.10 y 9.5).
 */
object FiltroDeNotificacionesFeed {
    const val CANAL_NOTICIAS = "feed_noticias"
    const val CANAL_NOTIFICACIONES = "feed_notificaciones"
    const val CANAL_ALERTAS = "feed_alertas"

    /**
     * Conserva solo entradas nuevas, vigentes y habilitadas por el usuario.
     */
    fun filtrarEntradasANotificar(
        nuevas: List<EntradaFeed>,
        yaNotificadas: Set<String>,
        ajustes: AjustesDelFeed,
        ahoraEpochSeg: Long,
    ): List<EntradaFeed> =
        nuevas.filter { entrada ->
            val vence = entrada.venceEpochSeg
            val vigente = vence == null || ahoraEpochSeg < vence
            val esNueva = entrada.id !in yaNotificadas
            vigente && esNueva && permiteTipo(ajustes, entrada.tipo)
        }

    fun permiteTipo(
        ajustes: AjustesDelFeed,
        tipo: TipoEntradaFeed,
    ): Boolean =
        when (tipo) {
            TipoEntradaFeed.NOTICIA -> ajustes.notificarNoticias
            TipoEntradaFeed.NOTIFICACION -> ajustes.notificarNotificaciones
            TipoEntradaFeed.ALERTA -> ajustes.notificarAlertas
        }

    fun canalPara(tipo: TipoEntradaFeed): String =
        when (tipo) {
            TipoEntradaFeed.NOTICIA -> CANAL_NOTICIAS
            TipoEntradaFeed.NOTIFICACION -> CANAL_NOTIFICACIONES
            TipoEntradaFeed.ALERTA -> CANAL_ALERTAS
        }

    fun importanciaDeCanal(tipo: TipoEntradaFeed): Int =
        when (tipo) {
            TipoEntradaFeed.NOTICIA -> NotificationManager.IMPORTANCE_LOW
            TipoEntradaFeed.NOTIFICACION -> NotificationManager.IMPORTANCE_DEFAULT
            TipoEntradaFeed.ALERTA -> NotificationManager.IMPORTANCE_HIGH
        }

    fun prioridadDeEntrada(nivel: NivelEntradaFeed): Int =
        when (nivel) {
            NivelEntradaFeed.INFORMATIVO -> NotificationManager.IMPORTANCE_LOW
            NivelEntradaFeed.IMPORTANTE -> NotificationManager.IMPORTANCE_DEFAULT
            NivelEntradaFeed.CRITICO -> NotificationManager.IMPORTANCE_HIGH
        }
}
