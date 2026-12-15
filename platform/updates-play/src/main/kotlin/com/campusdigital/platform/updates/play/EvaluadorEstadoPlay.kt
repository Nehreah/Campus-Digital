package com.campusdigital.platform.updates.play

import android.content.Context
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.domain.actualizaciones.RecordatorioActualizacion
import com.campusdigital.core.domain.actualizaciones.ReglaRecordatorioActualizacion

/** Foto agnóstica del estado devuelto por Google Play App Update API. */
data class ResumenActualizacionPlay(
    val disponible: Boolean,
    val flexiblePermitido: Boolean,
    val inmediatoPermitido: Boolean,
    val versionCodigoDisponible: Int,
    val descargando: Boolean,
    val descargada: Boolean,
    val critica: Boolean = false,
)

/** Contrato para consultar e iniciar el flujo de actualización de Play. */
interface ClienteActualizacionPlay {
    suspend fun consultar(): ResumenActualizacionPlay

    suspend fun recordarMasTarde(
        versionCodigo: Int,
        ahoraEpochMs: Long,
    )

    fun leerRecordatorio(): RecordatorioActualizacion
}

/**
 * Traduce el estado de Play App Update y el recordatorio temporal al contrato
 * común [EstadoActualizacion] (plan 8.11 y 10.2).
 */
object EvaluadorEstadoPlay {
    fun mapear(
        resumen: ResumenActualizacionPlay,
        recordatorio: RecordatorioActualizacion,
        ahoraEpochMs: Long,
    ): EstadoActualizacion =
        when {
            resumen.descargada ->
                EstadoActualizacion.Disponible(
                    versionCodigo = resumen.versionCodigoDisponible,
                    versionNombre = resumen.versionCodigoDisponible.toString(),
                    notas = "Actualización lista para instalar al reiniciar.",
                    critica = resumen.critica,
                    listaParaInstalar = true,
                )
            resumen.descargando ->
                EstadoActualizacion.Disponible(
                    versionCodigo = resumen.versionCodigoDisponible,
                    versionNombre = resumen.versionCodigoDisponible.toString(),
                    notas = "Descargando actualización en segundo plano…",
                    critica = resumen.critica,
                    descargando = true,
                )
            !resumen.disponible || (!resumen.flexiblePermitido && !resumen.inmediatoPermitido) ->
                EstadoActualizacion.AlDia
            !ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = resumen.versionCodigoDisponible,
                critica = resumen.critica,
                recordatorio = recordatorio,
                ahoraEpochMs = ahoraEpochMs,
            ) -> EstadoActualizacion.AlDia
            else ->
                EstadoActualizacion.Disponible(
                    versionCodigo = resumen.versionCodigoDisponible,
                    versionNombre = resumen.versionCodigoDisponible.toString(),
                    notas = "Hay una actualización disponible en Google Play.",
                    critica = resumen.critica,
                )
        }
}

/** Almacén de «Recordar más tarde» para el sabor `play`. */
internal class SharedPreferencesRecordatorioPlay(
    contexto: Context,
) {
    private val prefs = contexto.getSharedPreferences(NOMBRE_PREFS, Context.MODE_PRIVATE)

    fun leer(): RecordatorioActualizacion =
        RecordatorioActualizacion(
            versionOmitidaCodigo = prefs.getInt(CLAVE_CODIGO, 0),
            omitirHastaEpochMs = prefs.getLong(CLAVE_HASTA, 0L),
        )

    fun guardar(recordatorio: RecordatorioActualizacion) {
        prefs
            .edit()
            .putInt(CLAVE_CODIGO, recordatorio.versionOmitidaCodigo)
            .putLong(CLAVE_HASTA, recordatorio.omitirHastaEpochMs)
            .apply()
    }

    private companion object {
        const val NOMBRE_PREFS = "campusdigital_actualizaciones_play"
        const val CLAVE_CODIGO = "version_omitida_codigo"
        const val CLAVE_HASTA = "omitir_hasta_ms"
    }
}
