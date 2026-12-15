package com.campusdigital.datos

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.campusdigital.MainActivity
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.OrigenDeFeed
import com.campusdigital.core.data.feed.SincronizadorDeFeed
import com.campusdigital.core.data.horario.CacheArchivosHorario
import com.campusdigital.core.data.horario.SincronizadorDeHorario
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import com.campusdigital.core.network.feed.ClienteHttpFeed
import com.campusdigital.platform.notifications.NotificadorDeFeed
import java.io.File

/**
 * Configura el sincronizador del feed firmado, sus claves de respaldo y la
 * comprobación de red Wi-Fi (plan 9.4, 9.5 y 9.6).
 */
internal object FeedApp {
    fun crearSincronizador(contexto: Context): SincronizadorDeFeed {
        val config = ConfiguracionRemotaLocal.leer(contexto, "noticias/configuracion_remota.json")
        val cache = CacheArchivosFeed(File(contexto.filesDir, "feed_cache"))
        return SincronizadorDeFeed(
            fuente = ClienteHttpFeed(),
            cache = cache,
            claves = config.claves,
            origenes = config.origenes.map(::OrigenDeFeed),
        )
    }

    fun crearSincronizadorHorario(
        contexto: Context,
        lector: LectorDeHorarioAssets,
    ): SincronizadorDeHorario {
        val configuracion=ConfiguracionHorarios.leer(contexto)
        return SincronizadorDeHorario(
            fuente = ClienteHttpFeed(),
            cache = CacheArchivosHorario(File(contexto.filesDir, "horarios_cache")),
            claves = configuracion.claves,
            origenes = configuracion.origenes,
            leerRespaldoApk = lector::leer,
            leerPaqueteApk = lector::leerPaquete,
        )
    }

    fun esWifiActivo(contexto: Context): Boolean {
        val cm = contexto.getSystemService(ConnectivityManager::class.java) ?: return false
        val red = cm.activeNetwork ?: return false
        val capacidades = cm.getNetworkCapabilities(red) ?: return false
        return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    suspend fun sincronizarYNotificar(
        contexto: Context,
        sincronizador: SincronizadorDeFeed,
        ajustesRepo: RepositorioAjustesFeed,
        notificador: NotificadorDeFeed,
        ahoraEpochSeg: Long = System.currentTimeMillis() / 1_000L,
    ): Boolean =
        when (val resultado = sincronizador.sincronizar(ahoraEpochSeg)) {
            is Resultado.Fallo -> false
            is Resultado.Exito -> {
                val ajustes = ajustesRepo.obtener()
                val yaNotificadas = ajustesRepo.idsYaNotificados()
                val intent = Intent(contexto, MainActivity::class.java)
                val enviadas =
                    notificador.notificarNuevas(
                        nuevas = resultado.valor.nuevasEntradas,
                        yaNotificadas = yaNotificadas,
                        ajustes = ajustes,
                        ahoraEpochSeg = ahoraEpochSeg,
                        abrirApp = intent,
                    )
                ajustesRepo.marcarNotificados(enviadas)
                true
            }
        }

}
