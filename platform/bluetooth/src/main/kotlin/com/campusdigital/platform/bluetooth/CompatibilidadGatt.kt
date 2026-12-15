package com.campusdigital.platform.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothStatusCodes
import android.os.Build
import java.util.UUID

internal val UUID_CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

/**
 * Envuelve las diferencias entre Android 8–12 y Android 13+ en escritura y
 * notificaciones GATT (plan 8.4).
 */
@SuppressLint("MissingPermission")
internal object CompatibilidadGatt {
    fun escribirCaracteristica(
        gatt: BluetoothGatt,
        caracteristica: BluetoothGattCharacteristic,
        valor: ByteArray,
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val resultado =
                gatt.writeCharacteristic(
                    caracteristica,
                    valor,
                    BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT,
                )
            resultado == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                caracteristica.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                caracteristica.value = valor
                gatt.writeCharacteristic(caracteristica)
            }
        }

    fun escribirDescriptor(
        gatt: BluetoothGatt,
        descriptor: BluetoothGattDescriptor,
        valor: ByteArray,
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, valor) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                descriptor.value = valor
                gatt.writeDescriptor(descriptor)
            }
        }

    fun notificarCaracteristica(
        servidor: BluetoothGattServer,
        dispositivo: BluetoothDevice,
        caracteristica: BluetoothGattCharacteristic,
        valor: ByteArray,
    ): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            servidor.notifyCharacteristicChanged(dispositivo, caracteristica, false, valor) ==
                BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            run {
                caracteristica.value = valor
                servidor.notifyCharacteristicChanged(dispositivo, caracteristica, false)
            }
        }
}
