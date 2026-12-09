package com.campusdigital.core.security.preferencias

import kotlinx.coroutines.flow.Flow

/** Acceso observable a las preferencias de seguridad (plan 2.4). */
interface AlmacenDePreferencias {
    val preferencias: Flow<PreferenciasDeSeguridad>

    /**
     * Aplica [transformar] sobre el valor actual y persiste el resultado.
     * Se hace en una sola edición para que dos pantallas no se pisen.
     */
    suspend fun actualizar(transformar: (PreferenciasDeSeguridad) -> PreferenciasDeSeguridad)
}
