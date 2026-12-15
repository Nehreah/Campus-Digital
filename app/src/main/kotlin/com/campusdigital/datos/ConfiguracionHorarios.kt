package com.campusdigital.datos

import android.content.Context
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.data.horario.OrigenDeHorario

/** Configuración editorial de horarios independiente de las demás fuentes. */
internal data class ConfiguracionHorarios(val origenes: List<OrigenDeHorario>, val claves: ClavesPublicasFeed?) {
    companion object {
        fun leer(contexto: Context): ConfiguracionHorarios {
            val config = ConfiguracionRemotaLocal.leer(contexto, "horarios/configuracion_remota.json")
            return ConfiguracionHorarios(config.origenes.map(::OrigenDeHorario), config.claves)
        }
    }
}
