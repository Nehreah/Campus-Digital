package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion

/** Campos del perfil que pueden fallar al validarse (plan 3.1). */
enum class CampoDePerfil {
    NOMBRE,
    APELLIDO,
    CARRERA,
    CODIGO,
    CORREO,
    TELEFONO,
    YOUTUBE,
    GITHUB,
    PAGINA_WEB,
    SEMESTRE,
}

/** Error de un campo concreto, listo para que la interfaz lo muestre. */
data class ErrorDeValidacion(
    val campo: CampoDePerfil,
    val error: ErrorDeOperacion,
)

/**
 * Resultado de validar un perfil completo.
 *
 * Se acumulan todos los errores en vez de detenerse en el primero: así el
 * formulario puede señalar de una vez todo lo que falta por corregir.
 */
data class ResultadoDeValidacion(
    val errores: List<ErrorDeValidacion> = emptyList(),
) {
    val esValido: Boolean
        get() = errores.isEmpty()

    fun errorDe(campo: CampoDePerfil): ErrorDeOperacion? = errores.firstOrNull { it.campo == campo }?.error
}
