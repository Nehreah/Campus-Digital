package com.campusdigital

import android.app.Application
import com.campusdigital.di.ComponenteApp
import com.campusdigital.di.crearComponenteApp

/** Application que conserva el grafo de dependencias entre actividades. */
class AplicacionCampusDigital : Application() {
    val componente: ComponenteApp by lazy { crearComponenteApp(this, this) }
}
