package com.campusdigital.platform.share

import com.campusdigital.core.model.Perfil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Pruebas JVM de la tarjeta de contacto (plan 8.2).
 *
 * Comprueban que la vCard respeta los interruptores de privacidad, escapa los
 * caracteres especiales y cumple el límite de línea de RFC 2426.
 */
class TarjetaDeContactoTest {
    private val perfilCompleto =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            telefono = "+57 300 123 4567",
            youtube = "https://www.youtube.com/@ana",
            github = "https://github.com/ana",
            paginaWeb = "https://ana.example",
            semestre = 4,
        )

    @Test
    fun `por defecto no incluye correo ni telefono`() {
        val vcard = tarjetaDeContacto(perfilCompleto)

        assertTrue(vcard.startsWith("BEGIN:VCARD\r\nVERSION:3.0\r\n"))
        assertTrue(vcard.endsWith("END:VCARD\r\n"))
        assertTrue("FN:Ana Pérez" in vcard)
        assertTrue("ORG:Ingeniería de Sistemas" in vcard)
        assertTrue("NOTE:Código: 20240001\\nSemestre: 4" in vcard)
        assertTrue("https://github.com/ana" in vcard)
        assertFalse("ana@correo.com" in vcard)
        assertFalse("+57 300 123 4567" in vcard)
    }

    @Test
    fun `incluye correo y telefono cuando se activan`() {
        val visible =
            perfilCompleto.copy(
                tarjeta = perfilCompleto.tarjeta.copy(mostrarCorreo = true, mostrarTelefono = true),
            )

        val vcard = tarjetaDeContacto(visible)

        assertTrue("TEL;TYPE=CELL:+57 300 123 4567" in vcard)
        assertTrue("EMAIL;TYPE=INTERNET:ana@correo.com" in vcard)
    }

    @Test
    fun `respeta los interruptores de apellido carrera codigo y enlaces`() {
        val oculto =
            perfilCompleto.copy(
                tarjeta =
                    perfilCompleto.tarjeta.copy(
                        mostrarApellido = false,
                        mostrarCarrera = false,
                        mostrarCodigo = false,
                        mostrarYoutube = false,
                        mostrarGithub = false,
                        mostrarPaginaWeb = false,
                    ),
            )

        val vcard = tarjetaDeContacto(oculto)

        assertTrue("N:;Ana;;;" in vcard)
        assertTrue("FN:Ana\r\n" in vcard)
        assertFalse("Pérez" in vcard)
        assertFalse("ORG:" in vcard)
        assertFalse("Código:" in vcard)
        assertFalse("youtube.com" in vcard)
        assertFalse("github.com" in vcard)
        assertFalse("ana.example" in vcard)
        assertTrue("NOTE:Semestre: 4" in vcard)
    }

    @Test
    fun `escapa punto y coma barra invertida y comas`() {
        val perfil =
            perfilCompleto.copy(
                nombre = "Ana; María",
                apellido = "Pérez, Jr.",
                carrera = "Ingeniería\\Sistemas",
                codigo = "2024;1",
            )

        val vcard = tarjetaDeContacto(perfil)

        assertTrue("FN:Ana\\; María Pérez\\, Jr." in vcard)
        assertTrue("N:Pérez\\, Jr.;Ana\\; María;;;" in vcard)
        assertTrue("ORG:Ingeniería\\\\Sistemas" in vcard)
        assertTrue("NOTE:Código: 2024\\;1\\nSemestre: 4" in vcard)
    }

    @Test
    fun `pliega las lineas largas y usa solo CRLF`() {
        val perfil =
            perfilCompleto.copy(
                paginaWeb = "https://ana.example/" + "ruta-larga/".repeat(30),
            )

        val vcard = tarjetaDeContacto(perfil)
        val lineas = vcard.split("\r\n").dropLast(1)

        assertTrue(lineas.all { linea -> linea.toByteArray(Charsets.UTF_8).size <= 75 })
        assertTrue(lineas.any { linea -> linea.startsWith(" ") })
        assertFalse(vcard.replace("\r\n", "").contains("\n"))
    }

    @Test
    fun `omite los campos opcionales vacios`() {
        val vcard = tarjetaDeContacto(Perfil(nombre = "Ana"))

        assertEquals(
            "BEGIN:VCARD\r\n" +
                "VERSION:3.0\r\n" +
                "N:;Ana;;;\r\n" +
                "FN:Ana\r\n" +
                "NOTE:Semestre: 1\r\n" +
                "END:VCARD\r\n",
            vcard,
        )
    }
}
