package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico

/**
 * Analiza el rango de periodo que imprime el SIRA (plan 4.3).
 *
 * El PDF lo escribe como `AGOSTO/2025 - DICIEMBRE/2025`, a veces dentro de una
 * línea con más texto. Se busca el primer rango completo y se devuelve el
 * [PeriodoAcademico] con su clave corta (`II-2025`). Un texto sin rango o con
 * el fin antes del inicio devuelve un fallo seguro.
 */
object AnalizadorDePeriodo {
    private const val ANIO_MINIMO = 1900
    private const val ANIO_MAXIMO = 2100

    private const val MESES =
        "ENERO|FEBRERO|MARZO|ABRIL|MAYO|JUNIO|JULIO|AGOSTO|SEPTIEMBRE|OCTUBRE|NOVIEMBRE|DICIEMBRE"

    private val RANGO =
        Regex(
            pattern =
                "($MESES)\\s*/\\s*(\\d{4})\\s*[-–—]\\s*" +
                    "($MESES)\\s*/\\s*(\\d{4})",
            option = RegexOption.IGNORE_CASE,
        )

    fun analizar(texto: String): Resultado<PeriodoAcademico> {
        val coincidencia =
            RANGO.find(texto)
                ?: return fallo(
                    "periodo_ilegible",
                    "No se encontró un rango de periodo académico.",
                )

        val mesInicio = MesAcademico.desdeNombre(coincidencia.groupValues[1])
        val mesFin = MesAcademico.desdeNombre(coincidencia.groupValues[3])
        if (mesInicio == null || mesFin == null) {
            return fallo("periodo_ilegible", "El periodo trae un mes desconocido.")
        }

        val anioInicio = coincidencia.groupValues[2].toIntOrNull()
        val anioFin = coincidencia.groupValues[4].toIntOrNull()
        val inicio = anioInicio?.let { claveDeAnio(it, mesInicio) }
        val fin = anioFin?.let { claveDeAnio(it, mesFin) }
        if (inicio == null || fin == null) {
            return fallo("periodo_anio_invalido", "El periodo trae un año fuera de rango.")
        }
        if (fin <= inicio) {
            return fallo("periodo_invertido", "El periodo termina antes de empezar.")
        }

        return Resultado.Exito(
            PeriodoAcademico(
                anioInicio = anioInicio,
                mesInicio = mesInicio,
                anioFin = anioFin,
                mesFin = mesFin,
            ),
        )
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))

    private fun anioValido(anio: Int?): Boolean = anio != null && anio in ANIO_MINIMO..ANIO_MAXIMO

    /** Clave comparable del mes, o `null` si el año se sale del rango. */
    private fun claveDeAnio(
        anio: Int,
        mes: MesAcademico,
    ): Int? = if (anioValido(anio)) anio * MESES_POR_ANIO + mes.numero else null

    private const val MESES_POR_ANIO = 12
}
