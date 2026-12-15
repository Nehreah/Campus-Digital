package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

/** Revisión específica de la fecha: una fuente genérica del acontecimiento no basta. */
data class FechaRevisadaHuellas(
    val eventoId: IdMemoria, val revision: RevisionMemoria, val revisionCatalogo: Int,
    val revisionEvento: Int, val fecha: FechaHistorica,
    val afirmacionId: IdMemoria, val revisionAfirmacion: Int,
    val fuenteId: IdMemoria, val revisionFuente: Int, val revisionEvidencia: Int,
    val localizador: String,
)
data class TarjetaHuellas(val id: IdMemoria, val titulo: String)
data class ExplicacionHuellas(val tarjeta: TarjetaHuellas, val fecha: String, val hecho: String, val cita: CitaEducativa)
data class ResultadoHuellas(val ordenValido: Boolean, val explicaciones: List<ExplicacionHuellas>)
internal data class EntradaHuellas(val explicacion: ExplicacionHuellas, val minimo: Int, val maximo: Int)

class SesionHuellas internal constructor(private val entradas: List<EntradaHuellas>, val semilla: Long, val revisionCatalogo: Int) {
    val tarjetas: List<TarjetaHuellas> get() = entradas.map { it.explicacion.tarjeta }
    val ordenInicial: List<IdMemoria> get() = tarjetas.map { it.id }
    private fun esPermutacion(orden: List<IdMemoria>) = orden.size == entradas.size && orden.toSet() == ordenInicial.toSet()
    fun mover(orden: List<IdMemoria>, id: IdMemoria, pasos: Int): List<IdMemoria> {
        if (!esPermutacion(orden) || id !in orden || pasos == 0) return orden.toList()
        val origen = orden.indexOf(id)
        val destino = (origen.toLong() + pasos).coerceIn(0L, orden.lastIndex.toLong()).toInt()
        return orden.toMutableList().apply { add(destino, removeAt(origen)) }
    }
    fun comprobar(orden: List<IdMemoria>): ResultadoHuellas? {
        if (entradas.size < 2 || !esPermutacion(orden)) return null
        val porId = entradas.associateBy { it.explicacion.tarjeta.id }
        val elegidas = orden.map { porId.getValue(it) }
        val correcto = elegidas.indices.all { i -> (i+1 until elegidas.size).all { j -> elegidas[i].minimo <= elegidas[j].maximo } }
        return ResultadoHuellas(correcto, entradas.sortedWith(compareBy<EntradaHuellas> { it.minimo }.thenBy { it.explicacion.tarjeta.id.valor }).map { it.explicacion })
    }
}

object MotorHuellasDelTiempo {
    private fun limites(fecha: FechaHistorica): Pair<Int, Int>? {
        val f = fecha.inicio ?: return null
        if (fecha.aproximada || fecha.fin != null) return null
        val minimo = f.anio * 10000 + (f.mes ?: 1) * 100 + (f.dia ?: 1)
        // 31 es una cota conservadora interna, no una fecha que se muestra al usuario.
        val maximo = f.anio * 10000 + (f.mes ?: 12) * 100 + (f.dia ?: 31)
        return minimo to maximo
    }
    private fun compatibles(a: EntradaHuellas, b: EntradaHuellas): Boolean =
        a.maximo < b.minimo || b.maximo < a.minimo ||
            (a.minimo == a.maximo && b.minimo == b.maximo && a.minimo == b.minimo)
    private fun clave(semilla: Long, id: String): UInt {
        var h = 2166136261u
        for (c in "huellas-v1|$semilla|$id") h = (h xor c.code.toUInt()) * 16777619u
        return h
    }
    fun iniciar(catalogo: CatalogoMemoria, banco: List<FechaRevisadaHuellas>, semilla: Long, cantidad: Int = 5): SesionHuellas {
        require(cantidad in 2..8)
        fun vacia() = SesionHuellas(emptyList(), semilla, catalogo.revisionContenido)
        if (catalogo.versionEsquema != 1 || catalogo.revisionContenido < 1) return vacia()
        val eventos = catalogo.acontecimientos.groupBy { it.id }
        val afirmaciones = catalogo.afirmaciones.groupBy { it.id }
        val fuentes = catalogo.fuentes.groupBy { it.id }
        val evidencias = catalogo.evidencias.groupBy { it.afirmacionId to it.fuenteId }
        val candidatas = banco.groupBy { it.eventoId }.values.mapNotNull { grupo ->
            val r = grupo.singleOrNull() ?: return@mapNotNull null
            val evento = eventos[r.eventoId]?.singleOrNull() ?: return@mapNotNull null
            val a = afirmaciones[r.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
            val f = fuentes[r.fuenteId]?.singleOrNull() ?: return@mapNotNull null
            val e = evidencias[a.id to f.id]?.singleOrNull() ?: return@mapNotNull null
            val (min, max) = limites(evento.fecha) ?: return@mapNotNull null
            if (r.revision.estado != EstadoEditorial.APROBADO || r.revisionCatalogo != catalogo.revisionContenido ||
                evento.revision.estado != EstadoEditorial.APROBADO || evento.revision.numero != r.revisionEvento || evento.fecha != r.fecha || evento.titulo.isBlank() ||
                a.revision.estado != EstadoEditorial.APROBADO || a.revision.numero != r.revisionAfirmacion || a.acontecimientoId != evento.id || a.tipo != TipoAfirmacion.HECHO || a.texto.isBlank() ||
                f.revision.estado != EstadoEditorial.APROBADO || f.revision.numero != r.revisionFuente || f.referenciaApa.isBlank() ||
                e.revision.estado != EstadoEditorial.APROBADO || e.revision.numero != r.revisionEvidencia || e.papel != PapelEvidencia.RESPALDA || r.localizador.isBlank() || e.localizador != r.localizador) return@mapNotNull null
            EntradaHuellas(ExplicacionHuellas(TarjetaHuellas(evento.id, evento.titulo), evento.fecha.etiqueta, a.texto,
                CitaEducativa(f.id, f.referenciaApa, e.localizador, a.id, evento.id, a.tipo)), min, max)
        }.sortedWith(compareBy<EntradaHuellas> { clave(semilla, it.explicacion.tarjeta.id.valor) }.thenBy { it.explicacion.tarjeta.id.valor })
        val elegidas = mutableListOf<EntradaHuellas>()
        for (c in candidatas) if (elegidas.size < cantidad && elegidas.all { compatibles(it, c) }) elegidas.add(c)
        if (elegidas.size < 2) return vacia()
        return SesionHuellas(elegidas.toList(), semilla, catalogo.revisionContenido)
    }
}
