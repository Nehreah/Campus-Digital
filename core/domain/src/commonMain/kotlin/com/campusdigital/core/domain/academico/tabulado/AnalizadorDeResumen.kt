package com.campusdigital.core.domain.academico.tabulado

/**
 * Lee el bloque «Resumen de Finalización por periodo» del SIRA (plan 4.6).
 *
 * El PDF imprime las etiquetas y los valores en columnas, pero el orden textual
 * cambia según la versión del navegador: el promedio semestral puede quedar
 * antes o después de su etiqueta. Por eso se prueba primero la forma observada
 * en el tabulado real y después la forma más obvia.
 */
internal object AnalizadorDeResumen {
    private val ESPACIOS = Regex("""\s+""")

    private val MATRICULADOS = Regex("""Créditos Matriculados:\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val APROBADOS = Regex("""Núm\.\s*Créd\.\s*Aprobados\s*:\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val ACUMULADOS = Regex("""Créditos Acumulados:\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val PROMEDIO_ANTES_DE_ACUMULADOS =
        Regex("""([0-9]+[.,][0-9]+)\s+Créditos Acumulados""", RegexOption.IGNORE_CASE)
    private val PROMEDIO_DESPUES_DE_ETIQUETA =
        Regex("""Promedio Semestral\s*:\s*([0-9]+[.,][0-9]+)""", RegexOption.IGNORE_CASE)
    private val ESTIMULO = Regex("""Puesto ocupado:\s*(\d+)""", RegexOption.IGNORE_CASE)
    private val PROMEDIO_ACUMULADO =
        Regex("""Promedio Total Acumulado del estudiante:\s*([0-9]+[.,][0-9]+)""", RegexOption.IGNORE_CASE)
    private val PROMEDIO_ACUMULADO_ANTES =
        Regex("""([0-9]+[.,][0-9]+)\s+Promedio Total Acumulado del estudiante""", RegexOption.IGNORE_CASE)

    fun analizar(texto: String): ResumenDePeriodo {
        val plano = texto.replace(ESPACIOS, " ")
        return ResumenDePeriodo(
            creditosMatriculados = entero(MATRICULADOS, plano),
            creditosAprobados = entero(APROBADOS, plano),
            creditosAcumulados = entero(ACUMULADOS, plano),
            promedioSemestral =
                decimal(PROMEDIO_ANTES_DE_ACUMULADOS, plano)
                    ?: decimal(PROMEDIO_DESPUES_DE_ETIQUETA, plano),
            estimuloPuesto = if (plano.contains("MULOS", ignoreCase = true)) entero(ESTIMULO, plano) else null,
        )
    }

    fun promedioAcumulado(texto: String): Double? {
        val plano = texto.replace(ESPACIOS, " ")
        return decimal(PROMEDIO_ACUMULADO, plano) ?: decimal(PROMEDIO_ACUMULADO_ANTES, plano)
    }

    private fun entero(
        patron: Regex,
        texto: String,
    ): Int {
        val grupo = patron.find(texto)?.groupValues?.get(1) ?: return 0
        return grupo.toIntOrNull() ?: 0
    }

    private fun decimal(
        patron: Regex,
        texto: String,
    ): Double? {
        val grupo = patron.find(texto)?.groupValues?.get(1) ?: return null
        return grupo.replace(',', '.').toDoubleOrNull()
    }
}
