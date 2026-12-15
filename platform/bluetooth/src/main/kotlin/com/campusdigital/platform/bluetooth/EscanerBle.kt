package com.campusdigital.platform.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.os.ParcelUuid
import com.campusdigital.core.domain.compartir.UUID_SERVICIO_BLE
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Escanea teléfonos cercanos que anuncien el servicio BLE de CampusDigital (plan 8.4).
 */
@SuppressLint("MissingPermission")
internal class EscanerBle(
    private val administrador: BluetoothManager,
) {
    fun descubrir(): Flow<List<DispositivoBleEncontrado>> =
        callbackFlow {
            val escaner = administrador.adapter?.bluetoothLeScanner
            if (escaner == null) {
                trySend(emptyList())
                close()
                return@callbackFlow
            }
            val filtro = FiltroDescubrimientoBle()
            val constructorFiltro = ScanFilter.Builder()
            constructorFiltro.setServiceUuid(ParcelUuid.fromString(UUID_SERVICIO_BLE))
            val filtros = listOf(constructorFiltro.build())
            val constructorAjustes = ScanSettings.Builder()
            constructorAjustes.setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            val ajustes = constructorAjustes.build()

            val callback =
                object : ScanCallback() {
                    override fun onScanResult(
                        callbackType: Int,
                        result: ScanResult,
                    ) {
                        val nombre = result.scanRecord?.deviceName ?: result.device.name
                        trySend(filtro.registrar(result.device.address, nombre, result.rssi))
                    }

                    override fun onBatchScanResults(results: MutableList<ScanResult>) {
                        results.forEach { result ->
                            val nombre = result.scanRecord?.deviceName ?: result.device.name
                            trySend(filtro.registrar(result.device.address, nombre, result.rssi))
                        }
                    }

                    override fun onScanFailed(errorCode: Int) {
                        close()
                    }
                }

            trySend(emptyList())
            escaner.startScan(filtros, ajustes, callback)
            awaitClose {
                runCatching { escaner.stopScan(callback) }
                filtro.limpiar()
            }
        }
}
