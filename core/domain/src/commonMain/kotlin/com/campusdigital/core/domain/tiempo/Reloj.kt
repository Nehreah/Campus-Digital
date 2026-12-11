package com.campusdigital.core.domain.tiempo

import com.campusdigital.core.model.tiempo.MomentoLocal

/**
 * Fuente del instante local (plan 6.9).
 *
 * La implementación vive en `:app` y usa la zona America/Bogota. El dominio y
 * las pantallas reciben esta interfaz para poder probar con un momento fijo.
 */
fun interface Reloj {
    fun ahora(): MomentoLocal
}
