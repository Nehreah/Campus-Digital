package com.campusdigital.core.model.academico.tareas

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.PeriodoAcademico

/** Acceso local a las tareas y sus listas de compañeros y anexos. */
interface RepositorioDeTareas {
    /** Incluye las tareas archivadas para que el consumidor pueda mostrar el historial. */
    suspend fun porSemestre(
        periodo: PeriodoAcademico,
        programaCodigo: String,
    ): Resultado<List<Tarea>>

    /** Consulta un grupo exacto de la asignatura, incluidas sus tareas archivadas. */
    suspend fun porAsignatura(
        periodo: PeriodoAcademico,
        programaCodigo: String,
        codigo: String,
        grupo: String,
    ): Resultado<List<Tarea>>

    /** Guarda la tarea, sus compañeros y enlaces. Las copias de archivos se gestionan por separado. */
    suspend fun guardar(
        tarea: Tarea,
        programaCodigo: String,
    ): Resultado<Unit>

    /** Pasa la tarea a solo lectura y conserva sus datos. */
    suspend fun archivar(id: String): Resultado<Unit>

    /** Elimina una tarea sin archivar y sus registros de compañeros y anexos. */
    suspend fun borrar(id: String): Resultado<Unit>
}
