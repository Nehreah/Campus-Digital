package com.campusdigital.core.domain.perfil

import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pruebas de propiedades del validador de texto común (plan 3.1). */
class ValidadorDeTextoTest {
    @Test
    fun `acepta textos vacios y textos de hasta el maximo`() =
        runTest {
            checkAll(Arb.string(0..20, LETRAS_ESPACIOS)) { texto ->
                assertNull(ValidadorDeTexto.validar(texto, 20))
            }
        }

    @Test
    fun `rechaza textos que superan el maximo`() =
        runTest {
            checkAll(Arb.string(1..20, LETRAS)) { relleno ->
                val texto = relleno + "a".repeat(21)
                val error = ValidadorDeTexto.validar(texto, 20)

                assertEquals("texto_muy_largo", error?.codigo)
            }
        }

    @Test
    fun `rechaza caracteres de control`() {
        listOf("ana\nperez", "ana\tperez", "ana\u0000perez").forEach { texto ->
            assertNotNull(ValidadorDeTexto.validar(texto, 80))
        }
    }

    @Test
    fun `el maximo se mide en caracteres no en bytes`() {
        assertNull(ValidadorDeTexto.validar("ñ".repeat(80), 80))
    }

    private companion object {
        const val LETRAS = "abcdefghijklmnopqrstuvwxyz"
        const val LETRAS_ESPACIOS = "abcdefghijklmnopqrstuvwxyz "
    }
}
