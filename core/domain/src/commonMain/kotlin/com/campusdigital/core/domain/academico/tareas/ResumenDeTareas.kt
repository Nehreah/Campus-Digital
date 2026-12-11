package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.model.academico.tareas.Tarea

/**
 * Conteo de tareas de la matrícula actual (plan 8.5.1).
 *
 * [activas] son las pendientes o en curso de asignaturas no canceladas; las
 * vencidas sin entregar siguen aquí y se repiten en [vencidas]. [entregadas],
 * [archivadas] y [deAsignaturaCancelada] se separan porque no cuentan como
 * trabajo pendiente. [sinAsignatura] son tareas del periodo que ya no tienen
 * una asignatura en la matrícula (el aviso y el archivado llegan en 6.14).
 */
data class ResumenDeTareas(
    val activas: List<Tarea>,
    val vencidas: List<Tarea>,
    val entregadas: List<Tarea>,
    val archivadas: List<Tarea>,
    val deAsignaturaCancelada: List<Tarea>,
    val sinAsignatura: List<Tarea>,
) {
    val totalActivas: Int
        get() = activas.size

    val totalVencidas: Int
        get() = vencidas.size

    /** La tarea activa con la fecha de entrega más cercana, aunque ya venció. */
    val proximoVencimiento: Tarea?
        get() = activas.minByOrNull { it.fechaEntrega }
}
