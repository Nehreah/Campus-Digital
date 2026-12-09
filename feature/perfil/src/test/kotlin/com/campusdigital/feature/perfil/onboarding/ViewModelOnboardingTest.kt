package com.campusdigital.feature.perfil.onboarding

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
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
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Pruebas del flujo de primera ejecución (plan 3.2). */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelOnboardingTest {
    private lateinit var repositorio: RepositorioFalso
    private lateinit var modelo: ViewModelOnboarding

    @BeforeEach
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repositorio = RepositorioFalso()
        modelo = ViewModelOnboarding(repositorio)
    }

    @AfterEach
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `un nombre vacio no llega al repositorio`() =
        runTest {
            modelo.guardar()

            assertNotNull(modelo.estado.value.errorNombre)
            assertEquals(0, repositorio.llamadas)
        }

    @Test
    fun `un nombre solo con espacios tampoco se guarda`() =
        runTest {
            modelo.cambiarNombre("   ")
            modelo.guardar()

            val estado = modelo.estado.value
            assertEquals("nombre_obligatorio", estado.errorNombre?.codigo)
            assertEquals(0, repositorio.llamadas)
        }

    @Test
    fun `un nombre demasiado largo muestra el error de longitud`() =
        runTest {
            modelo.cambiarNombre("a".repeat(81))
            modelo.guardar()

            val estado = modelo.estado.value
            assertEquals("texto_muy_largo", estado.errorNombre?.codigo)
            assertEquals(0, repositorio.llamadas)
        }

    @Test
    fun `recorta los espacios antes de guardar`() =
        runTest {
            modelo.cambiarNombre("  Ana  ")
            modelo.guardar()

            assertEquals("Ana", repositorio.guardado?.nombre)
            assertEquals("Ana", modelo.estado.value.nombre)
        }

    @Test
    fun `el guardado correcto emite el perfil y limpia el error`() =
        runTest {
            modelo.cambiarNombre(" Ana ")
            modelo.guardar()

            val evento = assertIs<EventoOnboarding.Guardado>(modelo.eventos.first())

            assertEquals("Ana", evento.perfil.nombre)
            assertNull(modelo.estado.value.errorNombre)
            assertEquals(false, modelo.estado.value.guardando)
        }

    @Test
    fun `un fallo del repositorio se muestra sin emitir evento`() =
        runTest {
            repositorio.fallo = ErrorDeOperacion("base_ocupada", "No se pudo guardar.")
            modelo.cambiarNombre("Ana")
            modelo.guardar()

            val estado = modelo.estado.value
            assertEquals("base_ocupada", estado.errorGeneral?.codigo)
            assertEquals(false, estado.guardando)
        }

    @Test
    fun `cambiar el nombre retira el error anterior`() =
        runTest {
            modelo.guardar()
            assertNotNull(modelo.estado.value.errorNombre)

            modelo.cambiarNombre("A")

            assertNull(modelo.estado.value.errorNombre)
        }

    private class RepositorioFalso : RepositorioDePerfil {
        var fallo: ErrorDeOperacion? = null
        var guardado: Perfil? = null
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
