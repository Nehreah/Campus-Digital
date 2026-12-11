package com.campusdigital.core.model.academico.tareas

/**
 * Compañero de una tarea grupal (plan 8.5.3).
 *
 * Se copia del selector de contactos o se escribe a mano, y no se enlaza con
 * ningún usuario: si el contacto cambia en el teléfono, esta copia no cambia.
 * El nombre es obligatorio; el teléfono y el correo son opcionales.
 */
data class Companero(
    val nombre: String,
    val telefono: String? = null,
    val correo: String? = null,
)
