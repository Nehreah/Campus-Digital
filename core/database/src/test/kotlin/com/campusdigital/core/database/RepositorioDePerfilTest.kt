package com.campusdigital.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Criterio de aceptación de la fase 2.2: CRUD de perfil probado.
 *
 * Cada prueba usa una base en memoria propia para que no haya estado
 * compartido entre casos.
 */
class RepositorioDePerfilTest {
    private fun crearRepositorio(): RepositorioDePerfil {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        CampusDigitalBase.Schema.create(driver)
        return RepositorioDePerfilSql(CampusDigitalBase(driver))
    }

    private val perfilDePrueba =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "2023123456",
            correo = "ana@univalle.edu.co",
            telefono = "3145551234",
            youtube = "https://www.youtube.com/@ana",
            github = "https://github.com/ana",
            paginaWeb = "https://ana.example",
            semestre = 4,
        )

    @Test
    fun `no hay perfil antes de guardar`() {
        val repositorio = crearRepositorio()

        assertNull(repositorio.obtener())
    }

    @Test
    fun `guarda y lee el perfil completo`() {
        val repositorio = crearRepositorio()

        val guardado = repositorio.guardar(perfilDePrueba)
        val leido = repositorio.obtener()

        assertIs<Resultado.Exito<Unit>>(guardado)
        assertEquals(perfilDePrueba, leido)
    }

    @Test
    fun `la tarjeta parte con el correo y el telefono ocultos`() {
        val repositorio = crearRepositorio()
        repositorio.guardar(perfilDePrueba)

        val leido = repositorio.obtener()

        assertEquals(false, leido?.tarjeta?.mostrarCorreo)
        assertEquals(false, leido?.tarjeta?.mostrarTelefono)
        assertEquals(true, leido?.tarjeta?.mostrarCodigo)
    }

    @Test
    fun `rechaza un perfil sin nombre y no escribe nada`() {
        val repositorio = crearRepositorio()

        val resultado = repositorio.guardar(Perfil(nombre = "   "))

        val fallo = assertIs<Resultado.Fallo>(resultado)
        assertEquals("nombre_obligatorio", fallo.error.codigo)
        assertNull(repositorio.obtener())
    }

    @Test
    fun `volver a guardar reemplaza el perfil anterior`() {
        val repositorio = crearRepositorio()
        repositorio.guardar(perfilDePrueba)

        repositorio.guardar(perfilDePrueba.copy(nombre = "Bea", semestre = 5))

        val leido = repositorio.obtener()
        assertEquals("Bea", leido?.nombre)
        assertEquals(5, leido?.semestre)
    }

    @Test
    fun `borrar deja la base vacia`() {
        val repositorio = crearRepositorio()
        repositorio.guardar(perfilDePrueba)

        repositorio.borrar()

        assertNull(repositorio.obtener())
    }
}
