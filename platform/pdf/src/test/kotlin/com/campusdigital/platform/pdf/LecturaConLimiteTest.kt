package com.campusdigital.platform.pdf

import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Pruebas JVM de los límites del lector (plan 4.2). */
class LecturaConLimiteTest {
    @Test
    fun `copia el contenido cuando cabe en el limite`() {
        val bytes = leerConLimite("contenido".byteInputStream(), maximo = 9)

        assertContentEquals("contenido".toByteArray(), bytes)
    }

    @Test
    fun `acepta un archivo del tamano exacto del limite`() {
        val bytes = leerConLimite(ByteArrayInputStream(ByteArray(16)), maximo = 16)

        assertEquals(16, bytes?.size)
    }

    @Test
    fun `devuelve null en cuanto supera el limite`() {
        val bytes = leerConLimite(ByteArrayInputStream(ByteArray(17)), maximo = 16)

        assertNull(bytes)
    }

    @Test
    fun `un flujo vacio produce un arreglo vacio`() {
        val bytes = leerConLimite(ByteArrayInputStream(ByteArray(0)), maximo = 16)

        assertEquals(0, bytes?.size)
    }

    @Test
    fun `los limites rechazan valores no positivos`() {
        assertFailsWith<IllegalArgumentException> {
            LimitesDePdf(tamanoMaximoBytes = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            LimitesDePdf(paginasMaximas = 0)
        }
        assertFailsWith<IllegalArgumentException> {
            LimitesDePdf(tiempoMaximoMs = 0)
        }
    }
}
