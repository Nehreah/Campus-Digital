package com.campusdigital

import android.app.Application
import com.campusdigital.datos.FeedApp
import com.campusdigital.di.ComponenteApp
import com.campusdigital.di.crearComponenteApp
import com.campusdigital.platform.notifications.EjecutorSincronizacionFeed

/** Application que conserva el grafo de dependencias y ejecuta tareas en segundo plano. */
class AplicacionCampusDigital :
    Application(),
    EjecutorSincronizacionFeed {
    val componente: ComponenteApp by lazy { crearComponenteApp(this) }

    override fun onCreate() {
        super.onCreate()
        componente.notificadorFeed.crearCanales()
        if (componente.sincronizadorFeed.actualizacionDisponible) componente.programadorFeed.programar()
        else componente.programadorFeed.cancelar()
    }

    override suspend fun ejecutarSincronizacionFeed(): Boolean =
        FeedApp.sincronizarYNotificar(
            contexto = this,
            sincronizador = componente.sincronizadorFeed,
            ajustesRepo = componente.ajustesFeed,
            notificador = componente.notificadorFeed,
        )
}
