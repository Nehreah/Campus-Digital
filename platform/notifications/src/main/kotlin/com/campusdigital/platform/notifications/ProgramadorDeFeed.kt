package com.campusdigital.platform.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.campusdigital.core.model.feed.AjustesDelFeed
import java.util.concurrent.TimeUnit

/**
 * Programa y cancela la consulta periódica del feed firmado (plan 8.10 y 9.5).
 *
 * Acota el intervalo entre 6 y 12 horas y exige red disponible más batería
 * suficiente (`setRequiresBatteryNotLow(true)`).
 */
class ProgramadorDeFeed(
    private val contexto: Context,
) {
    fun programar(intervaloHoras: Int = AjustesDelFeed.INTERVALO_POR_DEFECTO_HORAS) {
        val solicitud = construirSolicitud(intervaloHoras)
        val gestor = WorkManager.getInstance(contexto)
        gestor.enqueueUniquePeriodicWork(NOMBRE_TRABAJO_FEED, ExistingPeriodicWorkPolicy.UPDATE, solicitud)
    }

    fun cancelar() {
        WorkManager.getInstance(contexto).cancelUniqueWork(NOMBRE_TRABAJO_FEED)
    }

    companion object {
        const val NOMBRE_TRABAJO_FEED = "sincronizacion_feed_campus"

        fun construirSolicitud(intervaloHoras: Int): PeriodicWorkRequest {
            val horas =
                intervaloHoras.coerceIn(
                    AjustesDelFeed.INTERVALO_MINIMO_HORAS,
                    AjustesDelFeed.INTERVALO_MAXIMO_HORAS,
                )
            val constructorRestricciones = Constraints.Builder()
            constructorRestricciones.setRequiredNetworkType(NetworkType.CONNECTED)
            constructorRestricciones.setRequiresBatteryNotLow(true)
            val restricciones = constructorRestricciones.build()
            val constructor = PeriodicWorkRequestBuilder<TrabajadorFeed>(horas.toLong(), TimeUnit.HOURS)
            constructor.setConstraints(restricciones)
            return constructor.build()
        }
    }
}
