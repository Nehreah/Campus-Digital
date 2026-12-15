package com.campusdigital.feature.historia

import com.campusdigital.core.model.memoria.*

data class CoordenadaHistorica(val latitud: Double, val longitud: Double) {
    init { require(latitud.isFinite() && longitud.isFinite() && latitud in -90.0..90.0 && longitud in -180.0..180.0) }
}
data class LugarHistorico(val lugar: LugarMemoria, val fuente: FuenteMemoria, val eventos: List<AcontecimientoMemoria>, val coordenada: CoordenadaHistorica?)

/** La ficha de lugar y sus enlaces proceden del catálogo validado; no se geocodifican nombres. */
fun CatalogoMemoria.lugaresHistoricos(): List<LugarHistorico> {
    val fuentesPublicas = fuentes.filter { it.revision.estado == EstadoEditorial.APROBADO && it.referenciaApa.isNotBlank() }.associateBy { it.id }
    val eventos = acontecimientos.mapNotNull { detalle(it.id)?.evento }.associateBy { it.id }
    val vinculos = vinculosLugares.groupBy { it.lugarId }
    return lugares.filter { it.revision.estado == EstadoEditorial.APROBADO && it.ubicacionPublicaConfirmada && it.nombre.isNotBlank() && it.descripcion.isNotBlank() }
        .mapNotNull { l ->
            val fuente = fuentesPublicas[l.fuenteId] ?: return@mapNotNull null
            val lat = l.latitud; val lon = l.longitud
            val coord = if (lat != null && lon != null && lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0) CoordenadaHistorica(lat, lon) else null
            val asociados = vinculos[l.id].orEmpty().mapNotNull { eventos[it.acontecimientoId] }.distinctBy { it.id }.sortedBy { it.id.valor }
            LugarHistorico(l, fuente, asociados, coord)
        }.sortedBy { it.lugar.id.valor }
}

/** Declaración editorial explícita, nunca inferida por similitud, título o fecha de un evento. */
data class ParVisualRevisado(val id: IdMemoria, val lugarId: IdMemoria, val antesId: IdMemoria, val despuesId: IdMemoria,
    val anioAntes: Int, val anioDespues: Int, val fuenteId: IdMemoria, val localizador: String, val fundamento: String, val revision: RevisionMemoria)
data class ComparacionVisual(val par: ParVisualRevisado, val lugar: LugarHistorico, val antes: MedioDetalle, val despues: MedioDetalle, val fuente: FuenteMemoria)

fun CatalogoMemoria.comparacionesVisuales(pares: List<ParVisualRevisado>): List<ComparacionVisual> {
    val sitios = lugaresHistoricos().associateBy { it.lugar.id }
    val imagenes = acontecimientos.flatMap { detalle(it.id)?.medios.orEmpty() }.associateBy { it.medio.id }
    val referencias = fuentes.filter { it.revision.estado == EstadoEditorial.APROBADO && it.referenciaApa.isNotBlank() }.associateBy { it.id }
    val unicos = pares.groupingBy { it.id }.eachCount()
    return pares.mapNotNull { p ->
        if (unicos[p.id] != 1 || p.revision.estado != EstadoEditorial.APROBADO || p.antesId == p.despuesId || p.anioAntes !in 1..9999 || p.anioDespues !in 1..9999 || p.anioAntes >= p.anioDespues || p.localizador.isBlank() || p.fundamento.isBlank()) return@mapNotNull null
        val sitio = sitios[p.lugarId] ?: return@mapNotNull null
        val antes = imagenes[p.antesId] ?: return@mapNotNull null
        val despues = imagenes[p.despuesId] ?: return@mapNotNull null
        val fuente = referencias[p.fuenteId] ?: return@mapNotNull null
        val ids = sitio.eventos.map { it.id }.toSet()
        if (antes.medio.acontecimientoId !in ids || despues.medio.acontecimientoId !in ids || antes.medio.sha256 == despues.medio.sha256 ||
            antes.medio.fechaEtiqueta.isBlank() || despues.medio.fechaEtiqueta.isBlank()) return@mapNotNull null
        ComparacionVisual(p, sitio, antes, despues, fuente)
    }.sortedBy { it.par.id.valor }
}

/** Vacío hasta la aprobación humana de pares y de distribución del archivo binario. */
val paresVisualesPublicados: List<ParVisualRevisado> = emptyList()
val hashesVisualesDistribuibles: Set<String> = emptySet()

fun medioVisualDistribuible(m: MedioMemoria, hashes: Set<String>): Boolean =
    m.revision.estado == EstadoEditorial.APROBADO && m.derechos in setOf(DerechosMedio.AUTORIZADO, DerechosMedio.DOMINIO_PUBLICO) &&
    m.sha256 in hashes && Regex("[a-f0-9]{64}").matches(m.sha256) && m.ancho in 1..1440 && m.alto in 1..1440 &&
    m.rutaLocal.matches(Regex("memoria/medios/[a-z0-9_/-]+\\.webp")) && m.rutaLocal.split('/').all { it.isNotBlank() } &&
    listOf(m.alt, m.pie, m.autor, m.licencia, m.fechaEtiqueta).all { it.isNotBlank() }
