package com.campusdigital.actualizaciones

import android.app.Activity
import android.content.Context
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp
import com.campusdigital.platform.updates.play.ActualizadorPlay

/** Construye el coordinador de actualizaciones flexible para Google Play (plan 10.2). */
internal object FabricaActualizador {
    fun crear(contexto: Context): CoordinadorActualizacion {
        val play = ActualizadorPlay(contexto)
        return object : CoordinadorActualizacion {
            override val gestor: GestorActualizacionesApp = play

            override fun iniciarActualizacion(actividad: Activity) {
                play.iniciarOCompletar(actividad)
            }
        }
    }
}
