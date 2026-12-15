package com.campusdigital.feature.campus

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.buffer

internal enum class PermisoCampus { NINGUNO, APROXIMADO, PRECISO }

internal fun permisoCampus(contexto: Context): PermisoCampus = when {
    contexto.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> PermisoCampus.PRECISO
    contexto.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED -> PermisoCampus.APROXIMADO
    else -> PermisoCampus.NINGUNO
}

internal sealed interface ResultadoUbicacionCampus {
    data class Posicion(val dato: PosicionCampusLocal) : ResultadoUbicacionCampus
    data object Denegado : ResultadoUbicacionCampus
    data object Desactivado : ResultadoUbicacionCampus
    data object SinSenal : ResultadoUbicacionCampus
    data object Impreciso : ResultadoUbicacionCampus
    data class Fuera(val dato: PosicionCampusLocal) : ResultadoUbicacionCampus
}

/** GPS de primer plano y bajo demanda. No utiliza proveedor de red ni ubicación de fondo.
 * El consumidor cancela al salir de la pantalla, al pulsar detener o al perder visibilidad.
 */
@SuppressLint("MissingPermission")
internal fun seguirUbicacionCampus(
    contexto: Context,
    limites: LimitesCampus,
): kotlinx.coroutines.flow.Flow<ResultadoUbicacionCampus> = kotlinx.coroutines.flow.callbackFlow<ResultadoUbicacionCampus> {
    val gestor = contexto.getSystemService(LocationManager::class.java)
    if (permisoCampus(contexto) != PermisoCampus.PRECISO) {
        trySend(ResultadoUbicacionCampus.Denegado); close(); return@callbackFlow
    }
    if (gestor == null || !runCatching { gestor.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
        trySend(ResultadoUbicacionCampus.Desactivado); close(); return@callbackFlow
    }
    var ultimaLectura = SystemClock.elapsedRealtimeNanos()
    var sinSenal = false
    val receptor = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (permisoCampus(contexto) != PermisoCampus.PRECISO) {
                trySend(ResultadoUbicacionCampus.Denegado); close(); return
            }
            val dato = PosicionCampusLocal(location.latitude, location.longitude,
                if (location.hasAccuracy()) location.accuracy else Float.NaN, location.elapsedRealtimeNanos)
            val evaluacion = evaluarPosicionCampus(dato, SystemClock.elapsedRealtimeNanos(), limites)
            val resultado = when (evaluacion) {
                EvaluacionPosicionCampus.DENTRO -> ResultadoUbicacionCampus.Posicion(dato)
                EvaluacionPosicionCampus.FUERA -> ResultadoUbicacionCampus.Fuera(dato)
                EvaluacionPosicionCampus.IMPRECISA -> ResultadoUbicacionCampus.Impreciso
                else -> return
            }
            ultimaLectura = SystemClock.elapsedRealtimeNanos()
            sinSenal = false
            trySend(resultado)
        }
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) {
            trySend(ResultadoUbicacionCampus.Desactivado); close()
        }
        @Deprecated("Compatibilidad con API 26–28")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }
    try {
        gestor.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1500L, 0f, receptor, Looper.getMainLooper())
    } catch (_: SecurityException) {
        trySend(ResultadoUbicacionCampus.Denegado); close(); return@callbackFlow
    } catch (_: IllegalArgumentException) {
        trySend(ResultadoUbicacionCampus.Desactivado); close(); return@callbackFlow
    }
    val vigilar = launch {
        while (isActive) {
            delay(2000L)
            if (permisoCampus(contexto) != PermisoCampus.PRECISO) {
                trySend(ResultadoUbicacionCampus.Denegado); close(); break
            }
            if (!sinSenal && SystemClock.elapsedRealtimeNanos() - ultimaLectura >= 15000000000L) {
                sinSenal = true
                trySend(ResultadoUbicacionCampus.SinSenal)
            }
        }
    }
    awaitClose { vigilar.cancel(); runCatching { gestor.removeUpdates(receptor) } }
}.buffer(kotlinx.coroutines.channels.Channel.CONFLATED)
