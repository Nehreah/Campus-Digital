package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

data class EvidenciaConexion(val afirmacion: String, val tipo: TipoAfirmacion, val explicacion: String,
    val referenciaApa: String, val localizador: String)
data class ConexionDocumentada(val evento: AcontecimientoMemoria, val evidencias: List<EvidenciaConexion>)
data class TarjetaConexion(val concepto: ConceptoMemoria, val referenciaConcepto: String, val opciones: List<AcontecimientoMemoria>)
data class ResultadoConexion(val documentada: Boolean, val conexiones: List<ConexionDocumentada>)
internal data class RondaConexion(val tarjeta: TarjetaConexion, val conexiones: List<ConexionDocumentada>)

/** Sesión local sin puntuación. Ausencia de arista no equivale a ausencia de relación histórica. */
class SesionConexiones internal constructor(private val rondas: List<RondaConexion>) {
    val tarjetas: List<TarjetaConexion> get() = rondas.map { it.tarjeta.copy(opciones = it.tarjeta.opciones.toList()) }
    fun responder(concepto: IdMemoria, evento: IdMemoria): ResultadoConexion? {
        val ronda = rondas.firstOrNull { it.tarjeta.concepto.id == concepto } ?: return null
        if (ronda.tarjeta.opciones.none { it.id == evento }) return null
        return ResultadoConexion(ronda.conexiones.any { it.evento.id == evento }, ronda.conexiones.map { it.copy(evidencias = it.evidencias.toList()) })
    }
}

object MotorConexionesVivas {
    private fun <T> unicos(items: List<T>, id: (T) -> IdMemoria): Map<IdMemoria, T> =
        items.groupBy(id).mapNotNull { (k, v) -> v.singleOrNull()?.let { k to it } }.toMap()
    private fun clave(semilla: Long, espacio: String, id: IdMemoria): UInt {
        var h = 2166136261u
        for (c in "1|$semilla|$espacio|${id.valor}") h = (h xor c.code.toUInt()) * 16777619u
        return h
    }
    private fun aprobado(r: RevisionMemoria) = r.estado == EstadoEditorial.APROBADO
    fun iniciar(catalogo: CatalogoMemoria, semilla: Long, cantidad: Int = 5): SesionConexiones {
        require(cantidad in 1..30)
        if (catalogo.versionEsquema != 1 || catalogo.revisionContenido < 1) return SesionConexiones(emptyList())
        val eventos = unicos(catalogo.acontecimientos) { it.id }.filterValues { aprobado(it.revision) && it.titulo.isNotBlank() }
        val conceptos = unicos(catalogo.conceptos) { it.id }.filterValues { aprobado(it.revision) && it.titulo.isNotBlank() && it.definicion.isNotBlank() }
        val fuentes = unicos(catalogo.fuentes) { it.id }.filterValues { aprobado(it.revision) && it.referenciaApa.isNotBlank() }
        val afirmaciones = unicos(catalogo.afirmaciones) { it.id }.filterValues { aprobado(it.revision) && it.texto.isNotBlank() }
        val evidenciaPorAfirmacion = catalogo.evidencias.groupBy { it.afirmacionId to it.fuenteId }.values.mapNotNull { it.singleOrNull() }
            .filter { aprobado(it.revision) && it.papel == PapelEvidencia.RESPALDA && it.localizador.isNotBlank() && it.fuenteId in fuentes }
            .groupBy { it.afirmacionId }
        val vinculos = catalogo.vinculosConceptos.groupBy { Triple(it.conceptoId, it.acontecimientoId, it.afirmacionId) }.values.mapNotNull { it.singleOrNull() }
        val rondas = conceptos.values.mapNotNull { concepto ->
            val fuente = fuentes[concepto.fuenteId] ?: return@mapNotNull null
            val conexiones = vinculos.filter { it.conceptoId == concepto.id && aprobado(it.revision) && it.explicacion.isNotBlank() }
                .mapNotNull vinculo@{ v ->
                    val evento = eventos[v.acontecimientoId] ?: return@vinculo null
                    val a = afirmaciones[v.afirmacionId] ?: return@vinculo null
                    if (a.acontecimientoId != evento.id) return@vinculo null
                    val ev = evidenciaPorAfirmacion[a.id].orEmpty().sortedBy { it.fuenteId.valor }.map {
                        EvidenciaConexion(a.texto, a.tipo, v.explicacion, fuentes.getValue(it.fuenteId).referenciaApa, it.localizador)
                    }
                    if (ev.isEmpty()) null else ConexionDocumentada(evento, ev)
                }.groupBy { it.evento.id }.values.map { grupo ->
                    ConexionDocumentada(grupo.first().evento, grupo.flatMap { it.evidencias }.distinct().sortedWith(compareBy<EvidenciaConexion> { it.referenciaApa }.thenBy { it.localizador }.thenBy { it.afirmacion }.thenBy { it.tipo.name }.thenBy { it.explicacion }))
                }.sortedWith(compareBy<ConexionDocumentada> { clave(semilla, concepto.id.valor, it.evento.id) }.thenBy { it.evento.id.valor })
            if (conexiones.isEmpty()) return@mapNotNull null
            // Se aceptan todas las conexiones válidas incluidas en la ronda. Las demás opciones
            // solo representan ausencia de evidencia aprobada en este catálogo, no falsedad.
            val idsDocumentados = conexiones.map { it.evento.id }.toSet()
            val otras = eventos.values.filter { it.id !in idsDocumentados }.sortedWith(compareBy<AcontecimientoMemoria> { clave(semilla, concepto.id.valor, it.id) }.thenBy { it.id.valor }).take(3)
            val seleccion = conexiones.take(5)
            val opciones = (seleccion.map { it.evento } + otras).sortedWith(compareBy<AcontecimientoMemoria> { clave(semilla, "opciones_${concepto.id.valor}", it.id) }.thenBy { it.id.valor })
            if (opciones.size < 2) return@mapNotNull null
            RondaConexion(TarjetaConexion(concepto, fuente.referenciaApa, opciones), seleccion)
        }.sortedWith(compareBy<RondaConexion> { clave(semilla, "rondas", it.tarjeta.concepto.id) }.thenBy { it.tarjeta.concepto.id.valor }).take(cantidad)
        return SesionConexiones(rondas)
    }
}
