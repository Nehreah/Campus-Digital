package com.campusdigital.datos

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.campusdigital.MainActivity
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.data.feed.OrigenDeFeed
import com.campusdigital.core.data.feed.SincronizadorDeFeed
import com.campusdigital.core.data.horario.CacheArchivosHorario
import com.campusdigital.core.data.horario.OrigenDeHorario
import com.campusdigital.core.data.horario.SincronizadorDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import com.campusdigital.core.network.feed.ClienteHttpFeed
import com.campusdigital.platform.notifications.NotificadorDeFeed
import java.io.File

/**
 * Configura el sincronizador del feed firmado, sus claves de respaldo y la
 * comprobación de red Wi-Fi (plan 9.4, 9.5 y 9.6).
 */
internal object FeedApp {
    // Claves Ed25519 de verificación (principal k1 y respaldo k2; rotar vía docs/seguridad/ROTACION_CLAVES.md).
    private const val CLAVE_PUBLICA_K1_HEX = "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a"
    private const val CLAVE_PUBLICA_K2_HEX = "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c"

    private val origenesPorDefecto =
        listOf(
            OrigenDeFeed("https://noticias.campusdigital.example/v1"),
            OrigenDeFeed("https://respaldo.campusdigital.example/v1"),
        )

    fun origenesBase(): List<String> = origenesPorDefecto.map { it.urlBase }

    fun clavesPublicas(): ClavesPublicasFeed =
        ClavesPublicasFeed.desdeClavesCrudas(
            mapOf(
                "k1" to decodificarHex(CLAVE_PUBLICA_K1_HEX),
                "k2" to decodificarHex(CLAVE_PUBLICA_K2_HEX),
            ),
        )

    fun crearSincronizador(contexto: Context): SincronizadorDeFeed {
        val cache = CacheArchivosFeed(File(contexto.filesDir, "feed_cache"))
        return SincronizadorDeFeed(
            fuente = ClienteHttpFeed(),
            cache = cache,
            claves = clavesPublicas(),
            origenes = origenesPorDefecto,
        )
    }

    fun crearSincronizadorHorario(
        contexto: Context,
        leerRespaldoApk: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    ): SincronizadorDeHorario =
        SincronizadorDeHorario(
            fuente = ClienteHttpFeed(),
            cache = CacheArchivosHorario(File(contexto.filesDir, "horarios_cache")),
            claves = clavesPublicas(),
            origenes = origenesPorDefecto.map { OrigenDeHorario(it.urlBase) },
            leerRespaldoApk = leerRespaldoApk,
        )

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

    private fun decodificarHex(hex: String): ByteArray =
        ByteArray(hex.length / 2) { indice ->
            hex.substring(indice * 2, indice * 2 + 2).toInt(16).toByte()
        }
}
