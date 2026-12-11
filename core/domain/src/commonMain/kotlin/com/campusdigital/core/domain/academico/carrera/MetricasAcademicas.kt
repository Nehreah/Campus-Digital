package com.campusdigital.core.domain.academico.carrera

import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import kotlin.math.roundToInt

private const val CENTESIMAS = 100
private const val NOTA_MAXIMA = 5.0
private const val MINIMO_APROBATORIO = 3.0

data class MetricasAcademicas(
    val promedioPonderado: Double?,
    val creditosMatriculados: Long,
    val creditosAprobados: Long,
    val creditosCancelados: Long,
)

/**
 * Calcula las métricas de un semestre o de todas las asignaturas del historial.
 * Las asignaturas pendientes cuentan como matriculadas, pero no pesan en el promedio.
 */
fun calcularMetricas(
    asignaturas: Iterable<AsignaturaCursada>,
    minimoAprobatorio: Double = MINIMO_APROBATORIO,
): MetricasAcademicas {
    require(minimoAprobatorio in 0.0..NOTA_MAXIMA)
    var matriculados = 0L
    var aprobados = 0L
    var cancelados = 0L
    var calificados = 0L
    var puntosEnCentesimas = 0.0
    for (asignatura in asignaturas) {
        val creditos = asignatura.creditos.coerceAtLeast(0)
        if (asignatura.estado == EstadoAsignatura.CANCELADA) {
            cancelados += creditos
            continue
        }
        matriculados += creditos
        val nota = asignatura.nota?.takeIf { it in 0.0..NOTA_MAXIMA }
        if (nota != null) {
            if (nota >= minimoAprobatorio) aprobados += creditos
            calificados += creditos
            puntosEnCentesimas += notaEnCentesimas(nota) * creditos
        }
    }
    val promedio =
        if (calificados == 0L) null else (puntosEnCentesimas / calificados).toLong() / CENTESIMAS.toDouble()
    return MetricasAcademicas(promedio, matriculados, aprobados, cancelados)
}

private fun notaEnCentesimas(nota: Double): Double {
    val centesimas = nota * CENTESIMAS
    val entero = centesimas.roundToInt()
    // Las notas del SIRA tienen hasta dos decimales; una edición puede tener más.
    return if (nota == entero / CENTESIMAS.toDouble()) entero.toDouble() else centesimas
}
