package com.campusdigital.core.model.academico.tareas

/**
 * Estado de una tarea (plan 8.5.3).
 *
 * El paso normal es pendiente → en curso → entregada, pero el estudiante puede
 * revertir una entrega: el estado es una marca de trabajo, no una nota.
 */
enum class EstadoDeTarea {
    PENDIENTE,
    EN_CURSO,
    ENTREGADA,
}

/** Prioridad con la que el estudiante ordena su trabajo. */
enum class PrioridadDeTarea {
    BAJA,
    MEDIA,
    ALTA,
}

/** Tipo de trabajo pedido; «otro» cubre lo que no encaja en la lista. */
enum class TipoDeTarea {
    TALLER,
    QUIZ,
    PARCIAL,
    PROYECTO,
    LECTURA,
    LABORATORIO,
    OTRO,
}

/** Una tarea se hace solo o con compañeros. */
enum class ModalidadDeTarea {
    INDIVIDUAL,
    GRUPO,
}

/** Antelación del recordatorio local (fase 6.13). */
enum class RecordatorioDeTarea {
    NINGUNO,
    TRES_HORAS_ANTES,
    UN_DIA_ANTES,
    PERSONALIZADO,
}

/** Clase de anexo que se puede colgar de una tarea (fase 6.8). */
enum class TipoDeAnexo {
    PDF,
    IMAGEN,
    ENLACE,
}
