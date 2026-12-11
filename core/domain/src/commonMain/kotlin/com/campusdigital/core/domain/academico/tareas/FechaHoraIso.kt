package com.campusdigital.core.domain.academico.tareas

/**
 * Fechas y horas locales de una tarea (plan 8.5.3).
 *
 * Se guardan como texto ISO-8601 sin zona (`AAAA-MM-DDTHH:MM`) en
 * America/Bogota. No se usa una librería de fechas para mantener el dominio
 * multiplataforma y sin dependencias nuevas; el formato fijo permite comparar
 * cadenas para saber qué tarea vence primero.
 */
object FechaHoraIso {
    /** Patrón que debe cumplir una fecha de tarea. */
    const val PATRON = """\d{4}-\d{2}-\d{2}T\d{2}:\d{2}"""

    /** Hora que se asume cuando el estudiante no escribe una. */
    const val HORA_POR_DEFECTO = "23:59"

    private val FORMATO = Regex("^$PATRON$")
    private val DIAS_POR_MES = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    /** Comprueba formato y rangos reales (por ejemplo, rechaza el 30 de febrero). */
    fun esValida(valor: String): Boolean {
        if (!FORMATO.matches(valor)) return false
        val anio = valor.substring(0, 4).toInt()
        val mes = valor.substring(5, 7).toInt()
        val dia = valor.substring(8, 10).toInt()
        val hora = valor.substring(11, 13).toInt()
        val minuto = valor.substring(14, 16).toInt()
        return esFechaValida(anio, mes, dia) && esHoraValida(hora, minuto)
    }

    private fun esFechaValida(
        anio: Int,
        mes: Int,
        dia: Int,
    ): Boolean {
        if (anio < 1 || mes !in 1..12) return false
        return dia in 1..diasDelMes(anio, mes)
    }

    private fun esHoraValida(
        hora: Int,
        minuto: Int,
    ): Boolean = hora in 0..23 && minuto in 0..59

    private fun diasDelMes(
        anio: Int,
        mes: Int,
    ): Int = if (mes == 2 && esBisiesto(anio)) 29 else DIAS_POR_MES[mes - 1]

    private fun esBisiesto(anio: Int): Boolean = (anio % 4 == 0 && anio % 100 != 0) || anio % 400 == 0
}
