package com.campusdigital.arranque

import com.campusdigital.core.model.Perfil
import com.campusdigital.pruebas.RepositorioDePerfilFalso
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Criterio de la fase 3.2: sin perfil se arranca en onboarding. */
class CargadorDePerfilTest {
    @Test
    fun `sin perfil guardado arranca en onboarding`() {
        runBlocking {
            val estado = CargadorDePerfil(RepositorioDePerfilFalso()).cargar()

            assertIs<ArranqueDePerfil.Onboarding>(estado)
        }
    }

    @Test
    fun `con perfil guardado arranca listo`() {
        runBlocking {
            val perfil = Perfil(nombre = "Ana")
            val estado = CargadorDePerfil(RepositorioDePerfilFalso(perfil)).cargar()

            assertEquals(ArranqueDePerfil.Listo(perfil), estado)
        }
    }
}
