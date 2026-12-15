package com.campusdigital.feature.historia

import com.campusdigital.core.model.memoria.*
import java.text.Normalizer
import java.util.Locale
import java.net.URI

data class VinculoBiblioteca(val evento: AcontecimientoMemoria, val afirmacion: AfirmacionMemoria, val evidencia: EvidenciaMemoria)
data class FichaBiblioteca(val fuente: FuenteMemoria, val vinculos: List<VinculoBiblioteca>)
data class FiltroBiblioteca(val consulta: String = "", val autor: String = "", val anio: Int? = null,
    val sinAnio: Boolean = false, val tipo: TipoFuente? = null, val territorio: TerritorioMemoria? = null, val fuenteId: IdMemoria? = null)

private fun normalizarBiblioteca(texto: String) = Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").trim()
private fun contieneBiblioteca(texto: String, consulta: String): Boolean =
    normalizarBiblioteca(consulta).split(Regex("\\s+")).all { it in normalizarBiblioteca(texto) }

/** El territorio pertenece al acontecimiento documentado, no al domicilio del autor. */
fun CatalogoMemoria.biblioteca(): List<FichaBiblioteca> {
    val publicas = fuentes.filter { it.revision.estado == EstadoEditorial.APROBADO && it.referenciaApa.isNotBlank() }.distinctBy { it.id }
    val fuentesIds = publicas.map { it.id }.toSet()
    val eventos = acontecimientos.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    val evidenciasValidas = evidencias.filter { it.revision.estado == EstadoEditorial.APROBADO && it.fuenteId in fuentesIds && it.localizador.isNotBlank() }
    val respaldadas = evidenciasValidas.filter { it.papel == PapelEvidencia.RESPALDA }.map { it.afirmacionId }.toSet()
    val afirmacionesValidas = afirmaciones.filter { it.revision.estado == EstadoEditorial.APROBADO && it.id in respaldadas && it.acontecimientoId in eventos }.associateBy { it.id }
    // El destino de detalle requiere al menos un hecho documentado.
    val eventosConDetalle = afirmacionesValidas.values.filter { it.tipo == TipoAfirmacion.HECHO }.map { it.acontecimientoId }.toSet()
    val vinculos = evidenciasValidas.mapNotNull { e ->
        val a = afirmacionesValidas[e.afirmacionId] ?: return@mapNotNull null
        if (a.acontecimientoId !in eventosConDetalle) return@mapNotNull null
        VinculoBiblioteca(eventos.getValue(a.acontecimientoId), a, e)
    }.distinctBy { it.afirmacion.id to it.evidencia.fuenteId }.groupBy { it.evidencia.fuenteId }
    return publicas.map { FichaBiblioteca(it, vinculos[it.id].orEmpty()) }
        .sortedWith(compareBy<FichaBiblioteca> { normalizarBiblioteca(it.fuente.titulo) }.thenBy { it.fuente.id.valor })
}

fun List<FichaBiblioteca>.filtrarBiblioteca(f: FiltroBiblioteca): List<FichaBiblioteca> = filter { ficha ->
    val s = ficha.fuente
    val vinculos = ficha.vinculos.filter { f.territorio == null || it.evento.territorio == f.territorio }
    val texto = (listOf(s.titulo, s.referenciaApa, s.publicacion.orEmpty(), s.doi.orEmpty(), s.anio?.toString().orEmpty()) + s.autores +
        vinculos.flatMap { listOf(it.evento.titulo, it.afirmacion.texto) }).joinToString(" ")
    (f.fuenteId == null || s.id == f.fuenteId) && (f.tipo == null || s.tipo == f.tipo) &&
        (f.anio == null || s.anio == f.anio) && (!f.sinAnio || s.anio == null) &&
        (f.territorio == null || vinculos.isNotEmpty()) && contieneBiblioteca(s.autores.joinToString(" "), f.autor) &&
        contieneBiblioteca(texto, f.consulta)
}.map { ficha -> if (f.territorio == null) ficha else ficha.copy(vinculos = ficha.vinculos.filter { it.evento.territorio == f.territorio }) }

fun etiquetaTipoFuente(tipo: TipoFuente) = when(tipo) {
    TipoFuente.ARCHIVO -> "Archivo"; TipoFuente.ARTICULO -> "Artículo"; TipoFuente.LIBRO -> "Libro"
    TipoFuente.PRENSA -> "Prensa"; TipoFuente.INSTITUCIONAL -> "Institucional"; TipoFuente.TESTIMONIO -> "Testimonio"; TipoFuente.OTRA -> "Otra"
}

data class EnlaceBiblioteca(val url: String, val dominio: String)
/** Solo URL original editorial HTTPS, sin credenciales, puertos ni escapes en autoridad. No verifica disponibilidad. */
fun enlaceBiblioteca(fuente: FuenteMemoria): EnlaceBiblioteca? {
    if (fuente.revision.estado != EstadoEditorial.APROBADO) return null
    val url = fuente.urlOriginal ?: return null
    if (url.length > 2048 || !Regex("https://[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+(?:[/?#][^\\s\\\\\\p{Cntrl}]*)?").matches(url)) return null
    val uri = runCatching { URI(url) }.getOrNull() ?: return null
    val host = uri.host ?: return null
    if (uri.scheme != "https" || uri.userInfo != null || uri.port != -1 || host != uri.rawAuthority) return null
    return EnlaceBiblioteca(url, host.lowercase(Locale.ROOT))
}
