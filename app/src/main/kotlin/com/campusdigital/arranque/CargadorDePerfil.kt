package com.campusdigital.arranque

import com.campusdigital.core.model.RepositorioDePerfil

/**
 * Decide si la app arranca en onboarding o directamente en el perfil.
 *
 * La consulta es local: no se hace ninguna petición de red, así que la primera
 * ejecución funciona sin conexión (criterio de la fase 3.2).
 */
class CargadorDePerfil(
    private val repositorio: RepositorioDePerfil,
) {
    suspend fun cargar(): ArranqueDePerfil {
        val perfil = repositorio.obtener()
        return if (perfil == null) {
            ArranqueDePerfil.Onboarding
        } else {
            ArranqueDePerfil.Listo(perfil)
        }
    }
}
