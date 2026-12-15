package com.campusdigital.platform.notifications

import android.app.NotificationManager
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.NivelEntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed
import com.campusdigital.core.model.feed.AjustesDelFeed
import kotlin.test.Test
import kotlin.test.assertEquals

class FiltroDeNotificacionesFeedTest {
    private val ahora = 1_797_163_200L

    @Test
    fun `notifica solo entradas nuevas, vigentes y habilitadas por tipo`() {
        val nuevas =
            listOf(
                entrada("n1", TipoEntradaFeed.NOTICIA, vence = ahora + 3600),
                entrada("n2", TipoEntradaFeed.NOTIFICACION, vence = ahora + 3600),
                entrada("a1", TipoEntradaFeed.ALERTA, vence = ahora + 3600),
                entrada("vencida", TipoEntradaFeed.ALERTA, vence = ahora - 10),
                entrada("repetida", TipoEntradaFeed.ALERTA, vence = ahora + 3600),
            )
        val ajustes =
            AjustesDelFeed(
                notificarNoticias = false,
                notificarNotificaciones = true,
                notificarAlertas = true,
            )

        val filtradas =
            FiltroDeNotificacionesFeed.filtrarEntradasANotificar(
                nuevas = nuevas,
                yaNotificadas = setOf("repetida"),
                ajustes = ajustes,
                ahoraEpochSeg = ahora,
            )

        assertEquals(listOf("n2", "a1"), filtradas.map { it.id })
    }

    @Test
    fun `asigna tres canales distintos e importancia segun tipo y nivel`() {
        assertEquals(
            FiltroDeNotificacionesFeed.CANAL_NOTICIAS,
            FiltroDeNotificacionesFeed.canalPara(TipoEntradaFeed.NOTICIA),
        )
        assertEquals(
            FiltroDeNotificacionesFeed.CANAL_NOTIFICACIONES,
            FiltroDeNotificacionesFeed.canalPara(TipoEntradaFeed.NOTIFICACION),
        )
        assertEquals(
            FiltroDeNotificacionesFeed.CANAL_ALERTAS,
            FiltroDeNotificacionesFeed.canalPara(TipoEntradaFeed.ALERTA),
        )
        assertEquals(
            NotificationManager.IMPORTANCE_HIGH,
            FiltroDeNotificacionesFeed.prioridadDeEntrada(NivelEntradaFeed.CRITICO),
        )
        assertEquals(
            NotificationManager.IMPORTANCE_LOW,
            FiltroDeNotificacionesFeed.prioridadDeEntrada(NivelEntradaFeed.INFORMATIVO),
        )
    }

    private fun entrada(
        id: String,
        tipo: TipoEntradaFeed,
        vence: Long?,
    ): EntradaFeed =
        EntradaFeed(
            id = id,
            tipo = tipo,
            nivel = NivelEntradaFeed.IMPORTANTE,
            titulo = "Título $id",
            resumen = "Resumen $id",
            publicadoEpochSeg = ahora - 60,
            venceEpochSeg = vence,
        )
}
