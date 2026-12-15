package com.campusdigital.platform.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/** Contrato implementado por `Application` para ejecutar la sincronización en segundo plano. */
interface EjecutorSincronizacionFeed {
    suspend fun ejecutarSincronizacionFeed(): Boolean
}

/**
 * Tarea de WorkManager que consulta periódicamente el feed firmado (plan 9.5).
 */
class TrabajadorFeed(
    contexto: Context,
    parametros: WorkerParameters,
) : CoroutineWorker(contexto, parametros) {
    override suspend fun doWork(): Result {
        val ejecutor = applicationContext as? EjecutorSincronizacionFeed ?: return Result.success()
        return if (ejecutor.ejecutarSincronizacionFeed()) Result.success() else Result.retry()
    }
}
