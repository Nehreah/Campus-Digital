package com.campusdigital.estado

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Regla de visibilidad del botón flotante: visible solo sin importación
 * (criterio de aceptación de la fase 1.4).
 */
class EstadoImportacionTest {
    @Test
    fun `el botón se muestra cuando todavía no hay importación`() {
        val estado = EstadoImportacion()

        assertTrue(EstadoImportacion.debeMostrarFab(estado.hayImportacion.value))
    }

    @Test
    fun `el botón desaparece después de importar`() {
        val estado = EstadoImportacion()
        estado.registrarImportacion()

        assertFalse(EstadoImportacion.debeMostrarFab(estado.hayImportacion.value))
    }

    @Test
    fun `el botón vuelve si el usuario borra sus datos`() {
        val estado = EstadoImportacion()
        estado.registrarImportacion()
        estado.borrarImportacion()

        assertTrue(EstadoImportacion.debeMostrarFab(estado.hayImportacion.value))
    }
}
