package com.campusdigital.core.domain.academico

/**
 * Quita la cabecera y el pie que imprime el navegador al convertir el SIRA a
 * PDF (plan 4.3).
 *
 * Se filtran las líneas que el navegador añade (fecha y hora, URL y número de
 * página) y, cuando varias páginas comparten la misma primera línea, se trata
 * como título de impresión y se retira. El contenido del tabulado no se toca.
 */
object FiltroDePagina {
    private const val MAXIMO_LINEAS_REPETIDAS = 2

    private val FECHA_HORA =
        Regex(
            """^\d{1,2}[/-]\d{1,2}[/-]\d{2,4}(?:[,\s]+\d{1,2}:\d{2}(?::\d{2})?)?$""",
        )

    private val PAGINA =
        Regex(
            """^(?:\d+\s*/\s*\d+|p[áa]gina\s+\d+\s+de\s+\d+|page\s+\d+\s+of\s+\d+)$""",
            RegexOption.IGNORE_CASE,
        )

    private val URL =
        Regex(
            """^(?:https?://|file://|about:blank)\S*$""",
            RegexOption.IGNORE_CASE,
        )

    private val MARCAS_DE_IMPRESION =
        listOf(
            "impreso el",
            "impreso por",
            "fecha de impresión",
            "hora de impresión",
        )

    private val CABECERA_DE_TABLA = Regex("""^(?:C[ÓO]DIGO\b|CANCELACI[ÓO]N/)""", RegexOption.IGNORE_CASE)

    /** Filtra una sola página y descarta además las líneas vacías. */
    fun filtrarPagina(lineas: List<String>): List<String> = lineas.map { it.trim() }.filterNot(::esCabeceraOPie)

    /**
     * Filtra varias páginas y retira el título repetido al inicio.
     *
     * Se comparan las primeras líneas ya limpias: si todas las páginas
     * empiezan igual, esa línea es cabecera de impresión y se elimina. Se
     * repite como máximo [MAXIMO_LINEAS_REPETIDAS] veces para no comerse el
     * contenido cuando una página empieza distinto.
     */
    fun filtrarPaginas(paginas: List<List<String>>): List<List<String>> =
        filtrarPaginas(paginas.map { pagina -> pagina.map(String::trim) }) { it }

    /** Aplica el filtro sin perder las posiciones de las líneas. */
    internal fun <T> filtrarPaginas(
        paginas: List<List<T>>,
        texto: (T) -> String,
    ): List<List<T>> {
        var limpias = paginas.map { pagina -> pagina.filterNot { esCabeceraOPie(texto(it)) } }
        if (limpias.size < 2) return limpias
        repeat(MAXIMO_LINEAS_REPETIDAS) {
            val primeras = limpias.map { it.firstOrNull()?.let(texto) }
            if (primeras.all { it != null && puedeSerTitulo(it) } && primeras.distinct().size == 1) {
                limpias = limpias.map { it.drop(1) }
            }
        }
        return limpias
    }

    private fun puedeSerTitulo(texto: String): Boolean =
        ':' !in texto && texto.none(Char::isDigit) && !CABECERA_DE_TABLA.containsMatchIn(texto)

    /** Indica si [linea] es una cabecera o un pie reconocible del navegador. */
    fun esCabeceraOPie(linea: String): Boolean {
        val limpia = linea.trim()
        if (limpia.isEmpty()) return true
        if (FECHA_HORA.matches(limpia)) return true
        if (PAGINA.matches(limpia)) return true
        if (URL.matches(limpia)) return true
        val minusculas = limpia.lowercase()
        return MARCAS_DE_IMPRESION.any { minusculas.startsWith(it) }
    }
}
