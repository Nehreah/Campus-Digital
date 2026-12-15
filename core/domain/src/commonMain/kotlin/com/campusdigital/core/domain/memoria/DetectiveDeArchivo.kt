package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

/** La revisión humana verifica que las pistas identifican inequívocamente el evento. */
data class ExpedienteDetective(
    val pregunta: PreguntaEducativa,
    val revisionesEventos: Map<IdMemoria, Int>,
    val medioId: IdMemoria? = null,
    val revisionMedio: Int? = null,
)

object MotorDetectiveDeArchivo {
    fun iniciar(catalogo: CatalogoMemoria, revisionBanco: Int, expedientes: List<ExpedienteDetective>, semilla: Long, cantidad: Int = 5): SesionEducativa {
        val eventos = catalogo.acontecimientos.groupBy { it.id }
        val hechos = catalogo.afirmaciones.groupBy { it.id }
        val medios = catalogo.medios.groupBy { it.id }
        val preguntas = expedientes.groupBy { it.pregunta.id }.values.mapNotNull { grupo ->
            val r = grupo.singleOrNull() ?: return@mapNotNull null
            val p = r.pregunta
            val a = hechos[p.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
            if (a.tipo != TipoAfirmacion.HECHO || p.correctas != setOf(a.acontecimientoId) ||
                r.revisionesEventos.keys != p.opciones.map { it.id }.toSet()) return@mapNotNull null
            // Los distractores también deben ser eventos publicados y de revisión coincidente.
            val opciones = p.opciones.map { o ->
                val e = eventos[o.id]?.singleOrNull() ?: return@mapNotNull null
                if (e.revision.estado != EstadoEditorial.APROBADO || e.revision.numero != r.revisionesEventos[o.id] ||
                    e.titulo.isBlank() || o.texto != e.titulo) return@mapNotNull null
                o
            }
            val idMedio = r.medioId
            val pistaVisual = if (idMedio == null) {
                if (r.revisionMedio != null) return@mapNotNull null
                emptyList()
            } else {
                val m = medios[idMedio]?.singleOrNull() ?: return@mapNotNull null
                if (m.revision.estado != EstadoEditorial.APROBADO || m.revision.numero != r.revisionMedio ||
                    m.acontecimientoId != a.acontecimientoId || m.fuenteId != p.fuenteId ||
                    m.derechos !in setOf(DerechosMedio.AUTORIZADO, DerechosMedio.DOMINIO_PUBLICO) ||
                    listOf(m.alt, m.pie, m.autor, m.licencia).any { it.isBlank() }) return@mapNotNull null
                // La descripción accesible debe ser revisada como pista, no revelar el nombre de la respuesta.
                listOf("Descripción del archivo visual: ${m.alt}")
            }
            if (p.pistas.isEmpty()) return@mapNotNull null
            p.copy(opciones = opciones, pistas = p.pistas + pistaVisual)
        }
        return MotorEducativoMemoria.iniciar(catalogo, BancoEducativo(revisionBanco, preguntas), semilla, cantidad)
    }
}
