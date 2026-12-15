package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

/** No comprueba verdad histórica ni licencias reales: solo integridad y estado editorial declarado. */
data class IncidenciaMemoria(val codigo: String, val registro: String)

object ValidadorCatalogoMemoria {
    fun validar(c: CatalogoMemoria, paraPublicacion: Boolean = false): List<IncidenciaMemoria> = buildList {
        fun error(codigo: String, registro: Any) { add(IncidenciaMemoria(codigo, registro.toString())) }
        fun exigir(ok: Boolean, codigo: String, registro: Any) { if (!ok) error(codigo, registro) }
        fun <T : Any> unicos(lista: List<T>, tipo: String) {
            lista.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach { error("duplicado_$tipo", it) }
        }
        fun revision(r: RevisionMemoria, id: Any) {
            if (paraPublicacion) exigir(r.estado == EstadoEditorial.APROBADO, "no_publicable", id)
            if (r.estado == EstadoEditorial.RETENIDO || r.estado == EstadoEditorial.RETIRADO)
                exigir(r.nota.isNotBlank(), "revision_sin_nota", id)
        }
        fun aprobado(r: RevisionMemoria) = r.estado == EstadoEditorial.APROBADO
        fun url(u: String?, id: Any) { if (u != null) exigir(https(u), "url_invalida", id) }
        exigir(c.versionEsquema == 1 && c.revisionContenido > 0, "version_invalida", "catalogo")
        unicos(c.acontecimientos.map { it.id }, "acontecimiento")
        unicos(c.fuentes.map { it.id }, "fuente")
        unicos(c.afirmaciones.map { it.id }, "afirmacion")
        unicos(c.medios.map { it.id }, "medio")
        unicos(c.lugares.map { it.id }, "lugar")
        unicos(c.conceptos.map { it.id }, "concepto")
        unicos(c.evidencias.map { it.afirmacionId to it.fuenteId }, "evidencia")
        unicos(c.vinculosConceptos.map { it.acontecimientoId to it.conceptoId }, "vinculo_concepto")
        unicos(c.vinculosLugares, "vinculo_lugar")
        unicos(c.relaciones.map { Triple(it.desdeId, it.haciaId, it.tipo) }, "relacion")
        unicos(c.alias.map { it.original }, "alias")
        val eventos = c.acontecimientos.associateBy { it.id }
        val fuentes = c.fuentes.associateBy { it.id }
        val afirmaciones = c.afirmaciones.associateBy { it.id }
        val lugares = c.lugares.associateBy { it.id }
        val conceptos = c.conceptos.associateBy { it.id }
        val afirmacionesPorEvento = c.afirmaciones.groupBy { it.acontecimientoId }
        val evidenciasPorAfirmacion = c.evidencias.groupBy { it.afirmacionId }
        fun eventoAprobado(id: IdMemoria) = eventos[id]?.revision?.let(::aprobado) == true
        fun fuenteAprobada(id: IdMemoria) = fuentes[id]?.revision?.let(::aprobado) == true
        fun afirmacionAprobada(id: IdMemoria) = afirmaciones[id]?.revision?.let(::aprobado) == true
        for (e in c.acontecimientos) {
            revision(e.revision, e.id)
            exigir(e.titulo.isNotBlank(), "titulo_vacio", e.id)
            exigir(e.fecha.intervaloValido(), "intervalo_invertido", e.id)
            if (aprobado(e.revision)) exigir(afirmacionesPorEvento[e.id].orEmpty().any { aprobado(it.revision) && it.tipo == TipoAfirmacion.HECHO }, "evento_sin_hecho_aprobado", e.id)
        }
        for (f in c.fuentes) {
            revision(f.revision, f.id); url(f.urlOriginal, f.id)
            exigir(f.titulo.isNotBlank() && f.autores.none { it.isBlank() }, "fuente_incompleta", f.id)
            exigir(f.anio == null || f.anio in 1..9999, "anio_fuente_invalido", f.id)
            if (aprobado(f.revision)) exigir(f.referenciaApa.isNotBlank() && (f.urlOriginal != null || !f.doi.isNullOrBlank() || f.notaAcceso.isNotBlank()), "fuente_sin_trazabilidad", f.id)
        }
        for (a in c.afirmaciones) {
            revision(a.revision, a.id)
            exigir(a.acontecimientoId in eventos, "evento_ausente", a.id)
            exigir(a.texto.isNotBlank(), "afirmacion_vacia", a.id)
            if (aprobado(a.revision)) {
                exigir(evidenciasPorAfirmacion[a.id].orEmpty().any { aprobado(it.revision) && it.papel == PapelEvidencia.RESPALDA && fuenteAprobada(it.fuenteId) }, "afirmacion_sin_respaldo", a.id)
                if (paraPublicacion) exigir(eventoAprobado(a.acontecimientoId), "afirmacion_evento_no_publicable", a.id)
            }
        }
        for (e in c.evidencias) {
            val id = "${e.afirmacionId}/${e.fuenteId}"
            revision(e.revision, id)
            exigir(e.afirmacionId in afirmaciones, "afirmacion_ausente", id)
            exigir(e.fuenteId in fuentes, "fuente_ausente", id)
            if (aprobado(e.revision)) {
                exigir(fuenteAprobada(e.fuenteId) && e.localizador.isNotBlank(), "evidencia_sin_localizador_o_fuente_revisada", id)
                if (paraPublicacion) exigir(afirmacionAprobada(e.afirmacionId), "evidencia_afirmacion_no_publicable", id)
            }
        }
        for (m in c.medios) {
            revision(m.revision, m.id); url(m.urlOrigen, m.id)
            exigir(m.acontecimientoId in eventos && m.fuenteId in fuentes, "medio_referencia_ausente", m.id)
            exigir(rutaRelativa(m.rutaLocal) && Regex("[a-f0-9]{64}").matches(m.sha256), "medio_ruta_o_hash_invalido", m.id)
            exigir(m.ancho > 0 && m.alto > 0, "medio_dimensiones_invalidas", m.id)
            if (aprobado(m.revision)) {
                exigir(m.derechos in setOf(DerechosMedio.AUTORIZADO, DerechosMedio.DOMINIO_PUBLICO) && m.licencia.isNotBlank() && m.alt.isNotBlank() && m.pie.isNotBlank() && m.autor.isNotBlank() && fuenteAprobada(m.fuenteId), "medio_sin_derechos_o_atribucion", m.id)
                if (paraPublicacion) exigir(eventoAprobado(m.acontecimientoId), "medio_evento_no_publicable", m.id)
            }
        }
        for (l in c.lugares) {
            revision(l.revision, l.id)
            exigir(l.fuenteId in fuentes, "fuente_ausente", l.id)
            exigir(l.nombre.isNotBlank() && l.descripcion.isNotBlank(), "lugar_incompleto", l.id)
            val lat = l.latitud
            val lon = l.longitud
            exigir((lat == null && lon == null) || (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0 && l.ubicacionPublicaConfirmada), "coordenadas_no_publicas_o_invalidas", l.id)
            if (aprobado(l.revision)) exigir(fuenteAprobada(l.fuenteId), "fuente_no_aprobada", l.id)
        }
        for (x in c.conceptos) {
            revision(x.revision, x.id)
            exigir(x.fuenteId in fuentes, "fuente_ausente", x.id)
            exigir(x.titulo.isNotBlank() && x.definicion.isNotBlank(), "concepto_incompleto", x.id)
            if (aprobado(x.revision)) exigir(fuenteAprobada(x.fuenteId), "fuente_no_aprobada", x.id)
        }
        for (v in c.vinculosConceptos) {
            val id = "${v.acontecimientoId}/${v.conceptoId}"
            revision(v.revision, id)
            exigir(v.acontecimientoId in eventos && v.conceptoId in conceptos && afirmaciones[v.afirmacionId]?.acontecimientoId == v.acontecimientoId, "vinculo_concepto_invalido", id)
            exigir(v.explicacion.isNotBlank(), "vinculo_sin_explicacion", id)
            if (aprobado(v.revision)) exigir(afirmacionAprobada(v.afirmacionId) && conceptos[v.conceptoId]?.revision?.let(::aprobado) == true && (!paraPublicacion || eventoAprobado(v.acontecimientoId)), "vinculo_no_aprobado", id)
        }
        for (v in c.vinculosLugares) {
            exigir(v.acontecimientoId in eventos && v.lugarId in lugares, "vinculo_lugar_invalido", v)
            if (paraPublicacion) exigir(eventoAprobado(v.acontecimientoId) && lugares[v.lugarId]?.revision?.let(::aprobado) == true, "vinculo_lugar_no_publicable", v)
        }
        for (r in c.relaciones) {
            val id = "${r.desdeId}/${r.haciaId}/${r.tipo}"
            revision(r.revision, id)
            exigir(r.desdeId != r.haciaId && r.desdeId in eventos && r.haciaId in eventos, "relacion_invalida", id)
            exigir(r.fundamento.isNotBlank() && r.fuenteIds.distinct().size == r.fuenteIds.size && r.fuenteIds.all { it in fuentes }, "relacion_sin_fundamento_o_fuente_invalida", id)
            if (aprobado(r.revision)) exigir(r.fuenteIds.isNotEmpty() && r.fuenteIds.all(::fuenteAprobada) && (!paraPublicacion || (eventoAprobado(r.desdeId) && eventoAprobado(r.haciaId))), "relacion_no_aprobada", id)
        }
        val canonicos = eventos.keys.map { it.valor }.toSet()
        for (a in c.alias) {
            exigir(a.original.isNotBlank() && a.original.length <= 160 && a.original.none { it.isISOControl() } && a.original !in canonicos && a.destino in eventos, "alias_invalido", a.original)
        }
    }

    // Subconjunto conservador de URLs HTTPS: sin credenciales, puertos ni escapes en autoridad.
    // No realiza DNS ni certifica que una fuente exista.
    private fun https(u: String): Boolean = u.length <= 2048 &&
        Regex("https://[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+(?:[/?#][^\\s\\\\\\p{Cntrl}]*)?").matches(u)

    private fun rutaRelativa(r: String): Boolean = r.length <= 240 && r.split('/').all {
        it != "." && it != ".." && Regex("[A-Za-z0-9_][A-Za-z0-9_.-]*").matches(it)
    }
}
