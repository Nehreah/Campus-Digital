package com.campusdigital.platform.bluetooth

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.domain.compartir.TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS
import com.campusdigital.core.model.Perfil
import kotlinx.coroutines.flow.Flow

/** Teléfono cercano descubierto durante el escaneo del servicio BLE. */
data class DispositivoBleEncontrado(
    val direccion: String,
    val nombreVisible: String,
    val rssi: Int,
)

/** Estados observables del teléfono que espera recibir una tarjeta por BLE. */
sealed interface EstadoAnuncioBle {
    data object Inactivo : EstadoAnuncioBle

    data class Anunciando(
        val segundosRestantes: Int,
    ) : EstadoAnuncioBle

    data class EsperandoConfirmacion(
        val codigo: String,
    ) : EstadoAnuncioBle

    data object Confirmado : EstadoAnuncioBle

    data class Recibido(
        val datos: DatosDeTarjeta,
    ) : EstadoAnuncioBle

    data class Error(
        val detalle: ErrorDeOperacion,
    ) : EstadoAnuncioBle
}

/** Estados observables del teléfono que envía su tarjeta por BLE. */
sealed interface EstadoConexionEmisorBle {
    data object Inactivo : EstadoConexionEmisorBle

    data object Escaneando : EstadoConexionEmisorBle

    data class Conectando(
        val dispositivo: DispositivoBleEncontrado,
    ) : EstadoConexionEmisorBle

    data class EsperandoConfirmacion(
        val codigo: String,
    ) : EstadoConexionEmisorBle

    data object Confirmado : EstadoConexionEmisorBle

    data object Enviado : EstadoConexionEmisorBle

    data class Error(
        val detalle: ErrorDeOperacion,
    ) : EstadoConexionEmisorBle
}

/**
 * Transporte BLE para compartir la tarjeta estudiantil (plan 8.4 y 8.5).
 *
 * Aísla la pila Bluetooth de Android para que las pantallas puedan probarse con
 * implementaciones falsas sin depender de dos teléfonos reales.
 */
interface CanalBluetoothTarjeta {
    /** Comprueba soporte BLE, encendido de Bluetooth, ubicación y permisos. */
    fun disponibilidadPara(paraEmitir: Boolean): EstadoDisponibilidadBle

    /** Lista de permisos en tiempo de ejecución necesarios según la versión de Android. */
    fun permisosRequeridos(paraEmitir: Boolean): List<String>

    /** Inicia el anuncio GATT del receptor durante [duracionSegundos] segundos. */
    fun iniciarRecepcion(duracionSegundos: Int = TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS): Flow<EstadoAnuncioBle>

    /** Confirma el código visual de 6 dígitos en el receptor para descifrar la tarjeta. */
    fun confirmarCodigoReceptor(): Resultado<Unit>

    /** Escanea receptores que anuncien el servicio propio de CampusDigital. */
    fun descubrirReceptores(): Flow<List<DispositivoBleEncontrado>>

    /** Conecta al receptor elegido y ejecuta el saludo X25519 hasta obtener el código. */
    fun conectarYNegociar(dispositivo: DispositivoBleEncontrado): Flow<EstadoConexionEmisorBle>

    /** Confirma el código en el emisor y envía los campos autorizados de [perfil]. */
    fun confirmarYEnviarTarjeta(perfil: Perfil): Flow<EstadoConexionEmisorBle>

    /** Detiene escaneo, anuncio y conexiones activas liberando recursos y claves. */
    fun detenerTodo()
}
