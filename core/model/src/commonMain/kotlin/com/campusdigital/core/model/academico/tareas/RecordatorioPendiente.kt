package com.campusdigital.core.model.academico.tareas

/** Datos mínimos de una tarea activa para calcular un aviso local. */
data class RecordatorioPendiente(
    val tareaId: String,
    val entrega: String,
    val antelacion: RecordatorioDeTarea,
    val fechaPersonalizada: String?,
    val periodoClave: String,
)
