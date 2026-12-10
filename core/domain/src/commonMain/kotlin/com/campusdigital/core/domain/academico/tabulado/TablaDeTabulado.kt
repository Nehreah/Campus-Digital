package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlinx.serialization.Serializable

/** Sumas de control y estímulo que imprime el SIRA para un periodo (plan 4.6). */
@Serializable
data class ResumenDePeriodo(
    val creditosMatriculados: Int = 0,
    val creditosAprobados: Int = 0,
    val creditosAcumulados: Int = 0,
    val promedioSemestral: Double? = null,
    val estimuloPuesto: Int? = null,
)

/** Asignaturas de un periodo leídas de la tabla del SIRA (plan 4.5). */
@Serializable
data class TablaDePeriodo(
    val periodo: PeriodoAcademico,
    val asignaturas: List<AsignaturaCursada>,
    val resumen: ResumenDePeriodo = ResumenDePeriodo(),
)

/**
 * Tabla completa del tabulado, agrupada por periodo.
 *
 * Los créditos y promedios se guardan tal como los imprime el SIRA para que la
 * vista previa pueda compararlos con lo recalculado (fases 4.6 y 4.9).
 */
@Serializable
data class TablaDeTabulado(
    val periodos: List<TablaDePeriodo>,
    val promedioAcumulado: Double? = null,
    val advertencias: List<AdvertenciaDeImportacion> = emptyList(),
) {
    val totalAsignaturas: Int
        get() = periodos.sumOf { it.asignaturas.size }

    fun toJson(): String = kotlinx.serialization.json.Json.encodeToString(this)

    companion object {
        fun fromJson(json: String): TablaDeTabulado =
            if (json.isBlank()) TablaDeTabulado(emptyList()) else kotlinx.serialization.json.Json.decodeFromString(json)
    }
}
