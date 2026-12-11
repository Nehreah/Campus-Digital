package com.campusdigital.core.domain.academico.carrera

import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.MitadDeAnio
import com.campusdigital.core.model.academico.PeriodoAcademico

/**
 * Cálculo del semestre actual (plan 8.4).
 *
 * Hay dos conceptos que no deben mezclarse:
 * - **Semestres con información:** periodos distintos que trae el tabulado.
 * - **Semestre actual:** posición en el calendario académico desde el primer
 *   periodo, contando también los semestres sin datos.
 *
 * Cada periodo pertenece a una mitad del año: la primera va de febrero a junio
 * y la segunda de agosto a diciembre. Durante los recesos se conserva el
 * semestre anterior: enero sigue siendo la segunda mitad del año pasado y
 * julio la primera mitad del año en curso.
 */
object SemestreActual {
    /** Cantidad de periodos distintos con información en el historial. */
    fun conInformacion(periodos: List<PeriodoAcademico>): Int = periodos.distinct().size

    /** Clave del semestre vigente, incluso durante el receso. */
    fun claveEn(
        anio: Int,
        mes: MesAcademico,
    ): String {
        val (anioAcademico, mitad) = mitadDelCalendario(anio, mes)
        return "${mitad.romano}-$anioAcademico"
    }

    fun esAnterior(
        periodo: PeriodoAcademico,
        anio: Int,
        mes: MesAcademico,
    ): Boolean {
        val (anioAcademico, mitad) = mitadDelCalendario(anio, mes)
        return periodo.anioInicio * 2 + periodo.mitad.numero < anioAcademico * 2 + mitad.numero
    }

    /**
     * Posición del semestre que corresponde a [anio]/[mes] desde el primer
     * periodo. Devuelve `null` si no hay periodos y nunca baja de 1, aunque la
     * fecha consultada sea anterior al inicio del historial.
     */
    fun calcular(
        periodos: List<PeriodoAcademico>,
        anio: Int,
        mes: MesAcademico,
    ): Int? {
        val primero =
            periodos.minByOrNull { periodo ->
                val (anioAcademico, mitad) = mitadDelCalendario(periodo.anioInicio, periodo.mesInicio)
                anioAcademico * 2 + mitad.numero
            } ?: return null
        val (anioPrimero, mitadPrimero) =
            mitadDelCalendario(primero.anioInicio, primero.mesInicio)
        val (anioConsultado, mitadConsultada) = mitadDelCalendario(anio, mes)
        val semestre =
            2 * (anioConsultado - anioPrimero) +
                (mitadConsultada.numero - mitadPrimero.numero) + 1
        return semestre.coerceAtLeast(1)
    }

    /** Ubica un mes del calendario en su año y mitad académicos. */
    private fun mitadDelCalendario(
        anio: Int,
        mes: MesAcademico,
    ): Pair<Int, MitadDeAnio> =
        when (mes) {
            MesAcademico.ENERO -> (anio - 1) to MitadDeAnio.SEGUNDA
            MesAcademico.JULIO -> anio to MitadDeAnio.PRIMERA
            else -> anio to if (mes.esPrimeraMitad) MitadDeAnio.PRIMERA else MitadDeAnio.SEGUNDA
        }
}
