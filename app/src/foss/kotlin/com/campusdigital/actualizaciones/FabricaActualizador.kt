package com.campusdigital.actualizaciones

import android.app.Activity
import android.content.Context
import com.campusdigital.BuildConfig
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp
import com.campusdigital.core.network.feed.ClienteHttpFeed
import com.campusdigital.datos.FeedApp
import com.campusdigital.platform.updates.foss.ActualizadorFoss
import com.campusdigital.platform.updates.foss.OrigenVersionFoss
import com.campusdigital.platform.updates.foss.SharedPreferencesRecordatorioActualizacion

/** Construye el coordinador de actualizaciones para el sabor libre `foss` (plan 10.1). */
internal object FabricaActualizador {
    fun crear(contexto: Context): CoordinadorActualizacion =
        object : CoordinadorActualizacion {
            override val gestor: GestorActualizacionesApp =
                ActualizadorFoss(
                    versionActualNombre = BuildConfig.VERSION_NAME,
                    versionActualCodigo = BuildConfig.VERSION_CODE,
                    fuente = ClienteHttpFeed(),
                    claves = FeedApp.clavesPublicas(),
                    origenes = FeedApp.origenesBase().map(::OrigenVersionFoss),
                    recordatorioRepo = SharedPreferencesRecordatorioActualizacion(contexto),
                )

            override fun iniciarActualizacion(actividad: Activity) = Unit
        }
}
