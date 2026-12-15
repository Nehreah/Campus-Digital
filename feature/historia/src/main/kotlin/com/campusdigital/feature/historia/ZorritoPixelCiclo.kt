package com.campusdigital.feature.historia

/** Contrato puro de las cuatro hojas de 48 px. Las duraciones coinciden con manifest.json. */
enum class ZorritoPixelEstado(
    val repetible: Boolean,
    val estable: Int,
    private vararg val duraciones: Int,
) {
    ESPERA(true, 0, 200, 200, 180, 200),
    PISTA(true, 0, 180, 180, 200, 180, 180, 240),
    HALLAZGO(false, 5, 120, 120, 140, 160, 180, 250),
    REFLEXION(true, 0, 300, 350, 180, 350);

    val cantidad: Int get() = duraciones.size
    val duracionTotal: Int get() = duraciones.sum()
    fun duracion(frame: Int): Long = duraciones[frame].toLong()
    fun siguiente(frame: Int): Int? {
        require(frame in 0 until cantidad)
        return when {
            frame + 1 < cantidad -> frame + 1
            repetible -> 0
            else -> null
        }
    }
}

/** Escala física entera. Cero significa que no hay sitio para dibujar sin reducir el sprite. */
internal fun escalaZorritoPixel(anchoPx: Int, altoPx: Int): Int =
    (minOf(anchoPx, altoPx).coerceAtLeast(0) / 48)
