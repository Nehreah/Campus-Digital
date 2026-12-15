package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

/** Las preguntas y sus distractores requieren revisión editorial explícita. */
data class OpcionEducativa(val id: IdMemoria, val texto: String)
data class PreguntaEducativa(
    val id: IdMemoria, val revision: RevisionMemoria, val revisionCatalogo: Int,
    val afirmacionId: IdMemoria, val revisionAfirmacion: Int,
    val fuenteId: IdMemoria, val revisionFuente: Int, val revisionEvidencia: Int, val localizador: String,
    val enunciado: String, val opciones: List<OpcionEducativa>, val correctas: Set<IdMemoria>,
    val pistas: List<String>, val explicacion: String,
)
data class BancoEducativo(val revision: Int, val preguntas: List<PreguntaEducativa>) {
    init { require(revision > 0) }
}
data class CitaEducativa(val fuenteId: IdMemoria, val referenciaApa: String, val localizador: String,
    val afirmacionId: IdMemoria, val acontecimientoId: IdMemoria, val tipo: TipoAfirmacion)
data class TarjetaEducativa(val id: IdMemoria, val enunciado: String, val opciones: List<OpcionEducativa>)
data class RetroalimentacionEducativa(val correcta: Boolean, val explicacion: String,
    val correctas: Set<IdMemoria>, val cita: CitaEducativa)

/** No conserva respuestas, tiempos, puntuaciones, identidad ni historial entre sesiones. */
class SesionEducativa internal constructor(
    val semilla: Long, val revisionBanco: Int, val revisionCatalogo: Int,
    private val entradas: List<EntradaEducativa>,
) {
    val tarjetas: List<TarjetaEducativa> get() = entradas.map { TarjetaEducativa(it.pregunta.id, it.pregunta.enunciado, it.opciones.toList()) }
    fun pista(id: IdMemoria, indice: Int): String? = entradas.firstOrNull { it.pregunta.id == id }?.pregunta?.pistas?.getOrNull(indice)
    fun responder(id: IdMemoria, opcion: IdMemoria): RetroalimentacionEducativa? {
        val entrada = entradas.firstOrNull { it.pregunta.id == id } ?: return null
        if (entrada.opciones.none { it.id == opcion }) return null
        val p = entrada.pregunta
        return RetroalimentacionEducativa(opcion in p.correctas, p.explicacion, p.correctas.toSet(), entrada.cita)
    }
    fun repetir(): SesionEducativa = SesionEducativa(semilla, revisionBanco, revisionCatalogo, entradas)
}
internal data class EntradaEducativa(val pregunta: PreguntaEducativa, val opciones: List<OpcionEducativa>, val cita: CitaEducativa)

object MotorEducativoMemoria {
    const val VERSION_MOTOR = 1
    const val MAX_PREGUNTAS = 30
    private fun normalizar(texto: String): String = texto.trim().lowercase().replace(Regex("\\s+"), " ")
    // FNV-1a sobre unidades UTF-16; desempate por ID estable.
    private fun clave(semilla: Long, espacio: String, id: String): UInt {
        var h = 2166136261u
        for (c in "$VERSION_MOTOR|$semilla|$espacio|$id") h = (h xor c.code.toUInt()) * 16777619u
        return h
    }
    fun iniciar(catalogo: CatalogoMemoria, banco: BancoEducativo, semilla: Long, cantidad: Int = 10): SesionEducativa {
        require(cantidad in 1..MAX_PREGUNTAS)
        val entradas = if (catalogo.versionEsquema != 1 || catalogo.revisionContenido < 1) emptyList() else {
            val eventos = catalogo.acontecimientos.groupBy { it.id }
            val afirmaciones = catalogo.afirmaciones.groupBy { it.id }
            val fuentes = catalogo.fuentes.groupBy { it.id }
            val evidencias = catalogo.evidencias.groupBy { it.afirmacionId to it.fuenteId }
            banco.preguntas.groupBy { it.id }.values.mapNotNull { grupo ->
                val p = grupo.singleOrNull() ?: return@mapNotNull null
                if (p.revision.estado != EstadoEditorial.APROBADO || p.revisionCatalogo != catalogo.revisionContenido ||
                    p.enunciado.isBlank() || p.explicacion.isBlank() || p.localizador.isBlank() ||
                    p.pistas.isEmpty() || p.pistas.any { it.isBlank() } || p.opciones.size !in 2..6 ||
                    p.opciones.any { it.texto.isBlank() } || p.opciones.map { it.id }.distinct().size != p.opciones.size ||
                    p.opciones.map { normalizar(it.texto) }.distinct().size != p.opciones.size ||
                    p.correctas.isEmpty() || p.correctas.size >= p.opciones.size ||
                    !p.opciones.map { it.id }.containsAll(p.correctas)) return@mapNotNull null
                val a = afirmaciones[p.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
                val evento = eventos[a.acontecimientoId]?.singleOrNull() ?: return@mapNotNull null
                val f = fuentes[p.fuenteId]?.singleOrNull() ?: return@mapNotNull null
                val e = evidencias[a.id to f.id]?.singleOrNull() ?: return@mapNotNull null
                if (a.revision.estado != EstadoEditorial.APROBADO || a.revision.numero != p.revisionAfirmacion || a.texto.isBlank() ||
                    evento.revision.estado != EstadoEditorial.APROBADO || evento.titulo.isBlank() ||
                    f.revision.estado != EstadoEditorial.APROBADO || f.revision.numero != p.revisionFuente || f.referenciaApa.isBlank() ||
                    e.revision.estado != EstadoEditorial.APROBADO || e.revision.numero != p.revisionEvidencia ||
                    e.papel != PapelEvidencia.RESPALDA || e.localizador != p.localizador) return@mapNotNull null
                val snapshot = p.copy(opciones = p.opciones.toList(), correctas = p.correctas.toSet(), pistas = p.pistas.toList())
                val opciones = snapshot.opciones.sortedWith(compareBy<OpcionEducativa> { clave(semilla, p.id.valor, it.id.valor) }.thenBy { it.id.valor })
                EntradaEducativa(snapshot, opciones, CitaEducativa(f.id, f.referenciaApa, e.localizador, a.id, evento.id, a.tipo))
            }.sortedWith(compareBy<EntradaEducativa> { clave(semilla, "preguntas", it.pregunta.id.valor) }.thenBy { it.pregunta.id.valor }).take(cantidad)
        }
        return SesionEducativa(semilla, banco.revision, catalogo.revisionContenido, entradas)
    }
}
