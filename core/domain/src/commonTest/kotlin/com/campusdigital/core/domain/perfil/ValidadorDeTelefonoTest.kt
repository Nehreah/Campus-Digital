package com.campusdigital.core.domain.perfil

import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pruebas de propiedades del validador de teléfono (plan 3.1). */
class ValidadorDeTelefonoTest {
    @Test
    fun `acepta numeros de 7 a 15 digitos con o sin prefijo`() =
        runTest {
            checkAll(Arb.string(6..14, DIGITOS)) { resto ->
                val numero = "5$resto"
                assertNull(ValidadorDeTelefono.validar(numero))
                assertNull(ValidadorDeTelefono.validar("+$numero"))
            }
        }

    @Test
    fun `acepta separadores comunes`() {
        assertNull(ValidadorDeTelefono.validar("+57 314-555-1234"))
        assertNull(ValidadorDeTelefono.validar("(314) 555.1234"))
    }

    @Test
    fun `acepta el campo vacio`() {
        assertNull(ValidadorDeTelefono.validar(""))
        assertNull(ValidadorDeTelefono.validar("   "))
    }

    @Test
    fun `rechaza letras y signos raros`() =
        runTest {
            checkAll(Arb.string(1..20, LETRAS)) { texto ->
                assertNotNull(ValidadorDeTelefono.validar(texto))
            }
        }

    @Test
    fun `rechaza longitudes fuera del rango internacional`() {
        assertNotNull(ValidadorDeTelefono.validar("123456"))
        assertNotNull(ValidadorDeTelefono.validar("1".repeat(16)))
        assertNotNull(ValidadorDeTelefono.validar("++573145551234"))
    }

    private companion object {
        const val DIGITOS = "0123456789"
        const val LETRAS = "abcdefghijklmnopqrstuvwxyz"
    }
}
