package com.campusdigital.actualizaciones

import android.app.Activity
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp

/** Une el contrato común de comprobación con la acción específica del sabor. */
interface CoordinadorActualizacion {
    val gestor: GestorActualizacionesApp

    fun iniciarActualizacion(actividad: Activity)
}
