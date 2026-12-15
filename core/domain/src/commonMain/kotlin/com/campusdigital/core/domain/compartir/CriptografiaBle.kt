package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.Resultado

/**
 * Par efímero X25519 generado solo para una sesión BLE (plan 8.3).
 *
 * Se descarta al cerrar la sesión; nunca se persiste en disco ni se reutiliza.
 */
class ParDeClavesX25519(
    val clavePrivada: ByteArray,
    val clavePublica: ByteArray,
) {
    /** Sobrescribe la clave privada en memoria cuando la sesión termina. */
    fun limpiar() {
        clavePrivada.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ParDeClavesX25519) return false
        return clavePrivada.contentEquals(other.clavePrivada) &&
            clavePublica.contentEquals(other.clavePublica)
    }

    override fun hashCode(): Int = 31 * clavePrivada.contentHashCode() + clavePublica.contentHashCode()
}

/**
 * Material derivado del intercambio X25519: clave simétrica AEAD y código visual.
 */
class ClavesDeSesionBle(
    val claveAead: ByteArray,
    val codigoConfirmacion: String,
) {
    /** Borra la clave simétrica en memoria al finalizar o cancelar el intercambio. */
    fun limpiar() {
        claveAead.fill(0)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ClavesDeSesionBle) return false
        return claveAead.contentEquals(other.claveAead) &&
            codigoConfirmacion == other.codigoConfirmacion
    }

    override fun hashCode(): Int = 31 * claveAead.contentHashCode() + codigoConfirmacion.hashCode()
}

/**
 * Contrato criptográfico del protocolo BLE (plan 8.3).
 *
 * El dominio define las operaciones en Kotlin puro; la implementación real vive
 * en `:core:security` respaldada por Tink (X25519, HKDF-SHA256 y AEAD).
 */
interface CriptografiaBle {
    /** Genera un par efímero X25519 fresco para el saludo. */
    fun generarParEfimero(): ParDeClavesX25519

    /**
     * Calcula el secreto compartido y deriva clave AEAD + código de 6 dígitos.
     *
     * [esEmisor] fija el orden canónico de las claves públicas en el transcrito
     * para que emisor y receptor obtengan exactamente el mismo resultado.
     */
    fun derivarSesion(
        clavePrivadaPropia: ByteArray,
        clavePublicaPropia: ByteArray,
        clavePublicaPar: ByteArray,
        esEmisor: Boolean,
    ): Resultado<ClavesDeSesionBle>

    /** Cifra y autentica [datosPlanos] ligados a [datosAutenticados]. */
    fun cifrar(
        claveAead: ByteArray,
        datosPlanos: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray>

    /** Descifra y verifica autenticidad; cualquier alteración devuelve fallo. */
    fun descifrar(
        claveAead: ByteArray,
        datosCifrados: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray>
}
