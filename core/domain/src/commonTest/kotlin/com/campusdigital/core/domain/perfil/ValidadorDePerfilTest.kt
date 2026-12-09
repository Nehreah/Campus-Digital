package com.campusdigital.core.domain.perfil

import com.campusdigital.core.model.Perfil
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.string
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pruebas de propiedades del validador de perfil completo (plan 3.1). */
class ValidadorDePerfilTest {
    private val perfilCompleto =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "2023123456",
            correo = "ana@univalle.edu.co",
            telefono = "+57 314 555 1234",
            youtube = "https://www.youtube.com/@ana",
            github = "https://github.com/ana",
            paginaWeb = "https://ana.example",
            semestre = 4,
        )

    @Test
    fun `solo el nombre es obligatorio`() {
        assertTrue(ValidadorDePerfil.validar(Perfil(nombre = "Ana")).esValido)
    }

    @Test
    fun `acepta un perfil completo`() {
        assertTrue(ValidadorDePerfil.validar(perfilCompleto).esValido)
    }

    @Test
    fun `un nombre vacio falla`() {
        val resultado = ValidadorDePerfil.validar(Perfil(nombre = "   "))

        assertFalse(resultado.esValido)
        assertEquals("nombre_obligatorio", resultado.errorDe(CampoDePerfil.NOMBRE)?.codigo)
    }

    @Test
    fun `un nombre demasiado largo falla`() =
        runTest {
            checkAll(Arb.int(81..200)) { largo ->
                val resultado = ValidadorDePerfil.validar(Perfil(nombre = "a".repeat(largo)))

                assertEquals("texto_muy_largo", resultado.errorDe(CampoDePerfil.NOMBRE)?.codigo)
            }
        }

    @Test
    fun `cualquier nombre no vacio de hasta 80 caracteres es valido`() =
        runTest {
            checkAll(Arb.string(1..80, LETRAS_ESPACIOS)) { nombre ->
                val resultado = ValidadorDePerfil.validar(Perfil(nombre = nombre))

                assertEquals(nombre.isNotBlank(), resultado.esValido)
            }
        }

    @Test
    fun `acumula los errores de varios campos`() {
        val perfil =
            perfilCompleto.copy(
                nombre = " ",
                correo = "mal",
                telefono = "12",
                github = "http://github.com/ana",
                semestre = 99,
            )

        val resultado = ValidadorDePerfil.validar(perfil)
        val campos = resultado.errores.map { it.campo }.toSet()

        assertEquals(
            setOf(
                CampoDePerfil.NOMBRE,
                CampoDePerfil.CORREO,
                CampoDePerfil.TELEFONO,
                CampoDePerfil.GITHUB,
                CampoDePerfil.SEMESTRE,
            ),
            campos,
        )
    }

    @Test
    fun `un error de correo no oculta los demas campos`() {
        val perfil = perfilCompleto.copy(correo = "sin-arroba")

        val resultado = ValidadorDePerfil.validar(perfil)

        assertNotNull(resultado.errorDe(CampoDePerfil.CORREO))
        assertNull(resultado.errorDe(CampoDePerfil.TELEFONO))
        assertNull(resultado.errorDe(CampoDePerfil.GITHUB))
    }

    @Test
    fun `el semestre fuera de rango falla`() =
        runTest {
            checkAll(Arb.int(-100..0)) { semestre ->
                val resultado = ValidadorDePerfil.validar(perfilCompleto.copy(semestre = semestre))

                assertEquals(
                    "semestre_fuera_de_rango",
                    resultado.errorDe(CampoDePerfil.SEMESTRE)?.codigo,
                )
            }
            checkAll(Arb.int(21..100)) { semestre ->
                val resultado = ValidadorDePerfil.validar(perfilCompleto.copy(semestre = semestre))

                assertEquals(
                    "semestre_fuera_de_rango",
                    resultado.errorDe(CampoDePerfil.SEMESTRE)?.codigo,
                )
            }
        }

    private companion object {
        const val LETRAS_ESPACIOS = "abcdefghijklmnopqrstuvwxyz "
    }
}
