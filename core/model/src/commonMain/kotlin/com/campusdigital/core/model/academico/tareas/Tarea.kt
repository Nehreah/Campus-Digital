package com.campusdigital.core.model.academico.tareas

import com.campusdigital.core.model.academico.PeriodoAcademico

/**
 * Tarea de una asignatura matriculada (plan 8.5.3 y 8.5.4).
 *
 * Cuelga de la matrícula por periodo + código + grupo, no de un nombre: así
 * sigue siendo válida aunque el JSON de horarios cambie o no traiga la
 * asignatura. [fechaEntrega] y [fechaEntregaReal] son instantes locales en
 * ISO-8601 sin zona (`AAAA-MM-DDTHH:MM`), en America/Bogota; al comparar
 * cadenas con ese formato el orden cronológico coincide con el alfabético.
 * [fechaRecordatorio] usa el mismo formato cuando el aviso es personalizado.
 *
 * [archivada] marca las tareas de semestres anteriores (fase 6.14): se
 * conservan en solo lectura y no cuentan como activas.
 */
data class Tarea(
    val id: String,
    val periodo: PeriodoAcademico,
    val codigo: String,
    val grupo: String,
    val titulo: String,
    val fechaEntrega: String,
    val descripcion: String = "",
    val tipo: TipoDeTarea = TipoDeTarea.OTRO,
    val prioridad: PrioridadDeTarea = PrioridadDeTarea.MEDIA,
    val estado: EstadoDeTarea = EstadoDeTarea.PENDIENTE,
    val modalidad: ModalidadDeTarea = ModalidadDeTarea.INDIVIDUAL,
    val companeros: List<Companero> = emptyList(),
    val anexos: List<Anexo> = emptyList(),
    val pesoPorcentaje: Int? = null,
    val nota: Double? = null,
    val fechaEntregaReal: String? = null,
    val recordatorio: RecordatorioDeTarea = RecordatorioDeTarea.UN_DIA_ANTES,
    val archivada: Boolean = false,
    val fechaRecordatorio: String? = null,
) {
    /** La tarea pertenece a la asignatura indicada de la matrícula. */
    fun perteneceA(
        periodo: PeriodoAcademico,
        codigo: String,
        grupo: String,
    ): Boolean = this.periodo == periodo && this.codigo == codigo && this.grupo == grupo

    /** Ya no cuenta como activa, aunque no esté archivada. */
    val estaEntregada: Boolean
        get() = estado == EstadoDeTarea.ENTREGADA
}
