package com.campusdigital.core.model.academico

import kotlinx.serialization.Serializable

/** Estado de una asignatura matriculada (plan 4.1 y 15.2). */
@Serializable
enum class EstadoAsignatura {
    CURSADA,
    CANCELADA,
}

/**
 * Asignatura de un periodo académico (plan 4.1 y 8.5).
 *
 * [fechaCancelacion] usa ISO-8601 (`AAAA-MM-DD`) para no depender de la zona
 * horaria. [estimuloPuesto] solo se guarda cuando el SIRA trae un estímulo
 * académico; es el puesto ocupado, no una nota.
 *
 * [editadoManual] se activa cuando el estudiante corrige la fila en la vista
 * previa. Una reimportación no sobrescribe esas filas (plan 4.7).
 */
@Serializable
data class AsignaturaCursada(
    val periodo: PeriodoAcademico,
    val codigo: String,
    val grupo: String,
    val nombre: String,
    val creditos: Int,
    val nota: Double? = null,
    val estado: EstadoAsignatura = EstadoAsignatura.CURSADA,
    val fechaCancelacion: String? = null,
    val estimuloPuesto: Int? = null,
    val editadoManual: Boolean = false,
) {
    /** Solo las asignaturas calificadas y no canceladas entran al promedio. */
    val estaCalificada: Boolean
        get() = estado == EstadoAsignatura.CURSADA && nota != null
}
