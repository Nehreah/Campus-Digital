package com.campusdigital.core.domain.feed

/**
 * Analizador puro de marcas temporales ISO-8601 con zona explícita (`Z` o `±HH:MM`).
 *
 * Evita dependencias de `java.time` en `commonMain` y convierte a segundos Epoch
 * UTC para validar caducidad y vencimiento de entradas de forma determinista.
 */
object InstanteUtcIso {
    private val PATRON =
        Regex("""^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(Z|([+-])(\d{2}):(\d{2}))$""")
    private val DIAS_POR_MES = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    /** Convierte una marca ISO-8601 válida en segundos Epoch UTC o devuelve `null`. */
    fun aEpochSegundos(texto: String): Long? {
        val m = PATRON.matchEntire(texto.trim()) ?: return null
        val anio = m.groupValues[1].toInt()
        val mes = m.groupValues[2].toInt()
        val dia = m.groupValues[3].toInt()
        val hora = m.groupValues[4].toInt()
        val minuto = m.groupValues[5].toInt()
        val segundo = m.groupValues[6].toInt()
        val desplazamiento = desplazamientoSegundos(m) ?: return null

        val fechaOk = anio in 1970..2199 && mes in 1..12 && dia in 1..diasDelMes(anio, mes)
        val horaOk = hora in 0..23 && minuto in 0..59 && segundo in 0..59
        if (!fechaOk || !horaOk) return null

        val dias = diasDesdeEpoca(anio, mes, dia)
        val local = dias * 86_400L + hora * 3_600L + minuto * 60L + segundo
        return local - desplazamiento
    }

    private fun desplazamientoSegundos(m: MatchResult): Long? {
        val zona = m.groupValues[7]
        if (zona == "Z") return 0L
        val signo = if (m.groupValues[8] == "-") -1L else 1L
        val horas = m.groupValues[9].toInt()
        val minutos = m.groupValues[10].toInt()
        val fueraDeRango = horas !in 0..18 || minutos !in 0..59
        val limiteDeDieciocho = horas == 18 && minutos > 0
        return if (fueraDeRango || limiteDeDieciocho) {
            null
        } else {
            signo * (horas * 3_600L + minutos * 60L)
        }
    }

    private fun diasDelMes(
        anio: Int,
        mes: Int,
    ): Int = if (mes == 2 && esBisiesto(anio)) 29 else DIAS_POR_MES[mes - 1]

    private fun esBisiesto(anio: Int): Boolean = (anio % 4 == 0 && anio % 100 != 0) || anio % 400 == 0

    // Algoritmo civil-from-days (Hinnant) para evitar tablas mutables.
    private fun diasDesdeEpoca(
        anio: Int,
        mes: Int,
        dia: Int,
    ): Long {
        val a = anio - if (mes <= 2) 1 else 0
        val era = a / 400
        val yoe = a - era * 400
        val doy = (153 * (mes + if (mes > 2) -3 else 9) + 2) / 5 + dia - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097L + doe - 719_468L
    }
}
