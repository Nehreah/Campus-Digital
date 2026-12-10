package com.campusdigital.core.domain.academico

/**
 * Normaliza nombres propios que vienen en mayúsculas desde el SIRA (plan 4.4).
 *
 * El tabulado imprime el nombre como apellidos primero y todo en mayúsculas
 * (`CONTRERAS DIAZ JAVIER FELIPE`). Se pasa a formato de título y se dejan en
 * minúscula las partículas habituales (`de`, `del`, `la`, `y`…). El orden de
 * las palabras no se altera: la decisión entre «Nombres Apellidos» y el orden
 * del SIRA sigue abierta (anexo 15.6) y la vista previa permite confirmarlo.
 */
object NormalizadorDeNombre {
    private val ESPACIOS = Regex("\\s+")

    private val PARTICULAS =
        setOf(
            "a",
            "al",
            "con",
            "de",
            "del",
            "e",
            "en",
            "la",
            "las",
            "los",
            "para",
            "por",
            "y",
        )

    fun normalizar(texto: String): String {
        val palabras = texto.trim().split(ESPACIOS).filter { it.isNotEmpty() }
        return palabras
            .mapIndexed { indice, palabra ->
                val minuscula = palabra.lowercase()
                if (indice > 0 && minuscula in PARTICULAS) minuscula else capitalizar(palabra)
            }.joinToString(" ")
    }

    private fun capitalizar(palabra: String): String =
        palabra.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}
