package com.campusdigital.core.security.firma

import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPublicKey
import java.security.spec.NamedParameterSpec
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Vector de prueba de RFC 8032, sección 7.1 (Ed25519).
 *
 * La aceptación de la fase 2.4 pide un vector válido y uno inválido; aquí se
 * cubren además el mensaje alterado, la clave pública de tamaño incorrecto y
 * la verificación cruzada con una firma emitida por JDK Ed25519 (`feedctl`).
 */
class VerificadorEd25519Test {
    private val verificador = VerificadorEd25519(CLAVE_PUBLICA)

    @Test
    fun `acepta el vector valido de RFC 8032`() {
        assertTrue(verificador.verificar(MENSAJE_VACIO, FIRMA_VALIDA))
    }

    @Test
    fun `rechaza una firma alterada`() {
        val alterada =
            FIRMA_VALIDA.copyOf().also { firma ->
                firma[0] = (firma[0].toInt() xor 0x01).toByte()
            }

        assertFalse(verificador.verificar(MENSAJE_VACIO, alterada))
    }

    @Test
    fun `rechaza el mismo vector si cambia el mensaje`() {
        assertFalse(verificador.verificar("otro contenido".toByteArray(), FIRMA_VALIDA))
    }

    @Test
    fun `rechaza una firma de tamano incorrecto`() {
        assertFalse(verificador.verificar(MENSAJE_VACIO, FIRMA_VALIDA.copyOf(63)))
    }

    @Test
    fun `exige una clave publica de 32 bytes`() {
        assertFailsWith<IllegalArgumentException> {
            VerificadorEd25519(ByteArray(31))
        }
    }

    @Test
    fun `verifica una firma generada con Ed25519 del JDK como en feedctl`() {
        val generador = KeyPairGenerator.getInstance("Ed25519").apply { initialize(NamedParameterSpec.ED25519) }
        val par = generador.generateKeyPair()
        val mensaje = "{\"schema\":1,\"version\":1}".encodeToByteArray()
        val firmador = Signature.getInstance("Ed25519")
        firmador.initSign(par.private)
        firmador.update(mensaje)
        val firma = firmador.sign()

        val pub = par.public as EdECPublicKey
        val publicaCruda = ByteArray(32)
        val yBe = pub.point.y.toByteArray()
        val desde = if (yBe.size > 32) yBe.size - 32 else 0
        var idx = 0
        for (i in yBe.lastIndex downTo desde) publicaCruda[idx++] = yBe[i]
        if (pub.point.isXOdd) publicaCruda[31] = (publicaCruda[31].toInt() or 0x80).toByte()

        assertTrue(VerificadorEd25519(publicaCruda).verificar(mensaje, firma))
    }

    private companion object {
        fun hex(texto: String): ByteArray = texto.chunked(2).map { byte -> byte.toInt(16).toByte() }.toByteArray()

        val CLAVE_PUBLICA =
            hex(
                "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            )
        val FIRMA_VALIDA =
            hex(
                "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                    "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b",
            )
        val MENSAJE_VACIO = ByteArray(0)
    }
}
