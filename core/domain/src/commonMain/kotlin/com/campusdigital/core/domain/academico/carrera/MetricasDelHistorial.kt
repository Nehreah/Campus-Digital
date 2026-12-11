package com.campusdigital.core.domain.academico.carrera

import com.campusdigital.core.model.academico.MatriculaSemestre

data class PromedioDelPeriodo(
    val matricula: MatriculaSemestre,
    val promedio: Double?,
)

data class MetricasDelHistorial(
    val acumulado: MetricasAcademicas,
    val evolucion: List<PromedioDelPeriodo>,
    val estimulos: Int,
    val mejor: PromedioDelPeriodo?,
    val peor: PromedioDelPeriodo?,
)

/** Resume el historial en el orden de sus matrículas; en un empate conserva la primera. */
fun resumirHistorial(historial: List<MatriculaSemestre>): MetricasDelHistorial {
    val evolucion =
        historial.map { matricula ->
            PromedioDelPeriodo(matricula, calcularMetricas(matricula.asignaturas).promedioPonderado)
        }
    val evaluados = evolucion.filter { it.promedio != null }
    return MetricasDelHistorial(
        acumulado = calcularMetricas(historial.asSequence().flatMap { it.asignaturas }.asIterable()),
        evolucion = evolucion,
        estimulos = historial.count { it.estimuloPuesto != null },
        mejor = evaluados.maxByOrNull { requireNotNull(it.promedio) },
        peor = evaluados.minByOrNull { requireNotNull(it.promedio) },
    )
}
