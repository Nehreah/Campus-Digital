package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea

/**
 * Reglas de las tareas dentro de un semestre (plan 8.5.1 y 8.5.4).
 *
 * La unión con la matrícula es periodo + código + grupo. Una tarea de una
 * asignatura cancelada o ausente nunca cuenta como activa; las archivadas
 * tampoco. Las entregadas salen del conteo, pero se conservan en [resumen].
 *
 * [ahora] debe venir en el mismo formato ISO local que [Tarea.fechaEntrega].
 */
object TareasDelSemestre {
    fun resumen(
        tareas: List<Tarea>,
        matricula: MatriculaSemestre,
        ahora: String,
    ): ResumenDeTareas {
        val asignaturas = matricula.asignaturas.associateBy { it.codigo to it.grupo }
        val delPeriodo = tareas.filter { !it.archivada && it.periodo == matricula.periodo }
        val activas = mutableListOf<Tarea>()
        val entregadas = mutableListOf<Tarea>()
        val canceladas = mutableListOf<Tarea>()
        val sinAsignatura = mutableListOf<Tarea>()

        for (tarea in delPeriodo) {
            val asignatura = asignaturas[tarea.codigo to tarea.grupo]
            when {
                asignatura == null || !asignatura.presenteParaTareas -> sinAsignatura += tarea
                asignatura.estado == EstadoAsignatura.CANCELADA -> canceladas += tarea
                tarea.estado == EstadoDeTarea.ENTREGADA -> entregadas += tarea
                else -> activas += tarea
            }
        }

        val activasOrdenadas =
            activas.sortedWith(compareBy({ it.fechaEntrega }, { it.titulo }, { it.id }))
        return ResumenDeTareas(
            activas = activasOrdenadas,
            vencidas = activasOrdenadas.filter { estaVencida(it, ahora) },
            entregadas =
                entregadas.sortedWith(
                    compareByDescending<Tarea> { it.fechaEntregaReal ?: it.fechaEntrega }.thenBy { it.id },
                ),
            archivadas = tareas.filter(Tarea::archivada),
            deAsignaturaCancelada = canceladas.sortedBy { it.id },
            sinAsignatura = sinAsignatura.sortedBy { it.id },
        )
    }

    /** Atajo para el indicador «tareas activas» de la pantalla del semestre. */
    fun activas(
        tareas: List<Tarea>,
        matricula: MatriculaSemestre,
        ahora: String,
    ): List<Tarea> = resumen(tareas, matricula, ahora).activas

    /** Atajo para el «próximo vencimiento» de una tarjeta de asignatura. */
    fun proximoVencimiento(
        tareas: List<Tarea>,
        matricula: MatriculaSemestre,
        ahora: String,
    ): Tarea? = resumen(tareas, matricula, ahora).proximoVencimiento

    /** Una tarea activa cuya fecha de entrega ya pasó. */
    fun estaVencida(
        tarea: Tarea,
        ahora: String,
    ): Boolean = tarea.fechaEntrega < ahora
}
