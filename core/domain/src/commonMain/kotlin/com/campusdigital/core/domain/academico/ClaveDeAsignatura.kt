package com.campusdigital.core.domain.academico

import com.campusdigital.core.model.academico.AsignaturaCursada
import kotlinx.serialization.Serializable

/**
 * Clave estable de una asignatura importada (plan 4.7).
 *
 * El SIRA puede repetir un código en dos grupos del mismo periodo, así que el
 * grupo forma parte de la clave. El programa no entra: el tabulado pertenece a
 * un único programa y el repositorio lo añade al guardar.
 */
@Serializable
data class ClaveDeAsignatura(
    val periodo: String,
    val codigo: String,
    val grupo: String,
) {
    companion object {
        fun de(asignatura: AsignaturaCursada): ClaveDeAsignatura =
            ClaveDeAsignatura(
                periodo = asignatura.periodo.clave,
                codigo = asignatura.codigo,
                grupo = asignatura.grupo,
            )
    }
}
