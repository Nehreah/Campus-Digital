package com.campusdigital.core.model.feed

import kotlinx.coroutines.flow.Flow

/**
 * Preferencias de sincronización y avisos del feed firmado (plan 8.10 y 9.5).
 */
data class AjustesDelFeed(
    val notificarNoticias: Boolean = true,
    val notificarNotificaciones: Boolean = true,
    val notificarAlertas: Boolean = true,
    val imagenesSoloWifi: Boolean = true,
    val intervaloHoras: Int = INTERVALO_POR_DEFECTO_HORAS,
) {
    val intervaloAcotadoHoras: Int
        get() = intervaloHoras.coerceIn(INTERVALO_MINIMO_HORAS, INTERVALO_MAXIMO_HORAS)

    companion object {
        const val INTERVALO_MINIMO_HORAS = 6
        const val INTERVALO_POR_DEFECTO_HORAS = 8
        const val INTERVALO_MAXIMO_HORAS = 12
    }
}

/** Almacén persistente de ajustes del feed y registro de entradas ya notificadas. */
interface RepositorioAjustesFeed {
    fun observar(): Flow<AjustesDelFeed>

    suspend fun obtener(): AjustesDelFeed

    suspend fun guardar(ajustes: AjustesDelFeed)

    suspend fun idsYaNotificados(): Set<String>

    suspend fun marcarNotificados(ids: Collection<String>)
}
