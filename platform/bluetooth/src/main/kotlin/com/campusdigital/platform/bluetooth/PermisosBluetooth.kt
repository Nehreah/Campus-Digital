package com.campusdigital.platform.bluetooth

import android.Manifest
import android.os.Build

/**
 * Estado del hardware y permisos necesarios para operar BLE (plan 8.4 y 8.9).
 */
enum class EstadoDisponibilidadBle {
    DISPONIBLE,
    NO_SOPORTADO,
    BLUETOOTH_APAGADO,
    UBICACION_APAGADA,
    PERMISOS_FALTANTES,
}

/**
 * Resuelve qué permisos exige cada versión de Android (plan 8.4 y 8.9).
 *
 * Desde Android 12 (API 31) se piden permisos granulares de Bluetooth; en
 * Android 8.0–11 solo el escaneo exige ubicación y el modo recibir no la pide.
 */
object PermisosBluetooth {
    /** Permisos de ejecución para descubrir y conectarse como emisor. */
    fun paraEmitir(sdkInt: Int = Build.VERSION.SDK_INT): List<String> =
        if (sdkInt >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            listOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    /** Permisos de ejecución para anunciarse y aceptar conexiones como receptor. */
    fun paraRecibir(sdkInt: Int = Build.VERSION_CODES.S): List<String> =
        if (sdkInt >= Build.VERSION_CODES.S) {
            listOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            emptyList()
        }

    /** Subconjunto de permisos aún no concedidos para la operación indicada. */
    fun faltantes(
        paraEmitir: Boolean,
        sdkInt: Int = Build.VERSION.SDK_INT,
        tienePermiso: (String) -> Boolean,
    ): List<String> {
        val requeridos = if (paraEmitir) paraEmitir(sdkInt) else paraRecibir(sdkInt)
        return requeridos.filterNot(tienePermiso)
    }

    /** En Android 8.0–11 el escaneo BLE requiere tener la ubicación encendida. */
    fun requiereUbicacionActivaParaEscaneo(sdkInt: Int = Build.VERSION_CODES.S): Boolean =
        sdkInt < Build.VERSION_CODES.S
}
