package com.campusdigital.core.domain.academico

import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlinx.serialization.Serializable

/**
 * Identificación mínima del estudiante que trae el tabulado (plan 4.4).
 *
 * Solo se guardan el código y el nombre. El documento de identidad aparece en
 * el PDF junto al nombre, pero se descarta a propósito por minimización de
 * datos (anexo 15.2).
 */
@Serializable
data class EstudianteSira(
    val codigo: String,
    val nombre: String,
)

/**
 * Encabezado del tabulado del SIRA (plan 4.4).
 *
 * [estudiante] es el único dato obligatorio. El programa y el correo pueden
 * faltar o venir ilegibles: en ese caso se devuelven como `null` y se añade
 * una [advertencia][advertencias] para la vista previa, en vez de abortar la
 * importación completa.
 */
@Serializable
data class EncabezadoSira(
    val estudiante: EstudianteSira,
    val programa: ProgramaAcademico? = null,
    val correoInstitucional: String? = null,
    val advertencias: List<AdvertenciaDeImportacion> = emptyList(),
)
