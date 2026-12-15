package com.campusdigital.feature.historia

import com.campusdigital.core.model.memoria.*

/** Orientaciones pedagógicas propias, no resultados de entrevistas ni afirmaciones históricas. */
data class CapituloLecturaMemoria(val id: IdMemoria, val titulo: String, val texto: String, val pregunta: String)
val capitulosLecturaMemoria = listOf(
    CapituloLecturaMemoria(IdMemoria("lectura_critica_fuentes"), "Leer las fuentes",
        "Identifica autoría, fecha, propósito y contexto. Una fuente puede ser útil sin responder todas las preguntas. Compara fuentes independientes y revisa sus límites.",
        "¿Qué información necesitarías para comprobar una afirmación?"),
    CapituloLecturaMemoria(IdMemoria("lectura_critica_evidencia"), "Distinguir hechos e interpretaciones",
        "Separa lo documentado de las explicaciones propuestas. Examina si una evidencia respalda, contradice o contextualiza la afirmación; evita confundir coincidencia temporal con causalidad.",
        "¿Qué otra explicación sería compatible con la evidencia?"),
    CapituloLecturaMemoria(IdMemoria("lectura_critica_memoria"), "Memoria y perspectivas",
        "Identifica qué perspectivas aparecen y cuáles no. Una experiencia individual no representa automáticamente a todo un grupo. Respeta la privacidad y el contexto de los testimonios.",
        "¿Qué perspectiva falta y cómo podrías estudiarla respetuosamente?"),
    CapituloLecturaMemoria(IdMemoria("lectura_critica_convivencia"), "Diálogo y convivencia",
        "Distingue desacuerdos sobre ideas de juicios sobre personas. Escucha, formula preguntas abiertas, revisa argumentos y reconoce las limitaciones de tus propias conclusiones.",
        "¿Cómo expresarías un desacuerdo sin descalificar a otra persona?"),
)

data class PasoRutaMemoria(val evento: AcontecimientoMemoria, val vinculo: VinculoConceptoMemoria, val afirmacion: AfirmacionDetalle)
data class RutaTematicaMemoria(val concepto: ConceptoMemoria, val fuente: FuenteMemoria, val pasos: List<PasoRutaMemoria>)

/** La ruta es una agrupación pedagógica, no una cadena causal ni la ruta editorial retenida. */
fun CatalogoMemoria.rutasTematicas(): List<RutaTematicaMemoria> {
    val aprobadas = fuentes.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    val detalles = acontecimientos.mapNotNull { detalle(it.id) }.associateBy { it.evento.id }
    return conceptos.filter { it.revision.estado == EstadoEditorial.APROBADO && it.definicion.isNotBlank() && it.titulo.isNotBlank() }
        .distinctBy { it.id }.mapNotNull { concepto ->
            val fuente = aprobadas[concepto.fuenteId] ?: return@mapNotNull null
            val pasos = vinculosConceptos.filter { it.conceptoId == concepto.id && it.revision.estado == EstadoEditorial.APROBADO && it.explicacion.isNotBlank() }
                .mapNotNull paso@{ vinculo ->
                    val detalle = detalles[vinculo.acontecimientoId] ?: return@paso null
                    val afirmacion = detalle.afirmaciones.firstOrNull { it.afirmacion.id == vinculo.afirmacionId } ?: return@paso null
                    PasoRutaMemoria(detalle.evento, vinculo, afirmacion)
                }.distinctBy { it.evento.id to it.afirmacion.afirmacion.id }
                .sortedWith(compareBy<PasoRutaMemoria> { it.evento.fecha.inicio?.anio ?: Int.MAX_VALUE }
                    .thenBy { it.evento.fecha.inicio?.mes ?: 0 }.thenBy { it.evento.fecha.inicio?.dia ?: 0 }
                    .thenBy { it.evento.id.valor }.thenBy { it.afirmacion.afirmacion.id.valor })
            if (pasos.isEmpty()) null else RutaTematicaMemoria(concepto, fuente, pasos)
        }.sortedWith(compareBy<RutaTematicaMemoria> { it.concepto.titulo.lowercase() }.thenBy { it.concepto.id.valor })
}
