package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea

/**
 * Cambios de estado permitidos para una tarea (plan 8.5.3).
 *
 * Se puede empezar, marcar como entregada y revertir la entrega. Una tarea
 * archivada es de solo lectura (fase 6.14). [marcarEntregada] guarda la fecha
 * real de entrega; [reabrir] la borra para que no quede una entrega falsa.
 */
object TransicionesDeTarea {
    fun iniciar(tarea: Tarea): Resultado<Tarea> {
        if (tarea.archivada) return fallo("tarea_archivada", "La tarea está archivada y no se puede editar.")
        if (tarea.estado == EstadoDeTarea.ENTREGADA) {
            return fallo("tarea_entregada", "Primero revierte la entrega para volver a la tarea.")
        }
        return Resultado.Exito(tarea.copy(estado = EstadoDeTarea.EN_CURSO))
    }

    fun marcarEntregada(
        tarea: Tarea,
        fechaReal: String,
    ): Resultado<Tarea> {
        if (tarea.archivada) return fallo("tarea_archivada", "La tarea está archivada y no se puede editar.")
        if (tarea.estado == EstadoDeTarea.ENTREGADA) {
            return fallo("tarea_entregada", "La tarea ya está entregada.")
        }
        if (!FechaHoraIso.esValida(fechaReal)) {
            return fallo("fecha_real_invalida", "La fecha de entrega real no es válida.")
        }
        return Resultado.Exito(
            tarea.copy(
                estado = EstadoDeTarea.ENTREGADA,
                fechaEntregaReal = fechaReal,
            ),
        )
    }

    fun reabrir(tarea: Tarea): Resultado<Tarea> {
        if (tarea.archivada) return fallo("tarea_archivada", "La tarea está archivada y no se puede editar.")
        return Resultado.Exito(
            tarea.copy(
                estado = EstadoDeTarea.PENDIENTE,
                fechaEntregaReal = null,
            ),
        )
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
}
