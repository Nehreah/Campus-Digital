package com.campusdigital.platform.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.CriptografiaBle
import com.campusdigital.core.domain.compartir.SesionEmisorBle
import com.campusdigital.core.domain.compartir.UUID_CARACTERISTICA_ENTRADA_BLE
import com.campusdigital.core.domain.compartir.UUID_CARACTERISTICA_SALIDA_BLE
import com.campusdigital.core.domain.compartir.UUID_SERVICIO_BLE
import com.campusdigital.core.model.Perfil
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Cliente GATT BLE del teléfono emisor (plan 8.4 y 8.9).
 *
 * Negocia MTU, habilita notificaciones, ejecuta el saludo X25519 hasta obtener
 * el código visual de 6 dígitos y envía los fragmentos cifrados tras confirmar.
 */
@SuppressLint("MissingPermission")
internal class ClienteGattBle(
    private val contexto: Context,
    private val administrador: BluetoothManager,
    private val criptografia: CriptografiaBle,
) {
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutexEscritura = Mutex()
    private val _estado = MutableStateFlow<EstadoConexionEmisorBle>(EstadoConexionEmisorBle.Inactivo)
    val estado: StateFlow<EstadoConexionEmisorBle> = _estado.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private var entrada: BluetoothGattCharacteristic? = null
    private var sesion: SesionEmisorBle? = null
    private var mtuActual: Int = FiltroDescubrimientoBle.ajustarMtu(null)
    private var esperaEscritura: CompletableDeferred<Boolean>? = null

    fun conectar(dispositivo: DispositivoBleEncontrado) {
        detener()
        val remoto =
            runCatching { administrador.adapter?.getRemoteDevice(dispositivo.direccion) }.getOrNull()
        if (remoto == null) {
            _estado.value = EstadoConexionEmisorBle.Error(errorDe("dispositivo_invalido", "Dispositivo no disponible."))
            return
        }
        _estado.value = EstadoConexionEmisorBle.Conectando(dispositivo)
        gatt = remoto.connectGatt(contexto, false, callbackGatt, BluetoothDevice.TRANSPORT_LE)
    }

    fun confirmarYEnviar(perfil: Perfil) {
        val actual = sesion
        if (actual == null) {
            _estado.value = EstadoConexionEmisorBle.Error(errorDe("sesion_inexistente", "No hay conexión activa."))
            return
        }
        if (actual.confirmarCodigo() is Resultado.Fallo) {
            _estado.value =
                EstadoConexionEmisorBle.Error(errorDe("estado_invalido", "Aún no hay código para confirmar."))
            return
        }
        _estado.value = EstadoConexionEmisorBle.Confirmado
        when (val paquetes = actual.prepararEnvioTarjeta(perfil)) {
            is Resultado.Fallo -> _estado.value = EstadoConexionEmisorBle.Error(paquetes.error)
            is Resultado.Exito -> {
                ambito.launch {
                    if (escribirPaquetes(paquetes.valor)) {
                        _estado.value = EstadoConexionEmisorBle.Enviado
                    }
                }
            }
        }
    }

    fun detener() {
        esperaEscritura?.complete(false)
        esperaEscritura = null
        runCatching { gatt?.disconnect() }
        runCatching { gatt?.close() }
        gatt = null
        entrada = null
        sesion?.cerrar()
        sesion = null
        _estado.value = EstadoConexionEmisorBle.Inactivo
    }

    private val callbackGatt =
        object : BluetoothGattCallback() {
            override fun onConnectionStateChange(
                conexion: BluetoothGatt,
                status: Int,
                newState: Int,
            ) {
                if (status != BluetoothGatt.GATT_SUCCESS || newState != BluetoothProfile.STATE_CONNECTED) {
                    if (_estado.value !is EstadoConexionEmisorBle.Enviado) {
                        _estado.value =
                            EstadoConexionEmisorBle.Error(
                                errorDe("conexion_ble_perdida", "Se perdió la conexión Bluetooth."),
                            )
                    }
                    return
                }
                if (!conexion.requestMtu(FiltroDescubrimientoBle.ajustarMtu(Int.MAX_VALUE))) {
                    conexion.discoverServices()
                }
            }

            override fun onMtuChanged(
                conexion: BluetoothGatt,
                mtu: Int,
                status: Int,
            ) {
                mtuActual = FiltroDescubrimientoBle.ajustarMtu(if (status == BluetoothGatt.GATT_SUCCESS) mtu else null)
                conexion.discoverServices()
            }

            override fun onServicesDiscovered(
                conexion: BluetoothGatt,
                status: Int,
            ) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _estado.value =
                        EstadoConexionEmisorBle.Error(errorDe("servicios_ble_fallidos", "Servicio no encontrado."))
                    return
                }
                habilitarNotificaciones(conexion)
            }

            override fun onDescriptorWrite(
                conexion: BluetoothGatt,
                descriptor: BluetoothGattDescriptor,
                status: Int,
            ) {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    _estado.value =
                        EstadoConexionEmisorBle.Error(errorDe("notificaciones_ble_fallidas", "Error al suscribirse."))
                    return
                }
                iniciarSaludo()
            }

            override fun onCharacteristicWrite(
                conexion: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                status: Int,
            ) {
                esperaEscritura?.complete(status == BluetoothGatt.GATT_SUCCESS)
            }

            override fun onCharacteristicChanged(
                conexion: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
                value: ByteArray,
            ) {
                procesarNotificacion(value)
            }

            @Deprecated("Necesario en Android 8–12; en Android 13+ responde la sobrecarga con ByteArray.")
            override fun onCharacteristicChanged(
                conexion: BluetoothGatt,
                characteristic: BluetoothGattCharacteristic,
            ) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    @Suppress("DEPRECATION")
                    characteristic.value?.let(::procesarNotificacion)
                }
            }
        }

    private fun habilitarNotificaciones(conexion: BluetoothGatt) {
        val servicio = conexion.getService(UUID.fromString(UUID_SERVICIO_BLE))
        val carEntrada = servicio?.getCharacteristic(UUID.fromString(UUID_CARACTERISTICA_ENTRADA_BLE))
        val carSalida = servicio?.getCharacteristic(UUID.fromString(UUID_CARACTERISTICA_SALIDA_BLE))
        val cccd = carSalida?.getDescriptor(UUID_CCCD)
        if (carEntrada == null || carSalida == null || cccd == null) {
            _estado.value =
                EstadoConexionEmisorBle.Error(errorDe("servicio_incompatible", "El teléfono no es compatible."))
            return
        }
        entrada = carEntrada
        conexion.setCharacteristicNotification(carSalida, true)
        if (!CompatibilidadGatt.escribirDescriptor(conexion, cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)) {
            _estado.value =
                EstadoConexionEmisorBle.Error(errorDe("notificaciones_ble_fallidas", "No se pudo iniciar canal."))
        }
    }

    private fun iniciarSaludo() {
        val nueva = SesionEmisorBle(criptografia, mtuActual)
        sesion = nueva
        when (val saludo = nueva.iniciarSaludo()) {
            is Resultado.Fallo -> _estado.value = EstadoConexionEmisorBle.Error(saludo.error)
            is Resultado.Exito -> ambito.launch { escribirPaquetes(saludo.valor) }
        }
    }

    private fun procesarNotificacion(paquete: ByteArray) {
        val actual = sesion ?: return
        when (val res = actual.recibirFragmentoSaludo(paquete)) {
            is Resultado.Fallo -> _estado.value = EstadoConexionEmisorBle.Error(res.error)
            is Resultado.Exito -> {
                val codigo = res.valor ?: return
                _estado.value = EstadoConexionEmisorBle.EsperandoConfirmacion(codigo)
            }
        }
    }

    private suspend fun escribirPaquetes(paquetes: List<ByteArray>): Boolean =
        mutexEscritura.withLock {
            val conexion = gatt ?: return false
            val carEntrada = entrada ?: return false
            for (paquete in paquetes) {
                val espera = CompletableDeferred<Boolean>()
                esperaEscritura = espera
                val enviado = CompatibilidadGatt.escribirCaracteristica(conexion, carEntrada, paquete)
                if (!enviado || !espera.await()) {
                    _estado.value =
                        EstadoConexionEmisorBle.Error(errorDe("escritura_ble_fallida", "Falló el envío Bluetooth."))
                    return false
                }
            }
            true
        }

    private fun errorDe(
        codigo: String,
        mensaje: String,
    ): ErrorDeOperacion = ErrorDeOperacion(codigo = codigo, mensaje = mensaje)
}
