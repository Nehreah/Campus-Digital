package com.campusdigital.platform.updates.foss

import android.content.Context
import com.campusdigital.core.domain.actualizaciones.RecordatorioActualizacion

/** Almacén mínimo del estado de «Recordar más tarde» para actualizaciones (plan 10.1). */
interface RepositorioRecordatorioActualizacion {
    fun leer(): RecordatorioActualizacion

    fun guardar(recordatorio: RecordatorioActualizacion)
}

/**
 * Guarda únicamente el código pospuesto y la marca temporal en `SharedPreferences`.
 *
 * No contiene datos personales; se mantiene separado de DataStore cifrado para
 * que `:platform:updates-foss` no dependa de Keystore ni de Tink AEAD.
 */
class SharedPreferencesRecordatorioActualizacion(
    contexto: Context,
) : RepositorioRecordatorioActualizacion {
    private val prefs = contexto.getSharedPreferences(NOMBRE_PREFS, Context.MODE_PRIVATE)

    override fun leer(): RecordatorioActualizacion =
        RecordatorioActualizacion(
            versionOmitidaCodigo = prefs.getInt(CLAVE_CODIGO, 0),
            omitirHastaEpochMs = prefs.getLong(CLAVE_HASTA, 0L),
        )

    override fun guardar(recordatorio: RecordatorioActualizacion) {
        prefs
            .edit()
            .putInt(CLAVE_CODIGO, recordatorio.versionOmitidaCodigo)
            .putLong(CLAVE_HASTA, recordatorio.omitirHastaEpochMs)
            .apply()
    }

    private companion object {
        const val NOMBRE_PREFS = "campusdigital_actualizaciones_foss"
        const val CLAVE_CODIGO = "version_omitida_codigo"
        const val CLAVE_HASTA = "omitir_hasta_ms"
    }
}
