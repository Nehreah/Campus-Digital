package com.campusdigital.core.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.security.claves.ProveedorDeClave
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Criterio de aceptación de la fase 2.3: la base no se abre sin su clave.
 *
 * Es una prueba instrumentada porque SQLCipher aporta SQLite nativo y el
 * Android Keystore no existe en la JVM. Se compila con `./gradlew check`; para
 * ejecutarla hace falta un emulador o un teléfono.
 */
@RunWith(AndroidJUnit4::class)
class BaseCifradaTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private val nombreBase = "prueba_cifrada_${System.nanoTime()}.db"

    @After
    fun borrarBase() {
        contexto.deleteDatabase(nombreBase)
    }

    @Test
    fun `la misma clave vuelve a abrir la base`() {
        val clave = ByteArray(TAMANO_CLAVE) { 7 }
        val driver = FactoriaDeDriver(contexto, ClaveFija(clave), nombreBase).crear()
        try {
            val repositorio = RepositorioDePerfilSql(CampusDigitalBase(driver))
            runBlocking { repositorio.guardar(Perfil(nombre = "Ana")) }
        } finally {
            driver.close()
        }

        val driverReabierto = FactoriaDeDriver(contexto, ClaveFija(clave), nombreBase).crear()
        try {
            val repositorio = RepositorioDePerfilSql(CampusDigitalBase(driverReabierto))
            assertEquals("Ana", runBlocking { repositorio.obtener() }?.nombre)
        } finally {
            driverReabierto.close()
        }
    }

    @Test
    fun `otra clave no puede leer la base`() {
        val clave = ByteArray(TAMANO_CLAVE) { 7 }
        val driver = FactoriaDeDriver(contexto, ClaveFija(clave), nombreBase).crear()
        try {
            val repositorio = RepositorioDePerfilSql(CampusDigitalBase(driver))
            runBlocking { repositorio.guardar(Perfil(nombre = "Ana")) }
        } finally {
            driver.close()
        }

        assertThrows(Exception::class.java) {
            val driverAjeno =
                FactoriaDeDriver(
                    contexto,
                    ClaveFija(ByteArray(TAMANO_CLAVE) { 9 }),
                    nombreBase,
                ).crear()
            try {
                CampusDigitalBase(driverAjeno).perfilQueries.obtener().executeAsOneOrNull()
            } finally {
                driverAjeno.close()
            }
        }
    }

    private class ClaveFija(
        private val clave: ByteArray,
    ) : ProveedorDeClave {
        override fun obtenerClave(): ByteArray = clave

        override fun olvidarClave() = Unit
    }

    private companion object {
        const val TAMANO_CLAVE = 32
    }
}
