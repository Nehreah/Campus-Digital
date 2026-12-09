package com.campusdigital.core.security.firma

import com.google.crypto.tink.subtle.Ed25519Verify
import java.security.GeneralSecurityException

/**
 * Verificador Ed25519 reutilizable (plan 2.4).
 *
 * La clave pública se fija al construir el verificador: el feed tendrá la suya
 * y los horarios la suya, sin compartir estado. Una firma inválida se traduce a
 * `false`; no se propaga la excepción para que quien llama no tenga que
 * distinguir entre «firma mala» y «error de formato».
 */
class VerificadorEd25519(
    clavePublica: ByteArray,
) : VerificadorDeFirma {
    private val verificador: Ed25519Verify

    init {
        require(clavePublica.size == TAMANO_CLAVE_PUBLICA) {
            "La clave pública Ed25519 debe medir $TAMANO_CLAVE_PUBLICA bytes."
        }
        verificador = Ed25519Verify(clavePublica)
    }

    @Suppress("SwallowedException")
    override fun verificar(
        mensaje: ByteArray,
        firma: ByteArray,
    ): Boolean {
        if (firma.size != TAMANO_FIRMA) {
            return false
        }
        return try {
            verificador.verify(firma, mensaje)
            true
        } catch (error: GeneralSecurityException) {
            false
        }
    }

    private companion object {
        const val TAMANO_CLAVE_PUBLICA = 32
        const val TAMANO_FIRMA = 64
    }
}
