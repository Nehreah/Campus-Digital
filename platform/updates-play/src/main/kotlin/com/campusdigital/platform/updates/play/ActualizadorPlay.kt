package com.campusdigital.platform.updates.play

import android.app.Activity
import android.content.Context
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp
import com.campusdigital.core.domain.actualizaciones.ReglaRecordatorioActualizacion
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Integración aislada con Google Play In-App Updates en modo flexible
 * (inmediato solo si la actualización es crítica, plan 8.11 y 10.2).
 *
 * Es la única dependencia propietaria del proyecto y solo se compila en `play`.
 */
class ActualizadorPlay(
    contexto: Context,
) : GestorActualizacionesApp {
    private val administrador: AppUpdateManager = AppUpdateManagerFactory.create(contexto.applicationContext)
    private val recordatorio = SharedPreferencesRecordatorioPlay(contexto.applicationContext)
    private var ultimaInfo: AppUpdateInfo? = null

    override suspend fun comprobar(ahoraEpochMs: Long): EstadoActualizacion {
        val info = consultarPlay() ?: return EstadoActualizacion.AlDia
        ultimaInfo = info
        val resumen = resumir(info)
        return EvaluadorEstadoPlay.mapear(resumen, recordatorio.leer(), ahoraEpochMs)
    }

    override suspend fun recordarMasTarde(
        versionCodigo: Int,
        ahoraEpochMs: Long,
    ) {
        recordatorio.guardar(ReglaRecordatorioActualizacion.posponer(versionCodigo, ahoraEpochMs))
    }

    /** Inicia la descarga flexible (o completa instalación si ya se descargó). */
    fun iniciarOCompletar(
        actividad: Activity,
        codigoSolicitud: Int = CODIGO_SOLICITUD_PLAY,
    ) {
        val info = ultimaInfo ?: return
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            administrador.completeUpdate()
            return
        }
        val tipo =
            if (info.updatePriority() >= PRIORIDAD_CRITICA && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                AppUpdateType.IMMEDIATE
            } else {
                AppUpdateType.FLEXIBLE
            }
        if (info.isUpdateTypeAllowed(tipo)) {
            administrador.startUpdateFlowForResult(
                info,
                actividad,
                AppUpdateOptions.newBuilder(tipo).build(),
                codigoSolicitud,
            )
        }
    }

    fun registrarEscucha(alCambiar: (Boolean) -> Unit): AutoCloseable {
        val listener =
            InstallStateUpdatedListener { estado ->
                alCambiar(estado.installStatus() == InstallStatus.DOWNLOADED)
            }
        administrador.registerListener(listener)
        return AutoCloseable { administrador.unregisterListener(listener) }
    }

    private suspend fun consultarPlay(): AppUpdateInfo? =
        suspendCancellableCoroutine { cont ->
            administrador.appUpdateInfo
                .addOnSuccessListener { info -> if (cont.isActive) cont.resume(info) }
                .addOnFailureListener { if (cont.isActive) cont.resume(null) }
        }

    private fun resumir(info: AppUpdateInfo): ResumenActualizacionPlay {
        val disponible = info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
        val estado = info.installStatus()
        return ResumenActualizacionPlay(
            disponible = disponible,
            flexiblePermitido = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE),
            inmediatoPermitido = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE),
            versionCodigoDisponible = info.availableVersionCode(),
            descargando = estado == InstallStatus.DOWNLOADING || estado == InstallStatus.PENDING,
            descargada = estado == InstallStatus.DOWNLOADED,
            critica = info.updatePriority() >= PRIORIDAD_CRITICA,
        )
    }

    private companion object {
        const val PRIORIDAD_CRITICA = 4
        const val CODIGO_SOLICITUD_PLAY = 10_200
    }
}
