package com.campusdigital.core.model

import kotlinx.coroutines.flow.StateFlow

/**
 * Contrato de la fuente de verdad de la importación (fase 2.1).
 *
 * La implementación vive en la capa de datos; la interfaz está en el dominio
 * para que la presentación no dependa de SQL ni de Android. El botón
 * flotante «Importar datos» se rige por este estado (plan 8.1).
 */
interface RepositorioDeEstadoImportacion {
    /** `true` cuando hay una importación válida guardada en el dispositivo. */
    val hayImportacion: StateFlow<Boolean>

    /** Marca que ya hay datos: el botón flotante desaparece. */
    fun registrarImportacion()

    /** Borra los datos: el botón flotante vuelve a aparecer. */
    fun borrarImportacion()
}
