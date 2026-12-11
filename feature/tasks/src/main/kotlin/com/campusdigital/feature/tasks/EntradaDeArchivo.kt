package com.campusdigital.feature.tasks

import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo

/** La causa indica por qué la tarea quedó fuera de la lista activa. */
data class EntradaDeArchivo(
    val tarea: Tarea,
    val asignatura: String,
    val motivo: String,
    val deSemestreAnterior: Boolean,
) {
    val puedeRetirarPdf: Boolean
        get() = deSemestreAnterior && pdf.isNotEmpty()

    val pdf: List<Anexo>
        get() = tarea.anexos.filter { it.tipo == TipoDeAnexo.PDF }
}
