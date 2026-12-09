package com.campusdigital.pruebas

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil

/** Repositorio en memoria para las pruebas JVM del arranque. */
class RepositorioDePerfilFalso(
    var perfil: Perfil? = null,
) : RepositorioDePerfil {
    var llamadasAGuardar: Int = 0

    override suspend fun obtener(): Perfil? = perfil

    override suspend fun guardar(perfil: Perfil): Resultado<Unit> {
        llamadasAGuardar++
        this.perfil = perfil
        return Resultado.Exito(Unit)
    }

    override suspend fun borrar() {
        perfil = null
    }
}
