package com.campusdigital.core.domain.compartir

/** Versión binaria vigente del protocolo de intercambio BLE (plan 8.3 y 8.9). */
const val PROTOCOLO_BLE_VERSION: Byte = 1

/** Identificador de servicio GATT propio de CampusDigital para anunciar y escanear. */
const val UUID_SERVICIO_BLE = "c4d10001-7b2e-4f8a-9c3d-1e2f3a4b5c01"

/** Característica donde el emisor escribe saludos y fragmentos cifrados. */
const val UUID_CARACTERISTICA_ENTRADA_BLE = "c4d10002-7b2e-4f8a-9c3d-1e2f3a4b5c01"

/** Característica donde el receptor notifica su saludo de vuelta. */
const val UUID_CARACTERISTICA_SALIDA_BLE = "c4d10003-7b2e-4f8a-9c3d-1e2f3a4b5c01"

/** Tamaño fijo en bytes de una clave pública o privada X25519. */
const val TAMANO_CLAVE_X25519 = 32

/** Cantidad de dígitos decimales del código visual anti-intermediario. */
const val LONGITUD_CODIGO_CONFIRMACION = 6

/** MTU mínimo del estándar BLE (deja 20 bytes útiles tras la cabecera ATT). */
const val MTU_MINIMO_BLE = 23

/** Sobrecarga de la cabecera ATT en escrituras y notificaciones GATT. */
const val CABECERA_ATT_BLE = 3

/** MTU máximo útil para evitar paquetes sobredimensionados en Android. */
const val MTU_MAXIMO_UTILES_BLE = 515

/** Límite superior de una carga reensamblada antes de descifrar. */
const val TAMANO_MAXIMO_CARGA_BLE = 8192

/** Tiempo máximo durante el cual el receptor permanece visible al pulsar «Recibir». */
const val TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS = 60

private const val ETIQUETA_TRANSCRITO_BLE = "CampusDigital-BLE-v1"

/**
 * Construye los datos autenticados compartidos por emisor y receptor.
 *
 * Fija el orden `(clavePublicaEmisor, clavePublicaReceptor)` para ligar el
 * código visual y el cifrado AEAD al intercambio exacto entre ambos teléfonos.
 */
fun construirTranscritoBle(
    clavePublicaEmisor: ByteArray,
    clavePublicaReceptor: ByteArray,
): ByteArray {
    val etiqueta = ETIQUETA_TRANSCRITO_BLE.encodeToByteArray()
    val salida = ByteArray(etiqueta.size + clavePublicaEmisor.size + clavePublicaReceptor.size)
    etiqueta.copyInto(salida, 0)
    clavePublicaEmisor.copyInto(salida, etiqueta.size)
    clavePublicaReceptor.copyInto(salida, etiqueta.size + clavePublicaEmisor.size)
    return salida
}
