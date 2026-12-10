package com.campusdigital.core.domain.academico.tabulado

import kotlinx.serialization.Serializable

/**
 * Palabra del tabulado con su caja en la página (plan 4.5).
 *
 * `x` crece a la derecha e `y` hacia abajo, igual que en el lector de PDF. El
 * analizador usa `x` para anclar cada palabra a una columna y `y` para saber a
 * qué fila pertenece.
 */
@Serializable
data class FragmentoDeTabulado(
    val texto: String,
    val x: Float,
    val y: Float,
    val ancho: Float = 0f,
    val alto: Float = 0f,
)

/** Línea del tabulado con sus palabras y la página de origen. */
@Serializable
data class LineaDeTabulado(
    val pagina: Int,
    val y: Float,
    val fragmentos: List<FragmentoDeTabulado>,
) {
    /** Texto de la línea, útil para el encabezado y los resúmenes. */
    val texto: String
        get() = fragmentos.joinToString(" ") { it.texto }
}
