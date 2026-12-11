package com.campusdigital.core.domain.academico

import com.campusdigital.core.model.academico.AsignaturaCursada

/**
 * Resultado de fusionar lo que ya había con lo que acaba de traer el PDF
 * (plan 4.7).
 *
 * [asignaturas] conserva el orden de las filas existentes y añade las nuevas al
 * final, de modo que dos importaciones del mismo tabulado producen exactamente
 * la misma lista. Las filas con [AsignaturaCursada.editadoManual] activo y las
 * que ya no aparecen en el PDF se mantienen: nunca se pierde una corrección del
 * estudiante.
 */
data class ResultadoDeFusion(
    val asignaturas: List<AsignaturaCursada>,
    val nuevas: Int = 0,
    val actualizadas: Int = 0,
    val editadasConservadas: Int = 0,
    val sinCambios: Int = 0,
    val tareasArchivadas: Int = 0,
) {
    val total: Int
        get() = asignaturas.size

    operator fun plus(otro: ResultadoDeFusion): ResultadoDeFusion =
        ResultadoDeFusion(
            asignaturas = asignaturas + otro.asignaturas,
            nuevas = nuevas + otro.nuevas,
            actualizadas = actualizadas + otro.actualizadas,
            editadasConservadas = editadasConservadas + otro.editadasConservadas,
            sinCambios = sinCambios + otro.sinCambios,
            tareasArchivadas = tareasArchivadas + otro.tareasArchivadas,
        )
}

/**
 * Fusión idempotente por [ClaveDeAsignatura] (plan 4.7).
 *
 * Reglas:
 *
 * - Una clave que no existía se inserta tal cual (sin duplicar).
 * - Una fila editada a mano se conserva frente al PDF; una nueva corrección
 *   confirmada en la vista previa sí puede reemplazarla.
 * - Una fila sin editar se reemplaza por la del PDF; si el contenido es igual
 *   se cuenta como «sin cambios» y no se reescribe.
 * - Las filas existentes que no aparecen en la nueva importación se mantienen.
 */
object FusionDeTabulado {
    fun fusionar(
        existentes: List<AsignaturaCursada>,
        importadas: List<AsignaturaCursada>,
    ): ResultadoDeFusion {
        val porClave = LinkedHashMap<ClaveDeAsignatura, AsignaturaCursada>()
        existentes.forEach { asignatura ->
            porClave.putIfAbsent(ClaveDeAsignatura.de(asignatura), asignatura)
        }

        var nuevas = 0
        var actualizadas = 0
        var editadasConservadas = 0
        var sinCambios = 0

        importadas.forEach { importada ->
            val clave = ClaveDeAsignatura.de(importada)
            val existente = porClave[clave]
            when {
                existente == null -> {
                    porClave[clave] = importada
                    nuevas++
                }
                existente.editadoManual && !importada.editadoManual -> editadasConservadas++
                existente == importada -> sinCambios++
                else -> {
                    porClave[clave] = importada
                    actualizadas++
                }
            }
        }

        return ResultadoDeFusion(
            asignaturas = porClave.values.toList(),
            nuevas = nuevas,
            actualizadas = actualizadas,
            editadasConservadas = editadasConservadas,
            sinCambios = sinCambios,
        )
    }
}
