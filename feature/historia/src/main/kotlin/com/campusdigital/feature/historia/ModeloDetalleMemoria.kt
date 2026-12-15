package com.campusdigital.feature.historia

import com.campusdigital.core.model.memoria.*

data class RespaldoDetalle(val evidencia: EvidenciaMemoria, val fuente: FuenteMemoria)
data class AfirmacionDetalle(val afirmacion: AfirmacionMemoria, val evidencias: List<RespaldoDetalle>)
data class MedioDetalle(val medio: MedioMemoria, val fuente: FuenteMemoria)
data class RelacionDetalle(val relacion: RelacionMemoria, val otro: AcontecimientoMemoria, val fuentes: List<FuenteMemoria>)
data class DetalleMemoria(val evento: AcontecimientoMemoria, val afirmaciones: List<AfirmacionDetalle>,
    val medios: List<MedioDetalle>, val relaciones: List<RelacionDetalle>, val fuentes: List<FuenteMemoria>)

/** Defensa adicional de presentación: no expone registros pendientes ni afirmaciones sin respaldo. */
fun CatalogoMemoria.detalle(id: IdMemoria): DetalleMemoria? {
    val eventos = acontecimientos.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    val evento = eventos[id] ?: return null
    val publicas = fuentes.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    val respaldos = evidencias.filter { it.revision.estado == EstadoEditorial.APROBADO && it.localizador.isNotBlank() }
        .mapNotNull { e -> publicas[e.fuenteId]?.let { RespaldoDetalle(e, it) } }.groupBy { it.evidencia.afirmacionId }
    val textos = afirmaciones.filter { it.acontecimientoId == id && it.revision.estado == EstadoEditorial.APROBADO }
        .mapNotNull { a -> respaldos[a.id].orEmpty().takeIf { lista -> lista.any { it.evidencia.papel == PapelEvidencia.RESPALDA } }
            ?.let { AfirmacionDetalle(a, it) } }
    if (textos.none { it.afirmacion.tipo == TipoAfirmacion.HECHO }) return null
    val imagenes = medios.filter { it.acontecimientoId == id && it.revision.estado == EstadoEditorial.APROBADO &&
        it.derechos in setOf(DerechosMedio.AUTORIZADO, DerechosMedio.DOMINIO_PUBLICO) &&
        listOf(it.licencia, it.alt, it.pie, it.autor).all { t -> t.isNotBlank() } }
        .mapNotNull { m -> publicas[m.fuenteId]?.let { MedioDetalle(m, it) } }
    val conexiones = relaciones.filter { it.revision.estado == EstadoEditorial.APROBADO && it.fundamento.isNotBlank() &&
        it.desdeId != it.haciaId && (it.desdeId == id || it.haciaId == id) && it.fuenteIds.isNotEmpty() && it.fuenteIds.all { f -> f in publicas } }
        .mapNotNull { r -> eventos[if (r.desdeId == id) r.haciaId else r.desdeId]?.let { RelacionDetalle(r, it, r.fuenteIds.mapNotNull(publicas::get)) } }
    val bibliografia = (textos.flatMap { it.evidencias.map(RespaldoDetalle::fuente) } + imagenes.map(MedioDetalle::fuente) + conexiones.flatMap(RelacionDetalle::fuentes))
        .distinctBy { it.id }.sortedWith(compareBy<FuenteMemoria> { it.referenciaApa.lowercase() }.thenBy { it.id.valor })
    return DetalleMemoria(evento, textos, imagenes, conexiones, bibliografia)
}

fun etiquetaAfirmacion(tipo: TipoAfirmacion) = when (tipo) {
    TipoAfirmacion.HECHO -> "Hechos documentados"
    TipoAfirmacion.TESTIMONIO -> "Testimonios"
    TipoAfirmacion.INTERPRETACION -> "Interpretaciones"
    TipoAfirmacion.HIPOTESIS -> "Hipótesis"
}
fun etiquetaEvidencia(papel: PapelEvidencia) = when (papel) {
    PapelEvidencia.RESPALDA -> "Respalda"
    PapelEvidencia.CONTRADICE -> "Contradice"
    PapelEvidencia.CONTEXTUALIZA -> "Contextualiza"
}
fun etiquetaRelacion(tipo: TipoRelacion) = when (tipo) {
    TipoRelacion.TEMPORAL -> "Relación temporal"
    TipoRelacion.TEMATICA -> "Relación temática"
    TipoRelacion.ANTECEDENTE_DOCUMENTADO -> "Antecedente documentado"
}
