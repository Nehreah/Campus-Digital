package com.campusdigital.core.security.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.campusdigital.core.model.feed.AjustesDelFeed
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Guarda los ajustes del feed y los IDs ya notificados cifrados en DataStore (plan 9.5).
 */
class AlmacenDeAjustesFeedDataStore(
    private val datos: DataStore<Preferences>,
    private val cifrador: CifradorDePreferencias,
) : RepositorioAjustesFeed {
    override fun observar(): Flow<AjustesDelFeed> = datos.data.map(::leerAjustes)

    override suspend fun obtener(): AjustesDelFeed = observar().first()

    override suspend fun guardar(ajustes: AjustesDelFeed) {
        val serializado =
            listOf(
                ajustes.notificarNoticias,
                ajustes.notificarNotificaciones,
                ajustes.notificarAlertas,
                ajustes.imagenesSoloWifi,
                ajustes.intervaloAcotadoHoras,
            ).joinToString("|")
        datos.edit { prefs ->
            prefs[CLAVE_AJUSTES] = cifrador.cifrar(serializado, CLAVE_AJUSTES.name)
        }
    }

    override suspend fun idsYaNotificados(): Set<String> {
        val cifrado = datos.data.first()[CLAVE_IDS] ?: return emptySet()
        val plano = cifrador.descifrar(cifrado, CLAVE_IDS.name) ?: return emptySet()
        return plano.split("\n").mapNotNull { it.trim().ifBlank { null } }.toSet()
    }

    override suspend fun marcarNotificados(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val actuales = idsYaNotificados()
        val combinados = (actuales.toList() + ids).distinct().takeLast(MAXIMO_IDS_RECORDADOS)
        datos.edit { prefs ->
            prefs[CLAVE_IDS] = cifrador.cifrar(combinados.joinToString("\n"), CLAVE_IDS.name)
        }
    }

    private fun leerAjustes(prefs: Preferences): AjustesDelFeed {
        val cifrado = prefs[CLAVE_AJUSTES] ?: return AjustesDelFeed()
        val plano = cifrador.descifrar(cifrado, CLAVE_AJUSTES.name) ?: return AjustesDelFeed()
        val partes = plano.split("|")
        if (partes.size != 5) return AjustesDelFeed()
        return AjustesDelFeed(
            notificarNoticias = partes[0].toBooleanStrictOrNull() ?: true,
            notificarNotificaciones = partes[1].toBooleanStrictOrNull() ?: true,
            notificarAlertas = partes[2].toBooleanStrictOrNull() ?: true,
            imagenesSoloWifi = partes[3].toBooleanStrictOrNull() ?: true,
            intervaloHoras = partes[4].toIntOrNull() ?: AjustesDelFeed.INTERVALO_POR_DEFECTO_HORAS,
        )
    }

    private companion object {
        const val MAXIMO_IDS_RECORDADOS = 500
        val CLAVE_AJUSTES = stringPreferencesKey("feed_ajustes_v1")
        val CLAVE_IDS = stringPreferencesKey("feed_ids_notificados_v1")
    }
}
