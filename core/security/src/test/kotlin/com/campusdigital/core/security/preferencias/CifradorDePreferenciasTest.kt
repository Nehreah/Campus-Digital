package com.campusdigital.core.security.preferencias

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** Pruebas JVM del cifrado AEAD de preferencias (plan 2.4). */
class CifradorDePreferenciasTest {
    private val cifrador = CifradorDePreferencias(crearAead())

    @Test
    fun `cifra y descifra con la misma clave asociada`() {
        val cifrado = cifrador.cifrar("true", "capturas_bloqueadas")

        assertEquals("true", cifrador.descifrar(cifrado, "capturas_bloqueadas"))
    }

    @Test
    fun `el texto cifrado no revela el valor`() {
        val cifrado = cifrador.cifrar("true", "capturas_bloqueadas")

        assertNotEquals("true", cifrado)
        assertFalse(cifrado.contains("true"))
    }

    @Test
    fun `otra clave asociada no descifra`() {
        val cifrado = cifrador.cifrar("true", "capturas_bloqueadas")

        assertNull(cifrador.descifrar(cifrado, "bloqueo_biometrico"))
    }

    @Test
    fun `un valor corrupto se trata como ausente`() {
        assertNull(cifrador.descifrar("esto no es base64", "capturas_bloqueadas"))
        assertNull(cifrador.descifrar("AAAA", "capturas_bloqueadas"))
    }

    private companion object {
        fun crearAead(): Aead {
            AeadConfig.register()
            return KeysetHandle
                .generateNew(PredefinedAeadParameters.AES256_GCM)
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        }
    }
}
