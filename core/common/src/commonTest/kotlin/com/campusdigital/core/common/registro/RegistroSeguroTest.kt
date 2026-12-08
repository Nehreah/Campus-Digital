package com.campusdigital.core.common.registro

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Criterio de aceptación de la fase 2.1: el logger rechaza campos sensibles. */
class RegistroSeguroTest {
    private class DestinoDePrueba : DestinoDeRegistro {
        val entradas = mutableListOf<Triple<NivelRegistro, String, Map<String, String>>>()

        override fun registrar(
            nivel: NivelRegistro,
            evento: String,
            campos: Map<String, String>,
        ) {
            entradas += Triple(nivel, evento, campos)
        }
    }

    private val destino = DestinoDePrueba()
    private val registro = RegistroSeguro(destino)

    private fun ultimoEvento() = destino.entradas.last()

    @Test
    fun `rechaza el valor de un correo`() {
        registro.registrar(
            NivelRegistro.INFO,
            "perfil.editado",
            mapOf("correo" to "ana@univalle.edu.co", "semestre" to "4"),
        )

        val (_, _, campos) = ultimoEvento()
        assertEquals(VALOR_RECHAZADO, campos["correo"])
        assertEquals("4", campos["semestre"])
    }

    @Test
    fun `rechaza claves sensibles con mayusculas acentos o sinonimos`() {
        val claves =
            listOf(
                "TELÉFONO" to "3145551234",
                "Correo institucional" to "luis@univalle.edu.co",
                "cedulaEstudiante" to "1090123456",
                "Nombre de estudiante" to "Luis Pérez",
                "claveAcceso" to "secreta",
                "notasDelPeriodo" to "4.3",
            )

        claves.forEach { (clave, valor) ->
            registro.registrar(NivelRegistro.INFO, "prueba", mapOf(clave to valor))
        }

        claves.forEachIndexed { indice, (clave, _) ->
            val (_, _, campos) = destino.entradas[indice]
            assertEquals(VALOR_RECHAZADO, campos[clave], "Debía rechazar la clave $clave")
        }
    }

    @Test
    fun `rechaza un correo aunque la clave parezca inofensiva`() {
        registro.registrar(
            NivelRegistro.INFO,
            "contacto",
            mapOf("destino" to "ana@univalle.edu.co"),
        )

        val (_, _, campos) = ultimoEvento()
        assertEquals(VALOR_RECHAZADO, campos["destino"])
    }

    @Test
    fun `rechaza un numero largo aunque la clave parezca inofensiva`() {
        registro.registrar(
            NivelRegistro.INFO,
            "contacto",
            mapOf("dato" to "3145551234"),
        )

        val (_, _, campos) = ultimoEvento()
        assertEquals(VALOR_RECHAZADO, campos["dato"])
    }

    @Test
    fun `conserva los campos que no son datos personales`() {
        registro.registrar(
            NivelRegistro.INFO,
            "importacion.completada",
            mapOf("periodo" to "2025-1", "asignaturas" to 8, "origen" to "sira-pdf"),
        )

        val (nivel, evento, campos) = ultimoEvento()
        assertEquals(NivelRegistro.INFO, nivel)
        assertEquals("importacion.completada", evento)
        assertEquals("2025-1", campos["periodo"])
        assertEquals("8", campos["asignaturas"])
        assertEquals("sira-pdf", campos["origen"])
    }

    @Test
    fun `rechaza un identificador que parezca un dato personal`() {
        registro.registrar(NivelRegistro.INFO, "contacto.ana@univalle.edu.co", emptyMap())

        val (_, evento, _) = ultimoEvento()
        assertEquals(EVENTO_RECHAZADO, evento)
    }

    @Test
    fun `la deteccion de claves es conservadora`() {
        assertTrue(RegistroSeguro.esClaveSensible("correo"))
        assertTrue(RegistroSeguro.esClaveSensible("E_MAIL"))
        assertTrue(RegistroSeguro.esClaveSensible("telefonoContacto"))
        assertFalse(RegistroSeguro.esClaveSensible("periodo"))
        assertFalse(RegistroSeguro.esClaveSensible("asignaturas"))
    }
}
