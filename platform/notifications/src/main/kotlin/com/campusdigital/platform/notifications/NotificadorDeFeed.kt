package com.campusdigital.platform.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed
import com.campusdigital.core.model.feed.AjustesDelFeed

/**
 * Publica avisos locales del feed en tres canales separados sin saltar el modo
 * «No molestar» (plan 8.10 y 9.5).
 */
class NotificadorDeFeed(
    private val contexto: Context,
) {
    private val administrador = requireNotNull(contexto.getSystemService(NotificationManager::class.java))

    /** Registra los tres canales (`noticia`, `notificación` y `alerta`). */
    fun crearCanales() {
        val canales =
            listOf(
                NotificationChannel(
                    FiltroDeNotificacionesFeed.CANAL_NOTICIAS,
                    "Noticias del campus",
                    FiltroDeNotificacionesFeed.importanciaDeCanal(TipoEntradaFeed.NOTICIA),
                ),
                NotificationChannel(
                    FiltroDeNotificacionesFeed.CANAL_NOTIFICACIONES,
                    "Notificaciones académicas",
                    FiltroDeNotificacionesFeed.importanciaDeCanal(TipoEntradaFeed.NOTIFICACION),
                ),
                NotificationChannel(
                    FiltroDeNotificacionesFeed.CANAL_ALERTAS,
                    "Alertas del campus",
                    FiltroDeNotificacionesFeed.importanciaDeCanal(TipoEntradaFeed.ALERTA),
                ),
            )
        administrador.createNotificationChannels(canales)
    }

    /**
     * Filtra y publica las entradas nuevas permitidas, devolviendo los IDs que
     * efectivamente se notificaron (o se consideraron vistos).
     */
    fun notificarNuevas(
        nuevas: List<EntradaFeed>,
        yaNotificadas: Set<String>,
        ajustes: AjustesDelFeed,
        ahoraEpochSeg: Long,
        abrirApp: Intent,
    ): List<String> {
        val candidatas =
            FiltroDeNotificacionesFeed.filtrarEntradasANotificar(
                nuevas = nuevas,
                yaNotificadas = yaNotificadas,
                ajustes = ajustes,
                ahoraEpochSeg = ahoraEpochSeg,
            )
        if (candidatas.isEmpty() || !puedePublicar()) return emptyList()

        crearCanales()
        val pendiente =
            PendingIntent.getActivity(
                contexto,
                CODIGO_ABRIR_APP,
                abrirApp,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        val notificadas = mutableListOf<String>()
        candidatas.forEach { entrada ->
            val canal = FiltroDeNotificacionesFeed.canalPara(entrada.tipo)
            val constructor = Notification.Builder(contexto, canal)
            constructor.setSmallIcon(android.R.drawable.ic_dialog_info)
            constructor.setContentTitle(entrada.titulo)
            constructor.setContentText(entrada.resumen)
            constructor.setVisibility(Notification.VISIBILITY_PUBLIC)
            constructor.setContentIntent(pendiente)
            constructor.setAutoCancel(true)
            administrador.notify(entrada.id, ID_NOTIFICACION_FEED, constructor.build())
            notificadas += entrada.id
        }
        return notificadas
    }

    private fun puedePublicar(): Boolean {
        if (!administrador.areNotificationsEnabled()) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private companion object {
        const val CODIGO_ABRIR_APP = 200
        const val ID_NOTIFICACION_FEED = 201
    }
}
