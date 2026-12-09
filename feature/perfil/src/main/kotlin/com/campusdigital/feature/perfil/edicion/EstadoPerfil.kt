package com.campusdigital.feature.perfil.edicion

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.domain.perfil.CampoDePerfil
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta

/**
 * Estado de la pantalla de perfil (plan 3.3).
 *
 * [perfil] es el borrador que se está editando; [original] guarda la última
 * versión persistida para poder cancelar sin perderla. Los errores se indexan
 * por campo para que el formulario los muestre todos a la vez.
 */
data class EstadoPerfil(
    val perfil: Perfil,
    val original: Perfil,
    val editando: Boolean = false,
    val errores: Map<CampoDePerfil, ErrorDeOperacion> = emptyMap(),
    val errorGeneral: ErrorDeOperacion? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,
)

/** Eventos de un solo disparo que la pantalla entrega a la app. */
sealed interface EventoPerfil {
    /** El perfil quedó guardado; la navegación puede actualizar su copia. */
    data class Guardado(
        val perfil: Perfil,
    ) : EventoPerfil
}

/**
 * Acciones que la pantalla delega en el ViewModel o en una prueba.
 *
 * Se agrupan en una clase para que el contenido sin estado no reciba una lista
 * larga de lambdas y para poder sustituirlas fácilmente en las pruebas.
 */
class AccionesPerfil(
    val editar: () -> Unit = {},
    val cancelar: () -> Unit = {},
    val guardar: () -> Unit = {},
    val cambiarCampo: (CampoDePerfil, String) -> Unit = { _, _ -> },
    val cambiarPreferencia: ((PreferenciasTarjeta) -> PreferenciasTarjeta) -> Unit = {},
)
