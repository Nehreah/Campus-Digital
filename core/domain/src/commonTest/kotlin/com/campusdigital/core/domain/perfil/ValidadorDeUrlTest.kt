package com.campusdigital.core.domain.perfil

import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pruebas de propiedades del validador de enlaces (plan 3.1). */
class ValidadorDeUrlTest {
    @Test
    fun `acepta https con host y ruta`() =
        runTest {
            checkAll(Arb.string(1..12, LETRAS_Y_NUMEROS)) { host ->
                assertNull(ValidadorDeUrl.validar("https://$host.com/$host"))
            }
        }

    @Test
    fun `acepta el campo vacio`() {
        assertNull(ValidadorDeUrl.validar(""))
        assertNull(ValidadorDeUrl.validar("   "))
    }

    @Test
    fun `acepta mayusculas en el esquema y el host`() {
        assertNull(ValidadorDeUrl.validar("HTTPS://EXAMPLE.COM/ruta"))
    }

    @Test
    fun `rechaza otros esquemas`() {
        assertEquals("url_solo_https", ValidadorDeUrl.validar("http://example.com")?.codigo)
        assertEquals("url_solo_https", ValidadorDeUrl.validar("ftp://example.com")?.codigo)
        assertEquals("url_solo_https", ValidadorDeUrl.validar("javascript:alert(1)")?.codigo)
    }

    @Test
    fun `rechaza hosts sin punto espacios o usuario`() {
        assertNotNull(ValidadorDeUrl.validar("https://example"))
        assertNotNull(ValidadorDeUrl.validar("https://example.com/ruta con espacio"))
        assertNotNull(ValidadorDeUrl.validar("https://ana@example.com"))
        assertNotNull(ValidadorDeUrl.validar("https://-example.com"))
    }

    @Test
    fun `rechaza puertos fuera de rango`() {
        assertNotNull(ValidadorDeUrl.validar("https://example.com:0"))
        assertNotNull(ValidadorDeUrl.validar("https://example.com:65536"))
        assertNotNull(ValidadorDeUrl.validar("https://example.com:abc"))
    }

    @Test
    fun `github exige su dominio`() {
        val dominios = setOf("github.com", "www.github.com")

        assertNull(ValidadorDeUrl.validar("https://github.com/ana", dominios))
        assertNull(ValidadorDeUrl.validar("https://www.github.com/ana", dominios))
        assertEquals(
            "dominio_esperado",
            ValidadorDeUrl.validar("https://gitlab.com/ana", dominios)?.codigo,
        )
    }

    @Test
    fun `youtube acepta sus dominios habituales`() {
        val dominios =
            setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "www.youtu.be")

        assertNull(ValidadorDeUrl.validar("https://youtube.com/@ana", dominios))
        assertNull(ValidadorDeUrl.validar("https://youtu.be/abc123", dominios))
        assertNotNull(ValidadorDeUrl.validar("https://vimeo.com/ana", dominios))
    }

    private companion object {
        const val LETRAS_Y_NUMEROS = "abcdefghijklmnopqrstuvwxyz0123456789"
    }
}
