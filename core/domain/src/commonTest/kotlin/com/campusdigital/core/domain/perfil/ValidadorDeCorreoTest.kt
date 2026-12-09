package com.campusdigital.core.domain.perfil

import io.kotest.property.Arb
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pruebas de propiedades del validador de correo (plan 3.1). */
class ValidadorDeCorreoTest {
    @Test
    fun `acepta correos bien formados`() =
        runTest {
            checkAll(
                Arb.string(1..12, LETRAS_Y_NUMEROS),
                Arb.string(1..12, LETRAS_Y_NUMEROS),
            ) { local, dominio ->
                assertNull(ValidadorDeCorreo.validar("$local@$dominio.com"))
            }
        }

    @Test
    fun `acepta el campo vacio`() {
        assertNull(ValidadorDeCorreo.validar(""))
        assertNull(ValidadorDeCorreo.validar("   "))
    }

    @Test
    fun `rechaza un correo sin arroba`() =
        runTest {
            checkAll(Arb.string(1..20, LETRAS_NUMEROS_Y_PUNTO)) { texto ->
                assertNotNull(ValidadorDeCorreo.validar(texto))
            }
        }

    @Test
    fun `rechaza un dominio sin punto`() {
        assertNotNull(ValidadorDeCorreo.validar("ana@univalle"))
    }

    @Test
    fun `rechaza espacios y arrobas dobles`() {
        assertNotNull(ValidadorDeCorreo.validar("ana @univalle.edu.co"))
        assertNotNull(ValidadorDeCorreo.validar("ana@@univalle.edu.co"))
    }

    @Test
    fun `rechaza puntos al inicio al final o seguidos en la parte local`() {
        assertNotNull(ValidadorDeCorreo.validar(".ana@univalle.edu.co"))
        assertNotNull(ValidadorDeCorreo.validar("ana.@univalle.edu.co"))
        assertNotNull(ValidadorDeCorreo.validar("an..a@univalle.edu.co"))
    }

    private companion object {
        const val LETRAS_Y_NUMEROS = "abcdefghijklmnopqrstuvwxyz0123456789"
        const val LETRAS_NUMEROS_Y_PUNTO = "abcdefghijklmnopqrstuvwxyz0123456789."
    }
}
