package com.campusdigital.platform.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.ParcelUuid
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.CriptografiaBle
import com.campusdigital.core.domain.compartir.EstadoDeSesionBle
import com.campusdigital.core.domain.compartir.SesionReceptorBle
import com.campusdigital.core.domain.compartir.UUID_CARACTERISTICA_ENTRADA_BLE
import com.campusdigital.core.domain.compartir.UUID_CARACTERISTICA_SALIDA_BLE
import com.campusdigital.core.domain.compartir.UUID_SERVICIO_BLE
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Servidor GATT y anunciante BLE del teléfono receptor (plan 8.4 y 8.9).
 *
 * Anuncia únicamente el UUID de CampusDigital en el paquete principal (el
 * nombre va en la respuesta de escaneo para no exceder 31 bytes) durante 60 s.
 */
@SuppressLint("MissingPermission")
internal class ServidorGattBle(
    private val contexto: Context,
    private val administrador: BluetoothManager,
    private val criptografia: CriptografiaBle,
) {
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutexNotificacion = Mutex()
    private val _estado = MutableStateFlow<EstadoAnuncioBle>(EstadoAnuncioBle.Inactivo)
    val estado: StateFlow<EstadoAnuncioBle> = _estado.asStateFlow()

    private var servidor: BluetoothGattServer? = null
    private var anunciante: BluetoothLeAdvertiser? = null
    private var caracteristicaSalida: BluetoothGattCharacteristic? = null
    private var sesion: SesionReceptorBle? = null
    private var dispositivoConectado: BluetoothDevice? = null
    private var mtuActual: Int = FiltroDescubrimientoBle.ajustarMtu(null)
    private var temporizador: Job? = null
    private var esperaNotificacion: CompletableDeferred<Boolean>? = null
    private var callbackAnuncio: AdvertiseCallback? = null

    fun iniciar(duracionSegundos: Int) {
        detener()
        val adaptador = administrador.adapter
        val bleAnunciante = adaptador?.bluetoothLeAdvertiser
        if (adaptador == null || !adaptador.isEnabled || bleAnunciante == null) {
            _estado.value = EstadoAnuncioBle.Error(errorDe("ble_no_disponible", "No se pudo anunciar por Bluetooth."))
            return
        }
        val nuevoServidor = administrador.openGattServer(contexto, callbackGatt)
        if (nuevoServidor == null) {
            _estado.value = EstadoAnuncioBle.Error(errorDe("servidor_gatt_nulo", "No se pudo abrir el servicio BLE."))
            return
        }
        servidor = nuevoServidor
        anunciante = bleAnunciante
        mtuActual = FiltroDescubrimientoBle.ajustarMtu(null)
        sesion = SesionReceptorBle(criptografia, mtuActual)
        nuevoServidor.addService(crearServicio())
        iniciarAnuncio(bleAnunciante, duracionSegundos)
        iniciarCuentaRegresiva(duracionSegundos)
    }

    fun confirmarCodigo(): Resultado<Unit> {
        val actual = sesion ?: return Resultado.Fallo(errorDe("sesion_inexistente", "No hay intercambio activo."))
        val confirmacion = actual.confirmarCodigo()
        if (confirmacion is Resultado.Exito) {
            _estado.value = EstadoAnuncioBle.Confirmado
        }
        return confirmacion
    }

    fun detener() {
        temporizador?.cancel()
        temporizador = null
        callbackAnuncio?.let { cb -> runCatching { anunciante?.stopAdvertising(cb) } }
        callbackAnuncio = null
        anunciante = null
        runCatching { servidor?.close() }
        servidor = null
        caracteristicaSalida = null
        dispositivoConectado = null
        esperaNotificacion?.complete(false)
        esperaNotificacion = null
        sesion?.cerrar()
        sesion = null
        _estado.value = EstadoAnuncioBle.Inactivo
    }

    private fun crearServicio(): BluetoothGattService {
        val servicio =
            BluetoothGattService(
                UUID.fromString(UUID_SERVICIO_BLE),
                BluetoothGattService.SERVICE_TYPE_PRIMARY,
            )
        val entrada =
            BluetoothGattCharacteristic(
                UUID.fromString(UUID_CARACTERISTICA_ENTRADA_BLE),
                BluetoothGattCharacteristic.PROPERTY_WRITE,
                BluetoothGattCharacteristic.PERMISSION_WRITE,
            )
        val salida =
            BluetoothGattCharacteristic(
                UUID.fromString(UUID_CARACTERISTICA_SALIDA_BLE),
                BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ,
            )
        salida.addDescriptor(BluetoothGattDescriptor(UUID_CCCD, BluetoothGattDescriptor.PERMISSION_WRITE))
        caracteristicaSalida = salida
        servicio.addCharacteristic(entrada)
        servicio.addCharacteristic(salida)
        return servicio
    }

    private fun iniciarAnuncio(
        bleAnunciante: BluetoothLeAdvertiser,
        duracionSegundos: Int,
    ) {
        val constructorAjustes = AdvertiseSettings.Builder()
        constructorAjustes.setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
        constructorAjustes.setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
        constructorAjustes.setConnectable(true)
        constructorAjustes.setTimeout(duracionSegundos * 1000)
        val ajustes = constructorAjustes.build()

        val constructorDatos = AdvertiseData.Builder()
        constructorDatos.setIncludeDeviceName(false)
        constructorDatos.addServiceUuid(ParcelUuid.fromString(UUID_SERVICIO_BLE))
        val datos = constructorDatos.build()
        val respuesta = AdvertiseData.Builder().setIncludeDeviceName(true).build()
        val callback =
            object : AdvertiseCallback() {
                override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
                    _estado.value = EstadoAnuncioBle.Anunciando(duracionSegundos)
                }

                override fun onStartFailure(errorCode: Int) {
                    _estado.value =
                        EstadoAnuncioBle.Error(errorDe("anuncio_ble_fallido", "No se pudo anunciar por Bluetooth."))
                }
            }
        callbackAnuncio = callback
        bleAnunciante.startAdvertising(ajustes, datos, respuesta, callback)
    }

    private fun iniciarCuentaRegresiva(duracionSegundos: Int) {
        temporizador =
            ambito.launch {
                for (restante in duracionSegundos downTo 1) {
                    val actual = _estado.value
                    if (actual is EstadoAnuncioBle.Anunciando) {
                        _estado.value = EstadoAnuncioBle.Anunciando(restante)
                    }
                    delay(1000)
                    if (_estado.value is EstadoAnuncioBle.Recibido || _estado.value is EstadoAnuncioBle.Error) {
                        return@launch
                    }
                }
                if (_estado.value is EstadoAnuncioBle.Anunciando) {
                    _estado.value =
                        EstadoAnuncioBle.Error(errorDe("tiempo_recepcion_agotado", "Se agotó el tiempo de espera."))
                }
            }
    }

    private val callbackGatt =
        object : BluetoothGattServerCallback() {
            override fun onMtuChanged(
                device: BluetoothDevice,
                mtu: Int,
            ) {
                mtuActual = FiltroDescubrimientoBle.ajustarMtu(mtu)
                if (sesion?.estado == EstadoDeSesionBle.Inicial) {
                    sesion = SesionReceptorBle(criptografia, mtuActual)
                }
            }

            override fun onCharacteristicWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                characteristic: BluetoothGattCharacteristic,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?,
            ) {
                if (responseNeeded) {
                    servidor?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
                }
                if (characteristic.uuid.toString().equals(UUID_CARACTERISTICA_ENTRADA_BLE, ignoreCase = true) &&
                    value != null
                ) {
                    dispositivoConectado = device
                    procesarPaqueteEntrante(device, value)
                }
            }

            override fun onDescriptorWriteRequest(
                device: BluetoothDevice,
                requestId: Int,
                descriptor: BluetoothGattDescriptor,
                preparedWrite: Boolean,
                responseNeeded: Boolean,
                offset: Int,
                value: ByteArray?,
            ) {
                if (responseNeeded) {
                    servidor?.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, 0, null)
                }
            }

            override fun onNotificationSent(
                device: BluetoothDevice,
                status: Int,
            ) {
                esperaNotificacion?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }
        }

    private fun procesarPaqueteEntrante(
        device: BluetoothDevice,
        paquete: ByteArray,
    ) {
        val actual = sesion ?: return
        when (actual.estado) {
            EstadoDeSesionBle.Inicial -> manejarSaludo(actual, device, paquete)
            EstadoDeSesionBle.Confirmada -> manejarTarjeta(actual, paquete)
            else -> Unit
        }
    }

    private fun manejarSaludo(
        actual: SesionReceptorBle,
        device: BluetoothDevice,
        paquete: ByteArray,
    ) {
        when (val res = actual.recibirFragmentoSaludo(paquete)) {
            is Resultado.Fallo -> _estado.value = EstadoAnuncioBle.Error(res.error)
            is Resultado.Exito -> {
                val respuesta = res.valor ?: return
                val codigo = actual.codigoConfirmacion() ?: return
                _estado.value = EstadoAnuncioBle.EsperandoConfirmacion(codigo)
                ambito.launch { enviarNotificaciones(device, respuesta) }
            }
        }
    }

    private fun manejarTarjeta(
        actual: SesionReceptorBle,
        paquete: ByteArray,
    ) {
        when (val res = actual.recibirFragmentoTarjeta(paquete)) {
            is Resultado.Fallo -> _estado.value = EstadoAnuncioBle.Error(res.error)
            is Resultado.Exito -> {
                val datos = res.valor ?: return
                temporizador?.cancel()
                callbackAnuncio?.let { cb -> runCatching { anunciante?.stopAdvertising(cb) } }
                _estado.value = EstadoAnuncioBle.Recibido(datos)
            }
        }
    }

    private suspend fun enviarNotificaciones(
        device: BluetoothDevice,
        paquetes: List<ByteArray>,
    ) {
        mutexNotificacion.withLock {
            val gattServer = servidor ?: return
            val salida = caracteristicaSalida ?: return
            for (paquete in paquetes) {
                val espera = CompletableDeferred<Boolean>()
                esperaNotificacion = espera
                val enviado = CompatibilidadGatt.notificarCaracteristica(gattServer, device, salida, paquete)
                if (!enviado || !espera.await()) {
                    _estado.value =
                        EstadoAnuncioBle.Error(errorDe("notificacion_ble_fallida", "No se pudo responder por BLE."))
                    return
                }
            }
        }
    }

    private fun errorDe(
        codigo: String,
        mensaje: String,
    ): ErrorDeOperacion = ErrorDeOperacion(codigo = codigo, mensaje = mensaje)
}
