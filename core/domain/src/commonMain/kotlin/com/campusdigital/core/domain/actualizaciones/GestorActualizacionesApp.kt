package com.campusdigital.core.domain.actualizaciones

/** Estado común de actualización entre los sabores `foss` y `play` (plan 8.11). */
sealed interface EstadoActualizacion {
    data object SinComprobar : EstadoActualizacion

    data object AlDia : EstadoActualizacion

    data class Disponible(
        val versionCodigo: Int,
        val versionNombre: String,
        val notas: String,
        val urlDescarga: String? = null,
        val sha256Apk: String? = null,
        val critica: Boolean = false,
        val descargando: Boolean = false,
        val listaParaInstalar: Boolean = false,
    ) : EstadoActualizacion
}

/** Estado persistido de «Recordar más tarde» para evitar molestias repetidas. */
data class RecordatorioActualizacion(
    val versionOmitidaCodigo: Int = 0,
    val omitirHastaEpochMs: Long = 0L,
)

/** Regla pura de silenciado temporal para avisos de nueva versión (plan 10.1). */
object ReglaRecordatorioActualizacion {
    const val DURACION_POSPOSICION_MS: Long = 7L * 24 * 60 * 60 * 1_000L

    fun debeMostrarAviso(
        versionCodigoDisponible: Int,
        critica: Boolean,
        recordatorio: RecordatorioActualizacion,
        ahoraEpochMs: Long,
    ): Boolean {
        if (critica) return true
        if (versionCodigoDisponible > recordatorio.versionOmitidaCodigo) return true
        return ahoraEpochMs >= recordatorio.omitirHastaEpochMs
    }

    fun posponer(
        versionCodigo: Int,
        ahoraEpochMs: Long,
    ): RecordatorioActualizacion =
        RecordatorioActualizacion(
            versionOmitidaCodigo = versionCodigo,
            omitirHastaEpochMs = ahoraEpochMs + DURACION_POSPOSICION_MS,
        )
}

/**
 * Contrato común para verificar y gestionar actualizaciones según el sabor de
 * distribución (`:platform:updates-foss` o `:platform:updates-play`, plan 10.1 y 10.2).
 */
interface GestorActualizacionesApp {
    suspend fun comprobar(ahoraEpochMs: Long): EstadoActualizacion

    suspend fun recordarMasTarde(
        versionCodigo: Int,
        ahoraEpochMs: Long,
    )
}
