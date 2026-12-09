package com.campusdigital.core.security.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Preferencias de seguridad cifradas con AEAD y guardadas en DataStore (2.4).
 *
 * DataStore no cifra por sí solo, así que cada valor se cifra antes de
 * escribirlo. Los nombres de las preferencias no son secretos; los valores sí.
 */
class AlmacenDePreferenciasDataStore(
    private val datos: DataStore<Preferences>,
    private val cifrador: CifradorDePreferencias,
) : AlmacenDePreferencias {
    override val preferencias: Flow<PreferenciasDeSeguridad> =
        datos.data
            .catch { error ->
                // Un archivo ilegible se trata como vacío: se vuelve a los
                // valores por defecto en vez de impedir abrir la app.
                if (error is IOException) emit(emptyPreferences()) else throw error
            }.map(::leerPreferencias)

    override suspend fun actualizar(transformar: (PreferenciasDeSeguridad) -> PreferenciasDeSeguridad) {
        datos.edit { actuales ->
            val nuevas = transformar(leerPreferencias(actuales))
            actuales.escribirBooleano(CLAVE_BLOQUEO_BIOMETRICO, nuevas.bloqueoBiometrico)
            actuales.escribirBooleano(CLAVE_CAPTURAS_BLOQUEADAS, nuevas.capturasBloqueadas)
        }
    }

    private fun leerPreferencias(datos: Preferences): PreferenciasDeSeguridad =
        PreferenciasDeSeguridad(
            bloqueoBiometrico = leerBooleano(datos, CLAVE_BLOQUEO_BIOMETRICO) ?: false,
            capturasBloqueadas = leerBooleano(datos, CLAVE_CAPTURAS_BLOQUEADAS) ?: false,
        )

    private fun leerBooleano(
        datos: Preferences,
        clave: String,
    ): Boolean? =
        datos[stringPreferencesKey(clave)]
            ?.let { cifrado -> cifrador.descifrar(cifrado, clave) }
            ?.toBooleanStrictOrNull()

    private fun androidx.datastore.preferences.core.MutablePreferences.escribirBooleano(
        clave: String,
        valor: Boolean,
    ) {
        this[stringPreferencesKey(clave)] = cifrador.cifrar(valor.toString(), clave)
    }

    private companion object {
        const val CLAVE_BLOQUEO_BIOMETRICO = "bloqueo_biometrico"
        const val CLAVE_CAPTURAS_BLOQUEADAS = "capturas_bloqueadas"
    }
}
