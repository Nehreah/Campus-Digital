package com.campusdigital.feature.perfil.edicion

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.CampoDePerfil
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pruebas de la edición del perfil (plan 3.3). */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelPerfilTest {
    private lateinit var repositorio: RepositorioFalso
    private lateinit var modelo: ViewModelPerfil

    private val perfilInicial =
        Perfil(
            nombre = "Ana",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
        )

    @BeforeEach
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = RepositorioFalso(perfilInicial)
        modelo = ViewModelPerfil(repositorio, perfilInicial)
    }

    @AfterEach
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `iniciar edicion abre el formulario y cancelar lo cierra`() {
        modelo.iniciarEdicion()
        assertTrue(modelo.estado.value.editando)

        modelo.cambiarCampo(CampoDePerfil.CARRERA, "Otra carrera")
        modelo.cancelarEdicion()

        assertFalse(modelo.estado.value.editando)
        assertEquals(perfilInicial, modelo.estado.value.perfil)
    }

    @Test
    fun `un nombre vacio no llega al repositorio`() {
        modelo.iniciarEdicion()
        modelo.cambiarCampo(CampoDePerfil.NOMBRE, "   ")
        modelo.guardar()

        val error = modelo.estado.value.errores[CampoDePerfil.NOMBRE]
        assertEquals("nombre_obligatorio", error?.codigo)
        assertEquals(0, repositorio.llamadas)
        assertTrue(modelo.estado.value.editando)
    }

    @Test
    fun `un correo invalido muestra su error y no guarda`() {
        modelo.iniciarEdicion()
        modelo.cambiarCampo(CampoDePerfil.CORREO, "no-es-correo")
        modelo.guardar()

        val estado = modelo.estado.value
        assertEquals("correo_invalido", estado.errores[CampoDePerfil.CORREO]?.codigo)
        assertEquals(0, repositorio.llamadas)
    }

    @Test
    fun `cambiar un campo retira solo el error de ese campo`() {
        modelo.iniciarEdicion()
        modelo.cambiarCampo(CampoDePerfil.CORREO, "mal")
        modelo.guardar()
        assertNotNull(modelo.estado.value.errores[CampoDePerfil.CORREO])

        modelo.cambiarCampo(CampoDePerfil.CORREO, "ana@correo.com")

        assertNull(modelo.estado.value.errores[CampoDePerfil.CORREO])
        assertTrue(modelo.estado.value.editando)
    }

    @Test
    fun `guardar recorta los espacios y persiste el perfil`() =
        runTest {
            modelo.iniciarEdicion()
            modelo.cambiarCampo(CampoDePerfil.NOMBRE, "  Ana ")
            modelo.cambiarCampo(CampoDePerfil.APELLIDO, " Pérez  ")
            modelo.cambiarCampo(CampoDePerfil.CORREO, " ana@correo.com ")
            modelo.guardar()

            val evento = assertIs<EventoPerfil.Guardado>(modelo.eventos.first())
            assertEquals("Ana", evento.perfil.nombre)
            assertEquals("Pérez", evento.perfil.apellido)
            assertEquals("ana@correo.com", evento.perfil.correo)
            assertEquals("Ana", repositorio.guardado?.nombre)
            assertFalse(modelo.estado.value.editando)
            assertNotNull(modelo.estado.value.mensaje)
        }

    @Test
    fun `las preferencias de la tarjeta se guardan con el perfil`() =
        runTest {
            modelo.iniciarEdicion()
            modelo.cambiarPreferencia { it.copy(mostrarCorreo = true, mostrarTelefono = true) }
            modelo.cambiarCampo(CampoDePerfil.CORREO, "ana@correo.com")
            modelo.cambiarCampo(CampoDePerfil.TELEFONO, "+57 300 123 4567")
            modelo.guardar()

            val guardado = assertNotNull(repositorio.guardado)
            assertTrue(guardado.tarjeta.mostrarCorreo)
            assertTrue(guardado.tarjeta.mostrarTelefono)
            assertIs<EventoPerfil.Guardado>(modelo.eventos.first())
        }

    @Test
    fun `un fallo del repositorio conserva el borrador`() =
        runTest {
            repositorio.fallo = ErrorDeOperacion("base_ocupada", "No se pudo guardar.")
            modelo.iniciarEdicion()
            modelo.cambiarCampo(CampoDePerfil.NOMBRE, "Ana María")
            modelo.guardar()

            val estado = modelo.estado.value
            assertEquals("base_ocupada", estado.errorGeneral?.codigo)
            assertEquals("Ana María", estado.perfil.nombre)
            assertFalse(estado.guardando)
            assertTrue(estado.editando)
        }

    private class RepositorioFalso(
        var guardado: Perfil? = null,
    ) : RepositorioDePerfil {
        var fallo: ErrorDeOperacion? = null
        var llamadas: Int = 0

        override suspend fun obtener(): Perfil? = guardado

        override suspend fun guardar(perfil: Perfil): Resultado<Unit> {
            llamadas++
            val error = fallo
            if (error != null) {
                return Resultado.Fallo(error)
            }
            guardado = perfil
            return Resultado.Exito(Unit)
        }

        override suspend fun borrar() {
            guardado = null
        }
    }
}
