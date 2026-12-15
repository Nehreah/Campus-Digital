package com.campusdigital.core.security.compartir

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.domain.compartir.LONGITUD_CODIGO_CONFIRMACION
import com.campusdigital.core.domain.compartir.MTU_MINIMO_BLE
import com.campusdigital.core.domain.compartir.SesionEmisorBle
import com.campusdigital.core.domain.compartir.SesionReceptorBle
import com.campusdigital.core.domain.compartir.TAMANO_CLAVE_X25519
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import com.google.crypto.tink.subtle.Hkdf
import com.google.crypto.tink.subtle.X25519
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/**
 * Vectores de prueba criptográficos para el protocolo BLE (plan 8.3).
 *
 * Incluye los vectores de prueba de RFC 7748 sección 6.1 para X25519 y valida
 * la derivación HKDF-SHA256, el código de 6 dígitos y AEAD ChaCha20-Poly1305.
 */
class CriptografiaBleTinkTest {
    private val criptografia = CriptografiaBleTink()

    @Test
    fun `reproduce el vector oficial de X25519 de RFC 7748 seccion 6_1`() {
        val privadaAlice = hex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a")
        val publicaAliceEsperada = hex("8520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a")
        val privadaBob = hex("5dab087e624a8a4b79e17f8b83800ee66f3bb1292618b6fd1c2f8b27ff88e0eb")
        val publicaBobEsperada = hex("de9edb7d7b7dc1b4d35b61c2ece435373f8343c85b78674dadfc7e146f882b4f")
        val secretoEsperado = hex("4a5d9d5ba4ce2de1728e3bf480350f25e07e21c947d19e3376f09b3c1e161742")

        assertContentEquals(publicaAliceEsperada, X25519.publicFromPrivate(privadaAlice))
        assertContentEquals(publicaBobEsperada, X25519.publicFromPrivate(privadaBob))
        assertContentEquals(secretoEsperado, X25519.computeSharedSecret(privadaAlice, publicaBobEsperada))

        val sesionEmisor =
            assertIs<Resultado.Exito<*>>(
                criptografia.derivarSesion(privadaAlice, publicaAliceEsperada, publicaBobEsperada, esEmisor = true),
            )
        val sesionReceptor =
            assertIs<Resultado.Exito<*>>(
                criptografia.derivarSesion(privadaBob, publicaBobEsperada, publicaAliceEsperada, esEmisor = false),
            )

        assertEquals(sesionEmisor.valor, sesionReceptor.valor)

        val transcrito =
            "CampusDigital-BLE-v1".encodeToByteArray() + publicaAliceEsperada + publicaBobEsperada
        val claveEsperada =
            Hkdf.computeHkdf("HMACSHA256", secretoEsperado, transcrito, "clave-sesion".encodeToByteArray(), 32)
        val clavesEmisor =
            (
                criptografia.derivarSesion(
                    privadaAlice,
                    publicaAliceEsperada,
                    publicaBobEsperada,
                    esEmisor = true,
                ) as Resultado.Exito
            ).valor
        assertContentEquals(claveEsperada, clavesEmisor.claveAead)
        assertEquals(LONGITUD_CODIGO_CONFIRMACION, clavesEmisor.codigoConfirmacion.length)
    }

    @Test
    fun `rechaza clave publica nula o de longitud invalida`() {
        val par = criptografia.generarParEfimero()
        val ceros = ByteArray(TAMANO_CLAVE_X25519)
        assertIs<Resultado.Fallo>(
            criptografia.derivarSesion(par.clavePrivada, par.clavePublica, ceros, esEmisor = true),
        )
        assertIs<Resultado.Fallo>(
            criptografia.derivarSesion(par.clavePrivada, par.clavePublica, ByteArray(31), esEmisor = true),
        )
    }

    @Test
    fun `AEAD cifra, autentica y rechaza alteraciones de texto o transcrito`() {
        val parA = criptografia.generarParEfimero()
        val parB = criptografia.generarParEfimero()
        val sesionA =
            (
                criptografia.derivarSesion(
                    parA.clavePrivada,
                    parA.clavePublica,
                    parB.clavePublica,
                    true,
                ) as Resultado.Exito
            ).valor
        val sesionB =
            (
                criptografia.derivarSesion(
                    parB.clavePrivada,
                    parB.clavePublica,
                    parA.clavePublica,
                    false,
                ) as Resultado.Exito
            ).valor

        val plano = "Tarjeta de prueba".encodeToByteArray()
        val aad = "CampusDigital-BLE-v1".encodeToByteArray()
        val cifrado = assertIs<Resultado.Exito<ByteArray>>(criptografia.cifrar(sesionA.claveAead, plano, aad)).valor

        val descifrado =
            assertIs<Resultado.Exito<ByteArray>>(criptografia.descifrar(sesionB.claveAead, cifrado, aad)).valor
        assertContentEquals(plano, descifrado)

        val alterado = cifrado.copyOf().apply { this[lastIndex] = (this[lastIndex].toInt() xor 0x01).toByte() }
        assertIs<Resultado.Fallo>(criptografia.descifrar(sesionB.claveAead, alterado, aad))
        assertIs<Resultado.Fallo>(criptografia.descifrar(sesionB.claveAead, cifrado, "otro-aad".encodeToByteArray()))
        assertIs<Resultado.Fallo>(criptografia.descifrar(ByteArray(32) { 9 }, cifrado, aad))
    }

    @Test
    fun `sesion completa con Tink a MTU minimo protege los campos ocultos`() {
        val emisor = SesionEmisorBle(criptografia, MTU_MINIMO_BLE)
        val receptor = SesionReceptorBle(criptografia, MTU_MINIMO_BLE)

        val saludo = (emisor.iniciarSaludo() as Resultado.Exito).valor
        val respuesta = saludo.mapNotNull { (receptor.recibirFragmentoSaludo(it) as Resultado.Exito).valor }.single()
        val codigo = respuesta.mapNotNull { (emisor.recibirFragmentoSaludo(it) as Resultado.Exito).valor }.single()

        assertEquals(receptor.codigoConfirmacion(), codigo)
        assertNotEquals("", codigo)
        emisor.confirmarCodigo()
        receptor.confirmarCodigo()

        val perfil =
            Perfil(
                nombre = "Daniel",
                apellido = "Pérez",
                carrera = "Ingeniería Electrónica",
                codigo = "202455555",
                correo = "daniel@correounivalle.edu.co",
                telefono = "+573150001122",
                semestre = 4,
                tarjeta = PreferenciasTarjeta(mostrarCorreo = false, mostrarTelefono = false),
            )
        val paquetes = (emisor.prepararEnvioTarjeta(perfil) as Resultado.Exito).valor
        val recibido =
            paquetes.mapNotNull { (receptor.recibirFragmentoTarjeta(it) as Resultado.Exito).valor }.single()

        assertEquals(
            DatosDeTarjeta(
                nombre = "Daniel",
                apellido = "Pérez",
                carrera = "Ingeniería Electrónica",
                codigo = "202455555",
                correo = null,
                telefono = null,
                semestre = 4,
            ),
            recibido,
        )
        assertNull(recibido.correo)
        assertNull(recibido.telefono)
    }

    private fun hex(texto: String): ByteArray = texto.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
