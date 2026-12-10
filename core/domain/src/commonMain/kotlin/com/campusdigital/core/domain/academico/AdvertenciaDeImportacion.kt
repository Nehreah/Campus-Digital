package com.campusdigital.core.domain.academico

import kotlinx.serialization.Serializable

/**
 * Aviso de un campo que el importador no pudo leer (plan 4.4 y 8.3).
 *
 * Una advertencia no aborta la importación: la vista previa la muestra para
 * que el estudiante corrija o complete el dato antes de guardar. El código es
 * estable para que la interfaz pueda decidir cómo presentarlo.
 */
@Serializable
data class AdvertenciaDeImportacion(
    val codigo: String,
    val mensaje: String,
)
