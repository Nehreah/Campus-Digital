package com.campusdigital.arranque

import com.campusdigital.core.model.Perfil

/** Estado inicial de la app mientras se comprueba si ya existe un perfil. */
sealed interface ArranqueDePerfil {
    /** Todavía se está leyendo la base local. */
    data object Cargando : ArranqueDePerfil

    /** Primera ejecución: hay que pedir el nombre. */
    data object Onboarding : ArranqueDePerfil

    /** Ya hay un perfil guardado; se puede abrir la app con normalidad. */
    data class Listo(
        val perfil: Perfil,
    ) : ArranqueDePerfil
}
