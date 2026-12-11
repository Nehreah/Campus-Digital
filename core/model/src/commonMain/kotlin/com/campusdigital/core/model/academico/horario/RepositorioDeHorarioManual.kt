package com.campusdigital.core.model.academico.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico

/**
 * Bloques de horario que el estudiante agrega a mano como respaldo (plan 6.5).
 *
 * La fuente del SIRA es parcial: una asignatura puede faltar o venir sin
 * horario fijo. Estos bloques se guardan cifrados junto a las preferencias y
 * se marcan como manuales en la pantalla; nunca reemplazan a los del paquete.
 */
interface RepositorioDeHorarioManual {
    /** Bloques manuales del periodo, ordenados por día y hora. */
    suspend fun bloques(periodo: PeriodoAcademico): List<BloqueHorario>

    /** Crea o reemplaza el bloque con la misma clave periodo+código+grupo+día+inicio. */
    suspend fun guardar(bloque: BloqueHorario): Resultado<Unit>

    /** Elimina el bloque; borrar uno inexistente no es un error. */
    suspend fun borrar(bloque: BloqueHorario)
}
