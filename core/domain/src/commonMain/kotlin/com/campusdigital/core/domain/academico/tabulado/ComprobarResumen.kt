package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.carrera.calcularMetricas

/** Contrasta las cifras impresas con las filas leídas, sin sustituirlas. */
internal fun comprobarResumen(tabla: TablaDeTabulado): List<AdvertenciaDeImportacion> =
    buildList {
        var creditosAcumulados = 0L
        val cronologicos =
            tabla.periodos.sortedWith(compareBy({ it.periodo.anioInicio }, { it.periodo.mesInicio.numero }))
        for (periodo in cronologicos) {
            val metricas = calcularMetricas(periodo.asignaturas)
            creditosAcumulados += metricas.creditosAprobados
            val resumen = periodo.resumen
            if (resumen == ResumenDePeriodo()) continue
            val creditosDistintos =
                metricas.creditosMatriculados != resumen.creditosMatriculados.toLong() ||
                    metricas.creditosAprobados != resumen.creditosAprobados.toLong() ||
                    creditosAcumulados != resumen.creditosAcumulados.toLong()
            if (creditosDistintos || metricas.promedioPonderado != resumen.promedioSemestral) {
                add(
                    AdvertenciaDeImportacion(
                        "resumen_no_coincide",
                        "Los créditos o el promedio de ${periodo.periodo.clave} no coinciden con el resumen del SIRA.",
                    ),
                )
            }
        }
        val acumuladoImpreso = tabla.promedioAcumulado
        val acumuladoCalculado = calcularMetricas(tabla.periodos.flatMap { it.asignaturas }).promedioPonderado
        if (acumuladoImpreso != null && acumuladoImpreso != acumuladoCalculado) {
            add(AdvertenciaDeImportacion("acumulado_no_coincide", "El promedio acumulado no coincide con el del SIRA."))
        }
    }
