package com.campusdigital.core.model.academico

import kotlinx.serialization.Serializable

/** Meses del calendario académico, con el nombre que usa el SIRA. */
@Serializable
enum class MesAcademico(
    val numero: Int,
    val nombre: String,
) {
    ENERO(1, "ENERO"),
    FEBRERO(2, "FEBRERO"),
    MARZO(3, "MARZO"),
    ABRIL(4, "ABRIL"),
    MAYO(5, "MAYO"),
    JUNIO(6, "JUNIO"),
    JULIO(7, "JULIO"),
    AGOSTO(8, "AGOSTO"),
    SEPTIEMBRE(9, "SEPTIEMBRE"),
    OCTUBRE(10, "OCTUBRE"),
    NOVIEMBRE(11, "NOVIEMBRE"),
    DICIEMBRE(12, "DICIEMBRE"),
    ;

    /** El plan divide el año en dos mitades: febrero–junio y agosto–diciembre. */
    val esPrimeraMitad: Boolean
        get() = numero <= 6

    companion object {
        fun desdeNumero(numero: Int): MesAcademico? = entries.firstOrNull { it.numero == numero }

        fun desdeNombre(nombre: String): MesAcademico? {
            val buscado = nombre.trim().uppercase()
            return entries.firstOrNull { it.nombre == buscado }
        }
    }
}

/** Mitad del año académico, tal como la escribe el SIRA (`I-2025`, `II-2025`). */
@Serializable
enum class MitadDeAnio(
    val numero: Int,
    val romano: String,
) {
    PRIMERA(1, "I"),
    SEGUNDA(2, "II"),
}

/**
 * Periodo académico de un tabulado o de un horario (plan 4.1 y 4.3).
 *
 * Se guardan los años y meses de inicio y fin, no una cadena: así se puede
 * ordenar y comparar sin depender del texto. [clave] es la etiqueta corta que
 * usa la interfaz (`II-2025`) y la que se guarda en la base.
 */
@Serializable
data class PeriodoAcademico(
    val anioInicio: Int,
    val mesInicio: MesAcademico,
    val anioFin: Int,
    val mesFin: MesAcademico,
) {
    /** La mitad se decide por el mes de inicio, como fija la sección 8.4. */
    val mitad: MitadDeAnio
        get() = if (mesInicio.esPrimeraMitad) MitadDeAnio.PRIMERA else MitadDeAnio.SEGUNDA

    /** Etiqueta corta y estable para la base y las pantallas (`II-2025`). */
    val clave: String
        get() = "${mitad.romano}-$anioInicio"

    /** Texto completo del rango, útil en la vista previa del importador. */
    val descripcion: String
        get() = "${mesInicio.nombre}/$anioInicio - ${mesFin.nombre}/$anioFin"
}
