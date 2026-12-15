package com.campusdigital.core.common.texto

/**
 * Normaliza cadenas en español quitando tildes, diéresis y mayúsculas para
 * búsqueda sin conexión y construcción de índices FTS (plan 8.7, 11.4 y 12.3).
 *
 * Implementado sin `java.text.Normalizer` para conservar compatibilidad total
 * con Kotlin Multiplatform (`commonMain`).
 */
object NormalizadorDeBusqueda {
    fun normalizar(texto: String): String {
        if (texto.isBlank()) return ""
        val sb = StringBuilder(texto.length)
        var espacioPendiente = false
        for (c in texto.trim().lowercase()) {
            if (c.category == CharCategory.NON_SPACING_MARK ||
                c.category == CharCategory.COMBINING_SPACING_MARK ||
                c.category == CharCategory.ENCLOSING_MARK
            ) continue
            val base = quitarTilde(c)
            if (base.isLetterOrDigit()) {
                if (espacioPendiente && sb.isNotEmpty()) sb.append(' ')
                sb.append(base)
                espacioPendiente = false
            } else {
                espacioPendiente = true
            }
        }
        return sb.toString()
    }

    private fun quitarTilde(c: Char): Char =
        when (c) {
            'á', 'à', 'ä', 'â', 'ã' -> 'a'
            'é', 'è', 'ë', 'ê' -> 'e'
            'í', 'ì', 'ï', 'î' -> 'i'
            'ó', 'ò', 'ö', 'ô', 'õ' -> 'o'
            'ú', 'ù', 'ü', 'û' -> 'u'
            'ñ' -> 'n'
            'ç' -> 'c'
            else -> c
        }
}
