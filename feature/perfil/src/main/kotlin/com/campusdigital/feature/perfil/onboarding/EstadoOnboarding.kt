package com.campusdigital.feature.perfil.onboarding

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.model.Perfil

/**
 * Estado de la pantalla de primera ejecución (plan 3.2).
 *
 * Solo se pide el nombre: el resto de campos del perfil es opcional y se puede
 * completar más adelante. [guardando] evita enviar dos guardados con un doble
 * toque.
 */
data class EstadoOnboarding(
    val nombre: String = "",
    val errorNombre: ErrorDeOperacion? = null,
    val errorGeneral: ErrorDeOperacion? = null,
    val guardando: Boolean = false,
) {
    /** El botón solo se habilita cuando hay un nombre y no hay guardado en curso. */
    val puedeGuardar: Boolean
        get() = nombre.isNotBlank() && !guardando
}

/** Eventos de un solo disparo que la pantalla traduce en navegación. */
sealed interface EventoOnboarding {
    /** El perfil quedó guardado; la app puede pasar a la pantalla principal. */
    data class Guardado(
        val perfil: Perfil,
    ) : EventoOnboarding
}
