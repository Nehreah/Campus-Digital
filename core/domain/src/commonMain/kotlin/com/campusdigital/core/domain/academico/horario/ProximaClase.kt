package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.tiempo.MomentoLocal

/**
 * Próxima clase de una asignatura (plan 6.9).
 *
 * Ordena los bloques por el tiempo que falta para su inicio, no por el día de
 * la semana. Una clase de hoy que ya terminó pasa a la semana siguiente; una
 * que empieza justo ahora sigue siendo la próxima. Los bloques sin día u hora
 * (por ejemplo, «sin horario fijo») nunca se eligen.
 */
object ProximaClase {
    fun de(
        bloques: List<BloqueHorario>,
        ahora: MomentoLocal,
    ): BloqueHorario? =
        bloques
            .asSequence()
            .filter { it.dia != null && it.inicio != null }
            .minWithOrNull(
                compareBy(
                    { minutosHasta(it, ahora) },
                    { it.inicio },
                    { it.codigo },
                    { it.grupo },
                ),
            )

    /** Minutos desde [ahora] hasta el inicio de [bloque]; la semana da la vuelta. */
    fun minutosHasta(
        bloque: BloqueHorario,
        ahora: MomentoLocal,
    ): Int {
        val dia = bloque.dia ?: return Int.MAX_VALUE
        val inicio = bloque.inicio ?: return Int.MAX_VALUE
        val dias = (dia.ordinal - ahora.indiceDia + DIAS_DE_LA_SEMANA) % DIAS_DE_LA_SEMANA
        val minutos = dias * MINUTOS_POR_DIA + inicio * 60 - ahora.minutoDelDia
        return if (minutos < 0) minutos + SEMANA_EN_MINUTOS else minutos
    }

    private const val DIAS_DE_LA_SEMANA = 7
    private const val MINUTOS_POR_DIA = 24 * 60
    private const val SEMANA_EN_MINUTOS = DIAS_DE_LA_SEMANA * MINUTOS_POR_DIA
}
