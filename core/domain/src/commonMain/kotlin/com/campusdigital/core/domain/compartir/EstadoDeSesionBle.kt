package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado

/** Estados posibles de una sesión BLE de intercambio de tarjeta (plan 8.3). */
sealed interface EstadoDeSesionBle {
    data object Inicial : EstadoDeSesionBle

    data object EsperandoSaludo : EstadoDeSesionBle

    data class EsperandoConfirmacion(
        val codigoConfirmacion: String,
    ) : EstadoDeSesionBle

    data object Confirmada : EstadoDeSesionBle

    data class Completada(
        val datos: DatosDeTarjeta? = null,
    ) : EstadoDeSesionBle

    data object Cerrada : EstadoDeSesionBle
}

internal fun construirCargaSaludo(clavePublica: ByteArray): ByteArray {
    val carga = ByteArray(1 + clavePublica.size)
    carga[0] = PROTOCOLO_BLE_VERSION
    clavePublica.copyInto(carga, 1)
    return carga
}

internal fun extraerClaveDeSaludo(
    mensaje: MensajeReensamblado,
    tipoEsperado: TipoDeMensajeBle,
): Resultado<ByteArray> =
    when {
        mensaje.tipo != tipoEsperado -> falloSesion("tipo_saludo_inesperado")
        mensaje.carga.size != 1 + TAMANO_CLAVE_X25519 -> falloSesion("tamano_saludo_invalido")
        mensaje.carga[0] != PROTOCOLO_BLE_VERSION -> falloSesion("version_ble_no_soportada")
        else -> Resultado.Exito(mensaje.carga.copyOfRange(1, mensaje.carga.size))
    }

internal fun falloSesion(codigo: String): Resultado.Fallo =
    Resultado.Fallo(
        ErrorDeOperacion(
            codigo = codigo,
            mensaje = "No se pudo completar el intercambio Bluetooth.",
        ),
    )
