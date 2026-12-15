package com.campusdigital.platform.bluetooth

import android.Manifest
import android.os.Build
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermisosBluetoothTest {
    @Test
    fun `en Android 12 o superior usa permisos granulares sin ubicacion`() {
        val emitir = PermisosBluetooth.paraEmitir(Build.VERSION_CODES.S)
        val recibir = PermisosBluetooth.paraRecibir(Build.VERSION_CODES.S)

        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT),
            emitir,
        )
        assertEquals(
            listOf(Manifest.permission.BLUETOOTH_ADVERTISE, Manifest.permission.BLUETOOTH_CONNECT),
            recibir,
        )
        assertFalse(PermisosBluetooth.requiereUbicacionActivaParaEscaneo(Build.VERSION_CODES.S))
    }

    @Test
    fun `en Android 8 a 11 aisla el permiso de ubicacion solo para escanear`() {
        val emitir = PermisosBluetooth.paraEmitir(Build.VERSION_CODES.R)
        val recibir = PermisosBluetooth.paraRecibir(Build.VERSION_CODES.R)

        assertEquals(listOf(Manifest.permission.ACCESS_FINE_LOCATION), emitir)
        assertTrue(recibir.isEmpty())
        assertTrue(PermisosBluetooth.requiereUbicacionActivaParaEscaneo(Build.VERSION_CODES.R))
    }

    @Test
    fun `filtra unicamente los permisos faltantes`() {
        val faltan =
            PermisosBluetooth.faltantes(paraEmitir = true, sdkInt = Build.VERSION_CODES.S) { permiso ->
                permiso == Manifest.permission.BLUETOOTH_SCAN
            }

        assertEquals(listOf(Manifest.permission.BLUETOOTH_CONNECT), faltan)
    }
}
