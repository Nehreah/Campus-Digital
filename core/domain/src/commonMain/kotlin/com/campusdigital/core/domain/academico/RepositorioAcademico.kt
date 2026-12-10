package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico

/**
 * Guarda las asignaturas de un tabulado sin duplicarlas (plan 4.7).
 *
 * La implementación vive en `:core:database`. Antes de escribir, valida el
 * tabulado con [com.campusdigital.core.domain.academico.tabulado.ValidadorDeImportacion]
 * y fusiona cada periodo con lo que ya había usando
 * [FusionDeTabulado]; así reimportar el mismo PDF es idempotente y no pisa las
 * filas editadas a mano.
 */
interface RepositorioAcademico {
    /**
     * Importa todos los periodos del tabulado para [programa] en una sola
     * operación. Devuelve el resultado agregado de la fusión.
     */
    suspend fun importar(
        tabla: TablaDeTabulado,
        programa: ProgramaAcademico,
    ): Resultado<ResultadoDeFusion>

    /** Asignaturas guardadas de un periodo, ordenadas por nombre. */
    suspend fun asignaturas(
        periodo: PeriodoAcademico,
        programaCodigo: String,
    ): List<AsignaturaCursada>

    /**
     * Guarda una corrección de la vista previa y marca la fila como
     * [AsignaturaCursada.editadoManual] para que futuras reimportaciones la
     * respeten.
     */
    suspend fun guardarEdicion(
        asignatura: AsignaturaCursada,
        programaCodigo: String,
    ): Resultado<Unit>
}
