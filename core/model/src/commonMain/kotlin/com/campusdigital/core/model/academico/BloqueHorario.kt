package com.campusdigital.core.model.academico

enum class DiaDeHorario {
    LUNES,
    MARTES,
    MIERCOLES,
    JUEVES,
    VIERNES,
    SABADO,
}

enum class TipoDeBloqueHorario {
    AULA,
    PRACTICA,
    SIN_HORARIO,
}

/**
 * Una fila del horario del SIRA. [inicio] y [fin] son horas enteras en formato
 * de 24 horas. Ambos son nulos cuando el bloque no tiene horario fijo.
 */
data class BloqueHorario(
    val periodo: PeriodoAcademico,
    val codigo: String,
    val grupo: String,
    val asignatura: String,
    val dia: DiaDeHorario?,
    val inicio: Int?,
    val fin: Int?,
    val edificio: String?,
    val aula: String?,
    val tipo: TipoDeBloqueHorario,
)
