package com.campusdigital.core.security.compartir

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.ClavesDeSesionBle
import com.campusdigital.core.domain.compartir.CriptografiaBle
import com.campusdigital.core.domain.compartir.LONGITUD_CODIGO_CONFIRMACION
import com.campusdigital.core.domain.compartir.ParDeClavesX25519
import com.campusdigital.core.domain.compartir.TAMANO_CLAVE_X25519
import com.campusdigital.core.domain.compartir.construirTranscritoBle
import com.google.crypto.tink.subtle.ChaCha20Poly1305
import com.google.crypto.tink.subtle.Hkdf
import com.google.crypto.tink.subtle.X25519
import java.security.GeneralSecurityException

/**
 * Implementación Tink del protocolo criptográfico BLE (plan 8.3 y 8.9).
 *
 * Usa X25519 efímero para acordar el secreto compartido, HKDF-SHA256 ligado al
 * transcrito `(claveEmisor, claveReceptor)` para derivar la clave simétrica y
 * el código visual de 6 dígitos, y ChaCha20-Poly1305 como AEAD.
 */
class CriptografiaBleTink : CriptografiaBle {
    override fun generarParEfimero(): ParDeClavesX25519 {
        val privada = X25519.generatePrivateKey()
        val publica = X25519.publicFromPrivate(privada)
        return ParDeClavesX25519(clavePrivada = privada, clavePublica = publica)
    }

    override fun derivarSesion(
        clavePrivadaPropia: ByteArray,
        clavePublicaPropia: ByteArray,
        clavePublicaPar: ByteArray,
        esEmisor: Boolean,
    ): Resultado<ClavesDeSesionBle> {
        if (!clavesValidas(clavePrivadaPropia, clavePublicaPropia, clavePublicaPar)) {
            return falloBle("clave_x25519_invalida")
        }
        val claveEmisor = if (esEmisor) clavePublicaPropia else clavePublicaPar
        val claveReceptor = if (esEmisor) clavePublicaPar else clavePublicaPropia
        val transcrito = construirTranscritoBle(claveEmisor, claveReceptor)

        return derivarConTink(clavePrivadaPropia, clavePublicaPar, transcrito)
    }

    override fun cifrar(
        claveAead: ByteArray,
        datosPlanos: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> {
        if (claveAead.size != TAMANO_CLAVE_AEAD) return falloBle("clave_aead_invalida")
        return try {
            Resultado.Exito(ChaCha20Poly1305(claveAead).encrypt(datosPlanos, datosAutenticados))
        } catch (_: GeneralSecurityException) {
            falloBle("cifrado_ble_fallido")
        }
    }

    override fun descifrar(
        claveAead: ByteArray,
        datosCifrados: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> {
        if (claveAead.size != TAMANO_CLAVE_AEAD) return falloBle("clave_aead_invalida")
        return try {
            Resultado.Exito(ChaCha20Poly1305(claveAead).decrypt(datosCifrados, datosAutenticados))
        } catch (_: GeneralSecurityException) {
            falloBle("descifrado_ble_fallido")
        }
    }

    private fun derivarConTink(
        clavePrivadaPropia: ByteArray,
        clavePublicaPar: ByteArray,
        transcrito: ByteArray,
    ): Resultado<ClavesDeSesionBle> {
        var secreto: ByteArray? = null
        return try {
            secreto = X25519.computeSharedSecret(clavePrivadaPropia, clavePublicaPar)
            if (secreto.all { it == 0.toByte() }) {
                falloBle("secreto_x25519_nulo")
            } else {
                val claveAead = Hkdf.computeHkdf(ALGORITMO_HKDF, secreto, transcrito, INFO_CLAVE, TAMANO_CLAVE_AEAD)
                val semillaCodigo =
                    Hkdf.computeHkdf(ALGORITMO_HKDF, secreto, transcrito, INFO_CODIGO, TAMANO_SEMILLA_CODIGO)
                Resultado.Exito(
                    ClavesDeSesionBle(
                        claveAead = claveAead,
                        codigoConfirmacion = formatearCodigo(semillaCodigo),
                    ),
                )
            }
        } catch (_: GeneralSecurityException) {
            falloBle("acuerdo_x25519_fallido")
        } finally {
            secreto?.fill(0)
        }
    }

    private fun clavesValidas(
        privada: ByteArray,
        publicaPropia: ByteArray,
        publicaPar: ByteArray,
    ): Boolean =
        privada.size == TAMANO_CLAVE_X25519 &&
            publicaPropia.size == TAMANO_CLAVE_X25519 &&
            publicaPar.size == TAMANO_CLAVE_X25519

    private fun formatearCodigo(bytes: ByteArray): String {
        val entero =
            ((bytes[0].toInt() and MASCARA_SIGNO) shl 24) or
                ((bytes[1].toInt() and MASCARA_BYTE) shl 16) or
                ((bytes[2].toInt() and MASCARA_BYTE) shl 8) or
                (bytes[3].toInt() and MASCARA_BYTE)
        return (entero % MODULO_CODIGO).toString().padStart(LONGITUD_CODIGO_CONFIRMACION, '0')
    }

    private fun falloBle(codigo: String): Resultado.Fallo =
        Resultado.Fallo(
            ErrorDeOperacion(
                codigo = codigo,
                mensaje = "No se pudo asegurar la sesión Bluetooth.",
            ),
        )

    private companion object {
        const val ALGORITMO_HKDF = "HMACSHA256"
        const val TAMANO_CLAVE_AEAD = 32
        const val TAMANO_SEMILLA_CODIGO = 4
        const val MASCARA_SIGNO = 0x7F
        const val MASCARA_BYTE = 0xFF
        const val MODULO_CODIGO = 1_000_000
        val INFO_CLAVE = "clave-sesion".encodeToByteArray()
        val INFO_CODIGO = "codigo-confirmacion".encodeToByteArray()
    }
}
