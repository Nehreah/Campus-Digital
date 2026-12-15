package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class DatosDeTarjetaTest {
    @Test
    fun `respeta la privacidad por defecto y omite telefono y correo`() {
        val perfil =
            Perfil(
                nombre = "Camila",
                apellido = "Rojas",
                carrera = "Ingeniería de Sistemas",
                codigo = "202412345",
                correo = "camila@correounivalle.edu.co",
                telefono = "+573001112233",
                github = "https://github.com/camila",
                semestre = 4,
            )

        val datos = datosDeTarjeta(perfil)

        assertEquals("Camila", datos.nombre)
        assertEquals("Rojas", datos.apellido)
        assertEquals("Ingeniería de Sistemas", datos.carrera)
        assertEquals("202412345", datos.codigo)
        assertNull(datos.correo)
        assertNull(datos.telefono)
        assertEquals("https://github.com/camila", datos.github)
        assertEquals(4, datos.semestre)
    }

    @Test
    fun `solo incluye campos autorizados y omite cadenas en blanco`() {
        val perfil =
            Perfil(
                nombre = "Mateo",
                apellido = "Díaz",
                carrera = "   ",
                codigo = "202500001",
                correo = "mateo@correounivalle.edu.co",
                telefono = "+573112223344",
                youtube = "https://youtube.com/@mateo",
                github = "",
                paginaWeb = "https://mateo.example",
                semestre = 2,
                tarjeta =
                    PreferenciasTarjeta(
                        mostrarApellido = false,
                        mostrarCarrera = true,
                        mostrarCodigo = false,
                        mostrarCorreo = true,
                        mostrarTelefono = false,
                        mostrarYoutube = true,
                        mostrarGithub = true,
                        mostrarPaginaWeb = false,
                    ),
            )

        val datos = datosDeTarjeta(perfil)

        assertEquals("Mateo", datos.nombre)
        assertNull(datos.apellido)
        assertNull(datos.carrera)
        assertNull(datos.codigo)
        assertEquals("mateo@correounivalle.edu.co", datos.correo)
        assertNull(datos.telefono)
        assertEquals("https://youtube.com/@mateo", datos.youtube)
        assertNull(datos.github)
        assertNull(datos.paginaWeb)
        assertEquals(2, datos.semestre)
    }

    @Test
    fun `ida y vuelta binaria conserva todos los campos con acentos`() {
        val original =
            DatosDeTarjeta(
                nombre = "Sofía",
                apellido = "Muñoz",
                carrera = "Psicología",
                codigo = "202311111",
                correo = "sofia@correounivalle.edu.co",
                telefono = "+573205551234",
                youtube = "https://youtube.com/@sofia",
                github = "https://github.com/sofia",
                paginaWeb = "https://sofia.dev",
                semestre = 6,
            )

        val resultado = DatosDeTarjeta.desdeBytes(original.aBytes())

        val exito = assertIs<Resultado.Exito<DatosDeTarjeta>>(resultado)
        assertEquals(original, exito.valor)
    }

    @Test
    fun `rechaza cabecera invalida y bytes sobrantes`() {
        val invalidos = byteArrayOf('B'.code.toByte(), 'A'.code.toByte(), 'D'.code.toByte(), '1'.code.toByte(), 0)
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(invalidos))

        val validos = DatosDeTarjeta(nombre = "Ana", semestre = 1).aBytes()
        val conSobrante = validos + byteArrayOf(1)
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(conSobrante))
    }

    @Test
    fun `rechaza campos duplicados o desconocidos`() {
        val duplicado =
            byteArrayOf(
                'C'.code.toByte(),
                'D'.code.toByte(),
                'T'.code.toByte(),
                '1'.code.toByte(),
                1,
                0,
                3,
                'A'.code.toByte(),
                'n'.code.toByte(),
                'a'.code.toByte(),
                1,
                0,
                3,
                'E'.code.toByte(),
                'v'.code.toByte(),
                'a'.code.toByte(),
                10,
                0,
                1,
                '1'.code.toByte(),
                0,
            )
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(duplicado))

        val desconocido =
            byteArrayOf(
                'C'.code.toByte(),
                'D'.code.toByte(),
                'T'.code.toByte(),
                '1'.code.toByte(),
                99,
                0,
                1,
                'x'.code.toByte(),
                0,
            )
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(desconocido))
    }

    @Test
    fun `rechaza semestre fuera de rango o campo demasiado largo`() {
        val semestreCero = DatosDeTarjeta(nombre = "Ana", semestre = 0).aBytes()
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(semestreCero))

        val nombreLargo = DatosDeTarjeta(nombre = "A".repeat(MAXIMO_DE_CAMPO + 1), semestre = 1).aBytes()
        assertIs<Resultado.Fallo>(DatosDeTarjeta.desdeBytes(nombreLargo))
    }
}
