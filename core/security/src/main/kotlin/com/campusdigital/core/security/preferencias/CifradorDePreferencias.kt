package com.campusdigital.core.security.preferencias

import com.google.crypto.tink.Aead
import java.security.GeneralSecurityException
import java.util.Base64

/**
 * Cifra los valores de las preferencias con AEAD de Tink (plan 2.4).
 *
 * Cada valor se cifra con la clave asociada ([clave]), que se pasa como datos
 * autenticados adicionales. Así, aunque alguien intercambie dos textos cifrados
 * dentro del archivo de DataStore, el descifrado falla: el valor no se puede
 * mover de una preferencia a otra sin detectarlo.
 */
class CifradorDePreferencias(
    private val aead: Aead,
) {
    fun cifrar(
        texto: String,
        clave: String,
    ): String {
        val cifrado = aead.encrypt(texto.toByteArray(Charsets.UTF_8), clave.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(cifrado)
    }

    /**
     * Devuelve `null` si el valor está corrupto o fue cifrado con otra clave.
     * La preferencia se trata entonces como ausente y se usa su valor por
     * defecto; la app no debe romperse por un archivo manipulado.
     */
    @Suppress("SwallowedException")
    fun descifrar(
        cifrado: String,
        clave: String,
    ): String? {
        val datos = base64Decodificar(cifrado) ?: return null
        return try {
            String(aead.decrypt(datos, clave.toByteArray(Charsets.UTF_8)), Charsets.UTF_8)
        } catch (error: GeneralSecurityException) {
            null
        }
    }

    @Suppress("SwallowedException")
    private fun base64Decodificar(texto: String): ByteArray? =
        try {
            Base64.getDecoder().decode(texto)
        } catch (error: IllegalArgumentException) {
            null
        }
}
