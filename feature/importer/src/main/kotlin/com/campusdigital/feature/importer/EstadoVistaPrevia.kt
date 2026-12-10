package com.campusdigital.feature.importer

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.ClaveDeAsignatura
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.PeriodoAcademico

/**
 * Fila editable de la vista previa (plan 4.8).
 *
 * Se conserva la [asignatura] original y se guardan los textos tal como los
 * escribe el estudiante; al confirmar se convierten otra vez a números. Cualquier
 * cambio marca la fila como [AsignaturaCursada.editadoManual] para que una
 * reimportación no la pise (fase 4.7).
 */
data class FilaEditable(
    val asignatura: AsignaturaCursada,
    val creditosTexto: String = asignatura.creditos.toString(),
    val notaTexto: String = asignatura.nota?.let { nota -> nota.toString().replace('.', ',') }.orEmpty(),
) {
    val clave: ClaveDeAsignatura
        get() = ClaveDeAsignatura.de(asignatura)

    val cancelada: Boolean
        get() = asignatura.fechaCancelacion != null

    /** Convierte la fila editada de vuelta al modelo de dominio. */
    fun aDominio(): AsignaturaCursada =
        asignatura.copy(
            creditos = creditosTexto.trim().toIntOrNull() ?: asignatura.creditos,
            nota =
                if (notaTexto.isBlank()) {
                    null
                } else {
                    notaTexto.trim().replace(',', '.').toDoubleOrNull() ?: asignatura.nota
                },
        )

    /** Devuelve otra fila con la asignatura tocada y la bandera de edición. */
    fun editar(transformar: (AsignaturaCursada) -> AsignaturaCursada): FilaEditable =
        copy(asignatura = transformar(asignatura).copy(editadoManual = true))
}

/** Asignaturas editables de un periodo. */
data class PeriodoEditable(
    val periodo: PeriodoAcademico,
    val filas: List<FilaEditable>,
    val resumen: ResumenDePeriodo = ResumenDePeriodo(),
)

/**
 * Estado completo de la vista previa (plan 4.8).
 *
 * Las advertencias se muestran pero no bloquean: [puedeGuardar] solo exige que
 * haya filas y que no se esté guardando.
 */
data class EstadoVistaPrevia(
    val periodos: List<PeriodoEditable> = emptyList(),
    val advertencias: List<AdvertenciaDeImportacion> = emptyList(),
    val promedioAcumulado: Double? = null,
    val guardando: Boolean = false,
    val guardado: Boolean = false,
    val errorGeneral: ErrorDeOperacion? = null,
) {
    val totalAsignaturas: Int
        get() = periodos.sumOf { periodo -> periodo.filas.size }

    val puedeGuardar: Boolean
        get() = periodos.any { periodo -> periodo.filas.isNotEmpty() } && !guardando && !guardado
}

/** Eventos de un solo disparo que la pantalla traduce en navegación. */
sealed interface EventoVistaPrevia {
    /** El tabulado quedó guardado; la app puede volver a la pantalla anterior. */
    data class Guardado(
        val fusion: ResultadoDeFusion,
    ) : EventoVistaPrevia
}
