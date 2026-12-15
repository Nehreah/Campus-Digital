package com.campusdigital.feature.perfil.edicion

import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pruebas del texto plano que se comparte con la tarjeta (plan 8.1). */
class TarjetaCompartibleTest {
    private val perfil =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            telefono = "+57 300 123 4567",
            semestre = 4,
        )

    @Test
    fun `el texto respeta la privacidad por defecto`() {
        val texto = textoPlanoDeTarjeta(perfil)

        assertTrue(texto.startsWith("Ana Pérez"))
        assertTrue(texto.contains("Ingeniería de Sistemas"))
        assertTrue(texto.contains("Código: 20240001"))
        assertTrue(texto.contains("Semestre: 4"))
        assertFalse(texto.contains("ana@correo.com"))
        assertFalse(texto.contains("+57 300 123 4567"))
        assertTrue(texto.endsWith("Compartido desde CampusDigital"))
    }

    @Test
    fun `los interruptores activos incluyen correo y telefono`() {
        val visible =
            perfil.copy(
                tarjeta = PreferenciasTarjeta(mostrarCorreo = true, mostrarTelefono = true),
            )

        val texto = textoPlanoDeTarjeta(visible)

        assertTrue(texto.contains("Correo: ana@correo.com"))
        assertTrue(texto.contains("Teléfono: +57 300 123 4567"))
    }

    @Test
    fun `apellido oculto no aparece pero el nombre si`() {
        val texto =
            textoPlanoDeTarjeta(
                perfil.copy(tarjeta = PreferenciasTarjeta(mostrarApellido = false)),
            )

        assertTrue(texto.startsWith("Ana\n"))
        assertFalse(texto.contains("Pérez"))
    }

    @Test
    fun `los campos vacios no dejan lineas sueltas`() {
        val texto =
            textoPlanoDeTarjeta(
                Perfil(nombre = "Ana", tarjeta = PreferenciasTarjeta(mostrarCarrera = false)),
            )

        assertEquals("Ana\nSemestre: 1\n\nCompartido desde CampusDigital", texto)
    }

    @Test
    fun `los enlaces solo aparecen si estan activos y tienen valor`() {
        val conEnlaces =
            perfil.copy(
                youtube = "https://youtube.com/@ana",
                github = "https://github.com/ana",
                paginaWeb = "https://ana.example",
            )

        val conInterruptores =
            textoPlanoDeTarjeta(
                conEnlaces.copy(
                    tarjeta =
                        PreferenciasTarjeta(
                            mostrarYoutube = true,
                            mostrarGithub = true,
                            mostrarPaginaWeb = true,
                        ),
                ),
            )
        assertTrue(conInterruptores.contains("YouTube: https://youtube.com/@ana"))
        assertTrue(conInterruptores.contains("GitHub: https://github.com/ana"))
        assertTrue(conInterruptores.contains("Página web: https://ana.example"))

        val sinInterruptores =
            textoPlanoDeTarjeta(
                conEnlaces.copy(
                    tarjeta =
                        PreferenciasTarjeta(
                            mostrarYoutube = false,
                            mostrarGithub = false,
                            mostrarPaginaWeb = false,
                        ),
                ),
            )
        assertFalse(sinInterruptores.contains("youtube.com"))
        assertFalse(sinInterruptores.contains("github.com"))
        assertFalse(sinInterruptores.contains("ana.example"))
    }
}
