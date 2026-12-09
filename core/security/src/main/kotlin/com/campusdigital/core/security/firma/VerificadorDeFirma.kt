package com.campusdigital.core.security.firma

/**
 * Verifica que un contenido descargado venga firmado por quien decimos (2.4).
 *
 * Lo usarán el feed y los horarios: ambos descargan archivos que la app debe
 * poder validar aunque el servidor esté comprometido. La implementación no
 * escribe criptografía propia; delega en Tink.
 */
fun interface VerificadorDeFirma {
    /** Devuelve `true` solo si [firma] corresponde a [mensaje]. */
    fun verificar(
        mensaje: ByteArray,
        firma: ByteArray,
    ): Boolean
}
