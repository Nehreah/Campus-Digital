package com.campusdigital.core.model

import com.campusdigital.core.common.resultado.Resultado

/**
 * CRUD del perfil (plan 2.2). La implementación vive en `:core:database`;
 * el dominio solo conoce esta interfaz y el tipo [Resultado].
 */
interface RepositorioDePerfil {
    /** Devuelve el perfil guardado o `null` si todavía no existe. */
    suspend fun obtener(): Perfil?

    /**
     * Crea o reemplaza el perfil completo. Falla con
     * `nombre_obligatorio` si el nombre está en blanco.
     */
    suspend fun guardar(perfil: Perfil): Resultado<Unit>

    /** Elimina el perfil (el usuario puede volver a empezar de cero). */
    suspend fun borrar()
}
