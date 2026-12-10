package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.ClaveDeAsignatura
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura

/**
 * Revisa el tabulado antes de fusionarlo y guardarlo (plan 4.7).
 *
 * No aborta por una fila dudosa: acumula advertencias para que la vista previa
 * las muestre (fase 4.8). Solo falla si el resultado no tiene ningún periodo.
 * Las filas duplicadas dentro de la misma importación se descartan para que la
 * clave periodo + código + grupo sea única.
 */
object ValidadorDeImportacion {
    private const val CREDITOS_MAXIMOS = 30
    private const val NOTA_MINIMA = 0.0
    private const val NOTA_MAXIMA = 5.0

    private val FECHA_ISO = Regex("""^\d{4}-\d{2}-\d{2}$""")

    fun validar(tabla: TablaDeTabulado): Resultado<TablaDeTabulado> {
        if (tabla.periodos.isEmpty()) {
            return Resultado.Fallo(
                ErrorDeOperacion(
                    codigo = "sin_periodos",
                    mensaje = "El tabulado no trae periodos que se puedan guardar.",
                ),
            )
        }

        val advertencias = tabla.advertencias.toMutableList()
        val periodos = tabla.periodos.map { periodo -> validarPeriodo(periodo, advertencias) }

        return Resultado.Exito(
            tabla.copy(
                periodos = periodos,
                advertencias = advertencias.distinctBy { advertencia -> advertencia.codigo to advertencia.mensaje },
            ),
        )
    }

    private fun validarPeriodo(
        periodo: TablaDePeriodo,
        advertencias: MutableList<AdvertenciaDeImportacion>,
    ): TablaDePeriodo {
        advertencias += validarResumen(periodo)

        val claves = mutableSetOf<ClaveDeAsignatura>()
        val asignaturas =
            periodo.asignaturas.mapNotNull { asignatura ->
                val clave = ClaveDeAsignatura.de(asignatura)
                when {
                    clave.codigo.isBlank() || clave.grupo.isBlank() -> {
                        advertencias +=
                            aviso(
                                "campo_vacio",
                                "Se descartó una asignatura sin código o sin grupo.",
                            )
                        null
                    }
                    !claves.add(clave) -> {
                        advertencias +=
                            aviso(
                                "asignatura_duplicada",
                                "Se descartó ${clave.codigo}-${clave.grupo} repetida en el mismo periodo.",
                            )
                        null
                    }
                    else -> {
                        advertencias += validarAsignatura(asignatura)
                        asignatura
                    }
                }
            }

        return periodo.copy(asignaturas = asignaturas)
    }

    private fun validarAsignatura(asignatura: AsignaturaCursada): List<AdvertenciaDeImportacion> {
        val avisos = mutableListOf<AdvertenciaDeImportacion>()
        val referencia = "${asignatura.codigo}-${asignatura.grupo}"

        if (asignatura.nombre.isBlank()) {
            avisos += aviso("nombre_ilegible", "La asignatura $referencia no tiene nombre.")
        }
        if (asignatura.creditos !in 1..CREDITOS_MAXIMOS) {
            avisos +=
                aviso(
                    "creditos_invalidos",
                    "Los créditos de $referencia no son válidos: ${asignatura.creditos}.",
                )
        }
        val nota = asignatura.nota
        if (nota != null && nota !in NOTA_MINIMA..NOTA_MAXIMA) {
            avisos += aviso("nota_invalida", "La nota de $referencia está fuera de 0 a 5: $nota.")
        }
        val fecha = asignatura.fechaCancelacion
        if (fecha != null && !FECHA_ISO.matches(fecha)) {
            avisos += aviso("fecha_invalida", "La fecha de cancelación de $referencia no es ISO: $fecha.")
        }
        if (asignatura.estado == EstadoAsignatura.CANCELADA && fecha == null) {
            avisos += aviso("cancelacion_sin_fecha", "$referencia está cancelada pero no trae fecha.")
        }
        if (asignatura.estado == EstadoAsignatura.CURSADA && fecha != null) {
            avisos += aviso("fecha_sin_cancelacion", "$referencia trae fecha de cancelación pero no está cancelada.")
        }
        return avisos
    }

    private fun validarResumen(periodo: TablaDePeriodo): List<AdvertenciaDeImportacion> {
        val resumen = periodo.resumen
        val avisos = mutableListOf<AdvertenciaDeImportacion>()
        if (resumen.creditosMatriculados < 0 ||
            resumen.creditosAprobados < 0 ||
            resumen.creditosAcumulados < 0
        ) {
            avisos += aviso("resumen_invalido", "El resumen de ${periodo.periodo.clave} trae créditos negativos.")
        }
        val promedio = resumen.promedioSemestral
        if (promedio != null && promedio !in NOTA_MINIMA..NOTA_MAXIMA) {
            avisos +=
                aviso(
                    "promedio_invalido",
                    "El promedio semestral de ${periodo.periodo.clave} está fuera de 0 a 5: $promedio.",
                )
        }
        return avisos
    }

    private fun aviso(
        codigo: String,
        mensaje: String,
    ): AdvertenciaDeImportacion = AdvertenciaDeImportacion(codigo, mensaje)
}
