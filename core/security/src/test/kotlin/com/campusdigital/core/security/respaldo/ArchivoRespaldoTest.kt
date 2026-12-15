package com.campusdigital.core.security.respaldo

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertNull

class ArchivoRespaldoTest {
    private val frase = "frase de prueba extensa".toCharArray()
    private val dato = "Información sintética de prueba".toByteArray()
    private fun crear(): ByteArray = ByteArrayOutputStream().also { out ->
        ArchivoRespaldo.escribir(out, frase) { it.registro(dato); it.registro(byteArrayOf(1, 2, 3)) }
    }.toByteArray()
    private fun verificar(bytes: ByteArray, secreto: CharArray = frase) {
        ArchivoRespaldo.leer(ByteArrayInputStream(bytes), secreto) {
            assertContentEquals(dato, it.registro())
            assertContentEquals(byteArrayOf(1, 2, 3), it.registro())
            assertNull(it.registro())
        }
    }
    @Test fun idaYVuelta() = verificar(crear())
    @Test fun salYNonceAleatorios() { assertFalse(crear().contentEquals(crear())) }
    @Test fun claveIncorrecta() { assertFails { verificar(crear(), "otra frase diferente".toCharArray()) } }
    @Test fun alteracion() { assertFails { verificar(crear().also { it[45] = (it[45].toInt() xor 1).toByte() }) } }
    @Test fun truncado() { val b = crear(); assertFails { verificar(b.copyOf(b.size - 1)) } }
    @Test fun datosAdicionales() { assertFails { verificar(crear() + byteArrayOf(1)) } }
    @Test fun cabeceraInvalida() { assertFails { verificar(crear().also { it[0] = 0 }) } }
    @Test fun longitudAbusiva() { assertFails { verificar(crear().also { it[32] = 127 }) } }
    @Test fun registrosSobrantes() {
        assertFails { ArchivoRespaldo.leer(ByteArrayInputStream(crear()), frase) { it.registro() } }
    }
    @Test fun fragmentoMaximo() {
        val fragmento = ByteArray(ArchivoRespaldo.MAX_REGISTRO) { (it % 251).toByte() }
        val out = ByteArrayOutputStream()
        ArchivoRespaldo.escribir(out, frase) { it.registro(fragmento) }
        ArchivoRespaldo.leer(ByteArrayInputStream(out.toByteArray()), frase) { assertContentEquals(fragmento, it.registro()) }
    }
}
