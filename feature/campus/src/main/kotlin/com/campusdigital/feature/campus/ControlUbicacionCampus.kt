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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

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

/** Llamar desde el hilo principal y únicamente por acción expresa en la vista visible.
 *  Sin servicios, historial, GMS, registros de coordenadas ni llamadas de red propias.
 */
@SuppressLint("MissingPermission") // comprobación explícita; se contempla revocación durante la solicitud
internal suspend fun obtenerUbicacionCampus(
    contexto: Context,
    limites: ArchivoMapaCampus.Cabecera,
): ResultadoUbicacionCampus {
    val permiso = permisoCampus(contexto)
    if (permiso == PermisoCampus.NINGUNO) return ResultadoUbicacionCampus.Denegado
    val gestor = contexto.getSystemService(LocationManager::class.java) ?: return ResultadoUbicacionCampus.Desactivado
    val proveedores = if (permiso == PermisoCampus.PRECISO) listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        else listOf(LocationManager.NETWORK_PROVIDER)
    val habilitados = proveedores.filter { runCatching { gestor.isProviderEnabled(it) }.getOrDefault(false) }
    if (habilitados.isEmpty()) return ResultadoUbicacionCampus.Desactivado
    var imprecisa = false
    var fuera: PosicionCampusLocal? = null
    var listener: LocationListener? = null
    return try {
        withTimeoutOrNull(20_000L) {
            suspendCancellableCoroutine<ResultadoUbicacionCampus> { continuacion ->
                val receptor = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (!continuacion.isActive) return
                        if (permisoCampus(contexto) != permiso) {
                            continuacion.resume(ResultadoUbicacionCampus.Denegado)
                            return
                        }
                        val dato = PosicionCampusLocal(location.latitude, location.longitude,
                            if (location.hasAccuracy()) location.accuracy else Float.NaN, location.elapsedRealtimeNanos)
                        when (evaluarPosicionCampus(dato, SystemClock.elapsedRealtimeNanos(), limites)) {
                            EvaluacionPosicionCampus.DENTRO -> continuacion.resume(ResultadoUbicacionCampus.Posicion(dato))
                            EvaluacionPosicionCampus.FUERA -> fuera = dato // esperar otra lectura antes de concluir
                            EvaluacionPosicionCampus.IMPRECISA -> imprecisa = true
                            else -> Unit
                        }
                    }
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                    @Deprecated("Compatibilidad con API 26–28")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }
                listener = receptor
                var registrados = 0
                for (proveedor in habilitados) {
                    try {
                        gestor.requestLocationUpdates(proveedor, 1000L, 0f, receptor, Looper.getMainLooper())
                        registrados++
                    } catch (_: SecurityException) { /* permiso revocado o proveedor no permitido */ }
                    catch (_: IllegalArgumentException) { /* proveedor ausente */ }
                }
                if (registrados == 0 && continuacion.isActive) continuacion.resume(
                    if (permisoCampus(contexto) == PermisoCampus.NINGUNO) ResultadoUbicacionCampus.Denegado
                    else ResultadoUbicacionCampus.Desactivado,
                )
            }
        } ?: when {
            permisoCampus(contexto) == PermisoCampus.NINGUNO -> ResultadoUbicacionCampus.Denegado
            fuera != null -> {
                val lectura = requireNotNull(fuera)
                if (evaluarPosicionCampus(lectura, SystemClock.elapsedRealtimeNanos(), limites) == EvaluacionPosicionCampus.FUERA) ResultadoUbicacionCampus.Fuera(lectura)
                else ResultadoUbicacionCampus.SinSenal
            }
            imprecisa -> ResultadoUbicacionCampus.Impreciso
            else -> ResultadoUbicacionCampus.SinSenal
        }
    } catch (_: SecurityException) {
        ResultadoUbicacionCampus.Denegado
    } finally {
        listener?.let { runCatching { gestor.removeUpdates(it) } }
    }
}

/** GPS de primer plano y bajo demanda. No utiliza proveedor de red ni ubicación de fondo.
 * El consumidor cancela al salir de la pantalla, al pulsar detener o al perder visibilidad.
 */
@SuppressLint("MissingPermission")
internal fun seguirUbicacionCampus(
    contexto: Context,
    limites: ArchivoMapaCampus.Cabecera,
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
