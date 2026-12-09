package com.campusdigital.core.model.academico

/**
 * Programa académico del estudiante (plan 4.1).
 *
 * El SIRA lo imprime como `código-jornada-nombre`; se guardan las tres partes
 * por separado para no repetir el análisis en cada pantalla. [codigo] es la
 * clave estable.
 */
data class ProgramaAcademico(
    val codigo: String,
    val nombre: String,
    val jornada: String = "",
)
