package com.campusdigital.feature.share

import com.campusdigital.platform.bluetooth.DispositivoBleEncontrado
import com.campusdigital.platform.bluetooth.EstadoAnuncioBle
import com.campusdigital.platform.bluetooth.EstadoConexionEmisorBle
import com.campusdigital.platform.bluetooth.EstadoDisponibilidadBle

/** Flujo activo dentro de la pantalla de intercambio Bluetooth (plan 8.5). */
enum class ModoBluetooth {
    SELECCION,
    ENVIAR,
    RECIBIR,
}

/** Estado inmutable de la pantalla Bluetooth de compartir tarjeta. */
data class EstadoPantallaBluetooth(
    val modo: ModoBluetooth = ModoBluetooth.SELECCION,
    val disponibilidad: EstadoDisponibilidadBle = EstadoDisponibilidadBle.DISPONIBLE,
    val dispositivos: List<DispositivoBleEncontrado> = emptyList(),
    val estadoEmisor: EstadoConexionEmisorBle = EstadoConexionEmisorBle.Inactivo,
    val estadoReceptor: EstadoAnuncioBle = EstadoAnuncioBle.Inactivo,
    val mensajeEstado: String? = null,
    val contactoGuardado: Boolean = false,
)
