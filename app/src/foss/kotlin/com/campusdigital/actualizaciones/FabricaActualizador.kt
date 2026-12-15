package com.campusdigital.actualizaciones

import android.app.Activity
import android.content.Context
import com.campusdigital.BuildConfig
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp
import com.campusdigital.core.network.feed.ClienteHttpFeed
import com.campusdigital.datos.ConfiguracionRemotaLocal
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.platform.updates.foss.ActualizadorFoss
import com.campusdigital.platform.updates.foss.OrigenVersionFoss
import com.campusdigital.platform.updates.foss.SharedPreferencesRecordatorioActualizacion

/** Construye el coordinador de actualizaciones para el sabor libre `foss` (plan 10.1). */
internal object FabricaActualizador {
    fun crear(contexto: Context): CoordinadorActualizacion =
        object : CoordinadorActualizacion {
            private val config = ConfiguracionRemotaLocal.leer(contexto, "actualizaciones/configuracion_remota.json")
            override val gestor: GestorActualizacionesApp =
                config.claves?.takeIf { config.origenes.isNotEmpty() }?.let { claves -> ActualizadorFoss(
                    versionActualNombre = BuildConfig.VERSION_NAME,
                    versionActualCodigo = BuildConfig.VERSION_CODE,
                    fuente = ClienteHttpFeed(),
                    claves = claves,
                    origenes = config.origenes.map(::OrigenVersionFoss),
                    recordatorioRepo = SharedPreferencesRecordatorioActualizacion(contexto),
                ) } ?: object : GestorActualizacionesApp {
                    override suspend fun comprobar(ahoraEpochMs: Long) = EstadoActualizacion.SinComprobar
                    override suspend fun recordarMasTarde(versionCodigo: Int, ahoraEpochMs: Long) = Unit
                }

            override fun iniciarActualizacion(actividad: Activity) = Unit
        }
}
