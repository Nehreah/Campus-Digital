package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import java.math.BigInteger
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPrivateKey
import java.security.interfaces.EdECPublicKey
import java.security.spec.EdECPoint
import java.security.spec.EdECPrivateKeySpec
import java.security.spec.EdECPublicKeySpec
import java.security.spec.NamedParameterSpec
import java.util.Base64
import java.util.HexFormat

/**
 * Par de claves Ed25519 en formato crudo compatible con Tink (plan 9.2).
 */
class ParClavesEd25519(
    val privadaCruda: ByteArray,
    val publicaCruda: ByteArray,
) {
    val privadaHex: String get() = HexFormat.of().formatHex(privadaCruda)
    val publicaHex: String get() = HexFormat.of().formatHex(publicaCruda)
}

/**
 * Firma y verifica bytes con Ed25519 estándar del JDK 21 (RFC 8032).
 *
 * Produce firmas crudas de 64 bytes y claves públicas de 32 bytes idénticas a
 * las que consume `VerificadorEd25519` (Google Tink) dentro de la app.
 */
object ClavesEd25519Jvm {
    const val TAMANO_CLAVE = 32
    const val TAMANO_FIRMA = 64
    private const val ALGORITMO = "Ed25519"

    fun generarPar(): ParClavesEd25519 {
        val generador = KeyPairGenerator.getInstance(ALGORITMO)
        generador.initialize(NamedParameterSpec.ED25519)
        val par = generador.generateKeyPair()
        val privada = (par.private as EdECPrivateKey).bytes.orElseThrow()
        val publica = aBytesCrudos(par.public as EdECPublicKey)
        return ParClavesEd25519(privadaCruda = privada, publicaCruda = publica)
    }

    fun decodificarClave(texto: String): Resultado<ByteArray> {
        val limpio = texto.trim()
        val bytes =
            when {
                limpio.length == TAMANO_CLAVE * 2 && limpio.all { it.isHex() } ->
                    runCatching { HexFormat.of().parseHex(limpio) }.getOrNull()
                else -> runCatching { Base64.getDecoder().decode(limpio) }.getOrNull()
            }
        return if (bytes == null || bytes.size != TAMANO_CLAVE) {
            fallo("clave_invalida", "La clave Ed25519 debe medir 32 bytes en hexadecimal o Base64.")
        } else {
            Resultado.Exito(bytes)
        }
    }

    fun firmar(
        mensaje: ByteArray,
        privadaCruda: ByteArray,
    ): Resultado<ByteArray> {
        if (privadaCruda.size != TAMANO_CLAVE) {
            return fallo("clave_privada_invalida", "La clave privada Ed25519 debe medir 32 bytes.")
        }
        return try {
            val fabrica = KeyFactory.getInstance(ALGORITMO)
            val llave = fabrica.generatePrivate(EdECPrivateKeySpec(NamedParameterSpec.ED25519, privadaCruda))
            val firmador = Signature.getInstance(ALGORITMO)
            firmador.initSign(llave)
            firmador.update(mensaje)
            Resultado.Exito(firmador.sign())
        } catch (_: GeneralSecurityException) {
            fallo("firma_fallida", "No se pudo firmar el archivo del feed.")
        }
    }

    fun verificar(
        mensaje: ByteArray,
        firma: ByteArray,
        publicaCruda: ByteArray,
    ): Boolean {
        if (firma.size != TAMANO_FIRMA || publicaCruda.size != TAMANO_CLAVE) return false
        return try {
            val llave = desdeBytesCrudos(publicaCruda)
            val verificador = Signature.getInstance(ALGORITMO)
            verificador.initVerify(llave)
            verificador.update(mensaje)
            verificador.verify(firma)
        } catch (_: GeneralSecurityException) {
            false
        }
    }

    fun codificarFirmaBase64(firma: ByteArray): String = Base64.getEncoder().encodeToString(firma)

    fun decodificarFirmaBase64(texto: String): Resultado<ByteArray> {
        val firma = runCatching { Base64.getDecoder().decode(texto.trim()) }.getOrNull()
        return if (firma == null || firma.size != TAMANO_FIRMA) {
            fallo("firma_invalida", "La firma Ed25519 en Base64 debe medir 64 bytes.")
        } else {
            Resultado.Exito(firma)
        }
    }

    private fun aBytesCrudos(clave: EdECPublicKey): ByteArray {
        val salida = ByteArray(TAMANO_CLAVE)
        val yBigEndian = clave.point.y.toByteArray()
        val desde = if (yBigEndian.size > TAMANO_CLAVE) yBigEndian.size - TAMANO_CLAVE else 0
        var destino = 0
        for (i in yBigEndian.lastIndex downTo desde) {
            salida[destino++] = yBigEndian[i]
        }
        if (clave.point.isXOdd) {
            salida[TAMANO_CLAVE - 1] = (salida[TAMANO_CLAVE - 1].toInt() or 0x80).toByte()
        }
        return salida
    }

    private fun desdeBytesCrudos(publicaCruda: ByteArray): EdECPublicKey {
        val xImpar = (publicaCruda[TAMANO_CLAVE - 1].toInt() and 0x80) != 0
        val littleEndian =
            publicaCruda.copyOf().apply {
                this[TAMANO_CLAVE - 1] = (this[TAMANO_CLAVE - 1].toInt() and 0x7F).toByte()
            }
        val y = BigInteger(1, littleEndian.reversedArray())
        val spec = EdECPublicKeySpec(NamedParameterSpec.ED25519, EdECPoint(xImpar, y))
        return KeyFactory.getInstance(ALGORITMO).generatePublic(spec) as EdECPublicKey
    }

    private fun Char.isHex(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
}
