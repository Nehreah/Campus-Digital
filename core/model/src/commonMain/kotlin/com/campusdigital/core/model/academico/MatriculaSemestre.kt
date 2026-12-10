package com.campusdigital.core.model.academico

import kotlinx.serialization.Serializable

/**
 * Matrícula de un semestre (plan 4.1 y 8.5).
 *
 * Reúne el periodo, el programa y sus asignaturas. Las sumas de control se
 * guardan tal como las imprime el SIRA para que la vista previa pueda
 * compararlas con lo recalculado (fase 4.6 y 4.9).
 */
@Serializable
data class MatriculaSemestre(
    val periodo: PeriodoAcademico,
    val programa: ProgramaAcademico,
    val asignaturas: List<AsignaturaCursada> = emptyList(),
    val creditosMatriculados: Int = 0,
    val creditosAprobados: Int = 0,
    val creditosAcumulados: Int = 0,
    val promedioSemestral: Double? = null,
    val promedioAcumulado: Double? = null,
    val estimuloPuesto: Int? = null,
) {
    val asignaturasCalificadas: List<AsignaturaCursada>
        get() = asignaturas.filter { it.estaCalificada }
}
