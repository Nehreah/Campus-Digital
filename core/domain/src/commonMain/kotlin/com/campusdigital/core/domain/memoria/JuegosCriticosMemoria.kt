package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

enum class JuegoMemoriaII(val titulo: String, val descripcion: String) {
    CLASIFICAR("Hecho o interpretación", "Distingue hechos, testimonios, interpretaciones e hipótesis."),
    FUENTES("Rastreador de fuentes", "Identifica referencias que respaldan una afirmación."),
    ANATOMIA("Anatomía del movimiento y del campus", "Explora lecturas conceptuales de escenas documentadas, sin calificar opiniones.")
}
sealed interface FichaJuegoII {
    val pregunta: PreguntaEducativa
    val revisionEvento: Int
    data class Clasificar(override val pregunta: PreguntaEducativa, override val revisionEvento: Int): FichaJuegoII
    data class Fuentes(override val pregunta: PreguntaEducativa, override val revisionEvento: Int,
        val revisionesFuentes: Map<IdMemoria, Int>, val revisionesEvidencias: Map<IdMemoria, Int>,
        val sintesisRevisadas: Map<IdMemoria, String>): FichaJuegoII
    data class Anatomia(override val pregunta: PreguntaEducativa, override val revisionEvento: Int,
        val revisionesConceptos: Map<IdMemoria, Int>, val revisionesFuentesConceptos: Map<IdMemoria, Int>,
        val revisionesVinculos: Map<IdMemoria, Int>): FichaJuegoII
}
data class ReferenciaRetoII(val fuente: FuenteMemoria, val papel: PapelEvidencia, val localizador: String, val sintesis: String)
data class LecturaConceptualII(val concepto: ConceptoMemoria, val fundamento: String?, val fuente: FuenteMemoria)
data class ContextoRetoII(val afirmacion: String, val referencias: List<ReferenciaRetoII> = emptyList(),
    val lecturas: List<LecturaConceptualII> = emptyList())
class SesionJuegoII internal constructor(val modo: JuegoMemoriaII, val sesion: SesionEducativa,
    private val contextos: Map<IdMemoria, ContextoRetoII>) {
    fun contextoTrasRespuesta(id: IdMemoria, opcion: IdMemoria): ContextoRetoII? =
        if (sesion.responder(id, opcion) != null) contextos[id] else null
}
object MotorJuegosCriticosMemoria {
    fun idTipo(tipo: TipoAfirmacion) = IdMemoria("tipo_${tipo.name.lowercase()}")
    fun etiquetaTipo(tipo: TipoAfirmacion) = when(tipo) {
        TipoAfirmacion.HECHO -> "Hecho"; TipoAfirmacion.TESTIMONIO -> "Testimonio"
        TipoAfirmacion.INTERPRETACION -> "Interpretación"; TipoAfirmacion.HIPOTESIS -> "Hipótesis"
    }
    fun definicionTipo(tipo: TipoAfirmacion) = when(tipo) {
        TipoAfirmacion.HECHO -> "Enunciado factual contrastable mediante evidencia."
        TipoAfirmacion.TESTIMONIO -> "Relato atribuido a una persona o colectivo; no equivale por sí solo a una constatación independiente."
        TipoAfirmacion.INTERPRETACION -> "Lectura argumentada que atribuye sentido a los hechos."
        TipoAfirmacion.HIPOTESIS -> "Proposición que requiere contrastación adicional."
    }
    fun iniciar(c: CatalogoMemoria, modo: JuegoMemoriaII, revision: Int, banco: List<FichaJuegoII>, semilla: Long, cantidad: Int = 5): SesionJuegoII {
        val eventos = c.acontecimientos.groupBy { it.id }; val afirmaciones = c.afirmaciones.groupBy { it.id }
        val fuentes = c.fuentes.groupBy { it.id }; val conceptos = c.conceptos.groupBy { it.id }
        val contextos = mutableMapOf<IdMemoria, ContextoRetoII>()
        fun fuente(id: IdMemoria, revision: Int?): FuenteMemoria? = fuentes[id]?.singleOrNull()?.takeIf {
            it.revision.estado == EstadoEditorial.APROBADO && it.revision.numero == revision && it.referenciaApa.isNotBlank() && it.titulo.isNotBlank()
        }?.let { it.copy(autores = it.autores.toList()) }
        val preguntas = banco.groupBy { it.pregunta.id }.values.mapNotNull { grupo ->
            val ficha = grupo.singleOrNull() ?: return@mapNotNull null
            val p = ficha.pregunta
            val a = afirmaciones[p.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
            val evento = eventos[a.acontecimientoId]?.singleOrNull() ?: return@mapNotNull null
            if (evento.revision.estado != EstadoEditorial.APROBADO || evento.revision.numero != ficha.revisionEvento) return@mapNotNull null
            val ids = p.opciones.map { it.id }.toSet()
            when (ficha) {
                is FichaJuegoII.Clasificar -> {
                    if (modo != JuegoMemoriaII.CLASIFICAR || p.correctas != setOf(idTipo(a.tipo)) ||
                        p.opciones.toSet() != TipoAfirmacion.entries.map { OpcionEducativa(idTipo(it), etiquetaTipo(it)) }.toSet()) return@mapNotNull null
                    contextos[p.id] = ContextoRetoII(a.texto)
                    p.copy(enunciado = "¿Cómo clasifica el catálogo esta afirmación documentada?\n${a.texto}",
                        explicacion = "${etiquetaTipo(a.tipo)}: ${definicionTipo(a.tipo)} ${p.explicacion} La clasificación no depende de una postura política.")
                }
                is FichaJuegoII.Fuentes -> {
                    if (modo != JuegoMemoriaII.FUENTES || ficha.revisionesFuentes.keys != ids || ficha.revisionesEvidencias.keys != ids || ficha.sintesisRevisadas.keys != ids ||
                        ficha.sintesisRevisadas.values.any { it.isBlank() }) return@mapNotNull null
                    val evidencias = c.evidencias.filter { it.afirmacionId == a.id }.groupBy { it.fuenteId }
                    val refs = p.opciones.map { op ->
                        val f = fuente(op.id, ficha.revisionesFuentes[op.id]) ?: return@mapNotNull null
                        val e = evidencias[op.id]?.singleOrNull() ?: return@mapNotNull null
                        if (e.revision.estado != EstadoEditorial.APROBADO || e.revision.numero != ficha.revisionesEvidencias[op.id] ||
                            e.localizador.isBlank() || op.texto != f.referenciaApa) return@mapNotNull null
                        ReferenciaRetoII(f, e.papel, e.localizador, ficha.sintesisRevisadas.getValue(op.id))
                    }
                    val validas = refs.filter { it.papel == PapelEvidencia.RESPALDA }.map { it.fuente.id }.toSet()
                    if (p.correctas != validas || p.fuenteId !in validas) return@mapNotNull null
                    contextos[p.id] = ContextoRetoII(a.texto, referencias = refs)
                    p.copy(enunciado = "¿Cuál de estas referencias respalda esta afirmación según el catálogo? Puede haber más de una.\n${a.texto}",
                        explicacion = "Respaldar no equivale a demostrar de forma definitiva; contextualizar o contradecir no es respaldar. ${p.explicacion}")
                }
                is FichaJuegoII.Anatomia -> {
                    if (modo != JuegoMemoriaII.ANATOMIA || ficha.revisionesConceptos.keys != ids || ficha.revisionesFuentesConceptos.keys != ids ||
                        a.tipo == TipoAfirmacion.HIPOTESIS) return@mapNotNull null
                    val vinculos = c.vinculosConceptos.filter { it.acontecimientoId == evento.id && it.afirmacionId == a.id && it.conceptoId in ids }.groupBy { it.conceptoId }
                    if (vinculos.values.any { it.size != 1 }) return@mapNotNull null
                    val aprobados = vinculos.values.map { it.single() }.filter { it.revision.estado == EstadoEditorial.APROBADO }
                    if (aprobados.any { it.explicacion.isBlank() } || ficha.revisionesVinculos != aprobados.associate { it.conceptoId to it.revision.numero } ||
                        p.correctas != aprobados.map { it.conceptoId }.toSet()) return@mapNotNull null
                    val lecturas = p.opciones.map { op ->
                        val co = conceptos[op.id]?.singleOrNull() ?: return@mapNotNull null
                        if (co.revision.estado != EstadoEditorial.APROBADO || co.revision.numero != ficha.revisionesConceptos[op.id] || co.definicion.isBlank() || op.texto != co.titulo) return@mapNotNull null
                        val f = fuente(co.fuenteId, ficha.revisionesFuentesConceptos[op.id]) ?: return@mapNotNull null
                        LecturaConceptualII(co, aprobados.singleOrNull { it.conceptoId == op.id }?.explicacion, f)
                    }
                    contextos[p.id] = ContextoRetoII(a.texto, lecturas = lecturas)
                    p.copy(enunciado = "¿Qué concepto te ayuda a interpretar esta escena documentada? Elige una lectura para explorar; no es un examen de opiniones.\n${a.texto}",
                        explicacion = "Las asociaciones revisadas son ejemplos de lectura, no las únicas interpretaciones posibles. ${p.explicacion}")
                }
            }
        }
        val sesion = MotorEducativoMemoria.iniciar(c, BancoEducativo(revision, preguntas), semilla, cantidad)
        return SesionJuegoII(modo, sesion, contextos.filterKeys { id -> sesion.tarjetas.any { it.id == id } })
    }
}
