package com.campusdigital.core.common.resultado

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ResultadoTest {
    private val exito: Resultado<Int> = Resultado.Exito(4)
    private val fallo: Resultado<Int> =
        Resultado.Fallo(ErrorDeOperacion("sin_datos", "No hay datos todavía."))

    @Test
    fun `map transforma solo el exito`() {
        val doblado = exito.map { valor -> valor * 2 }
        val dobladoDelFallo = fallo.map { valor -> valor * 2 }

        assertEquals(8, doblado.valorO(-1))
        assertEquals(-1, dobladoDelFallo.valorO(-1))
    }

    @Test
    fun `enExito ejecuta la accion solo en el exito`() {
        var visto = 0
        exito.enExito { valor -> visto = valor }
        fallo.enExito { valor -> visto = valor }

        assertEquals(4, visto)
    }

    @Test
    fun `enFallo recibe el codigo del error`() {
        var codigo = ""
        fallo.enFallo { error -> codigo = error.codigo }
        exito.enFallo { error -> codigo = error.codigo }

        assertEquals("sin_datos", codigo)
    }

    @Test
    fun `el fallo no arrastra datos personales`() {
        val error = assertIs<Resultado.Fallo>(fallo).error

        assertEquals("No hay datos todavía.", error.mensaje)
        assertTrue(error.codigo.isNotBlank())
    }
}
