package com.campusdigital.feature.perfil

/**
 * Acciones y estado de la sección «Compartir» de la tarjeta (plan 8.1).
 *
 * Se agrupan para no llenar la firma de [ContenidoPerfil] y para que la vista
 * previa y las pruebas puedan omitir la sección con el valor por defecto.
 */
data class EstadoDeCompartir(
    val alCompartirImagen: (() -> Unit)? = null,
    val alCompartirTexto: (() -> Unit)? = null,
    val alCompartirContacto: (() -> Unit)? = null,
    val alMostrarQr: (() -> Unit)? = null,
    val alCompartirBluetooth: (() -> Unit)? = null,
    val compartiendo: Boolean = false,
    val mensaje: String? = null,
) {
    /** Hay al menos una forma de compartir disponible. */
    val hayAcciones: Boolean
        get() =
            alCompartirImagen != null ||
                alCompartirTexto != null ||
                alCompartirContacto != null ||
                alMostrarQr != null ||
                alCompartirBluetooth != null
}
