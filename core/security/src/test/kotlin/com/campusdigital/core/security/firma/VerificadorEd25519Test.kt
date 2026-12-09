package com.campusdigital.core.security.firma

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Vector de prueba de RFC 8032, sección 7.1 (Ed25519).
 *
 * La aceptación de la fase 2.4 pide un vector válido y uno inválido; aquí se
 * cubren además el mensaje alterado y la clave pública de tamaño incorrecto.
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
