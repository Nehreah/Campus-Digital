package com.campusdigital.datos

import com.campusdigital.core.model.Perfil
import com.campusdigital.pruebas.RepositorioDePerfilFalso
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** La base se abre en la primera consulta y no en cada acceso. */
class RepositorioDePerfilDiferidoTest {
    @Test
    fun `crea el repositorio real una sola vez`() =
        runBlocking {
            var creaciones = 0
            val real = RepositorioDePerfilFalso(Perfil(nombre = "Ana"))
            val diferido =
                RepositorioDePerfilDiferido {
                    creaciones++
                    real
                }

            assertEquals("Ana", diferido.obtener()?.nombre)
            assertEquals("Ana", diferido.obtener()?.nombre)
            assertEquals(1, creaciones)
        }

    @Test
    fun `delega el guardado y el borrado`() =
        runBlocking {
            val real = RepositorioDePerfilFalso()
            val diferido = RepositorioDePerfilDiferido { real }

            diferido.guardar(Perfil(nombre = "Ana"))
            assertEquals("Ana", diferido.obtener()?.nombre)

            diferido.borrar()
            assertNull(diferido.obtener())
        }
}
