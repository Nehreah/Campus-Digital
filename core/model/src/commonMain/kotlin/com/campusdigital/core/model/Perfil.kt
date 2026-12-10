package com.campusdigital.core.model

import com.campusdigital.core.model.academico.ProgramaAcademico

/**
 * Perfil estudiantil (plan 6.4 y 8.2).
 *
 * Solo [nombre] es obligatorio; el resto se puede dejar vacío. El semestre no
 * se edita a mano: lo calcula el calendario académico (fase 8.4) y aquí solo
 * se guarda el último valor conocido.
 */
data class Perfil(
    val nombre: String,
    val apellido: String = "",
    val carrera: String = "",
    val codigo: String = "",
    val correo: String = "",
    val telefono: String = "",
    val youtube: String = "",
    val github: String = "",
    val paginaWeb: String = "",
    val semestre: Int = 1,
    val tarjeta: PreferenciasTarjeta = PreferenciasTarjeta(),
    val programa: ProgramaAcademico? = null,
) {
    fun programaAcademico(): ProgramaAcademico = programa ?: ProgramaAcademico("", "", "")
}

/**
 * Qué datos se muestran en la tarjeta estudiantil (plan 8.2).
 *
 * Teléfono y correo parten apagados: la privacidad es el valor por defecto y
 * el usuario decide qué comparte.
 */
data class PreferenciasTarjeta(
    val mostrarApellido: Boolean = true,
    val mostrarCarrera: Boolean = true,
    val mostrarCodigo: Boolean = true,
    val mostrarCorreo: Boolean = false,
    val mostrarTelefono: Boolean = false,
    val mostrarYoutube: Boolean = true,
    val mostrarGithub: Boolean = true,
    val mostrarPaginaWeb: Boolean = true,
)
