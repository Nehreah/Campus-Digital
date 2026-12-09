package com.campusdigital.datos

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Abre la base en la primera consulta y no antes.
 *
 * Generar la clave del Keystore y leer las preferencias no deben ocurrir en el
 * hilo principal durante el arranque; el [lazy] se crea dentro de una
 * corrutina de E/S.
 */
class RepositorioDePerfilDiferido(
    private val crear: () -> RepositorioDePerfil,
) : RepositorioDePerfil {
    private val real: RepositorioDePerfil by lazy(LazyThreadSafetyMode.SYNCHRONIZED, crear)

    override suspend fun obtener(): Perfil? = withContext(Dispatchers.IO) { real.obtener() }

    override suspend fun guardar(perfil: Perfil): Resultado<Unit> = withContext(Dispatchers.IO) { real.guardar(perfil) }

    override suspend fun borrar() {
        withContext(Dispatchers.IO) { real.borrar() }
    }
}
