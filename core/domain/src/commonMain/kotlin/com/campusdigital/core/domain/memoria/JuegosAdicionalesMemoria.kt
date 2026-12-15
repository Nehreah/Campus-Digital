package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

enum class JuegoMemoriaI(val titulo: String, val descripcion: String) {
    FRAGMENTOS("Fragmentos", "Reconstruye una afirmación documentada."),
    EPOCA("Adivina la época", "Identifica la década de un acontecimiento."),
    PARALELAS("Historias paralelas", "Explora relaciones documentadas entre acontecimientos.")
}
sealed interface FichaJuegoI {
    val pregunta: PreguntaEducativa
    val revisionEvento: Int
    data class Fragmento(override val pregunta: PreguntaEducativa, override val revisionEvento: Int,
        val prefijo: String, val respuesta: String, val sufijo: String): FichaJuegoI
    data class Epoca(override val pregunta: PreguntaEducativa, override val revisionEvento: Int,
        val decadas: List<Int>): FichaJuegoI
    data class Paralela(override val pregunta: PreguntaEducativa, override val revisionEvento: Int,
        val revisionesOpciones: Map<IdMemoria, Int>, val tipo: TipoRelacion, val revisionRelacion: Int,
        val respaldoDestino: PreguntaEducativa): FichaJuegoI
}
data class ContextoParalelo(val fundamento: String, val tipo: TipoRelacion, val citaDestino: CitaEducativa)
class SesionJuegoI internal constructor(val modo: JuegoMemoriaI, val sesion: SesionEducativa,
    private val paralelas: Map<IdMemoria, ContextoParalelo>) {
    fun contextoTrasRespuesta(id: IdMemoria, opcion: IdMemoria): ContextoParalelo? =
        if (sesion.responder(id, opcion) != null) paralelas[id] else null
}

object MotorJuegosAdicionalesMemoria {
    fun idDecada(inicio: Int) = IdMemoria("decada_$inicio")
    fun etiquetaDecada(inicio: Int) = "$inicio–${inicio + 9}"
    private fun decada(fecha: FechaHistorica): Int? {
        val inicio = fecha.inicio ?: return null
        val a = inicio.anio
        val fin = fecha.fin
        val b = fin?.anio ?: a
        if (fecha.aproximada || b < a || a / 10 != b / 10) return null
        // No aceptar intervalos invertidos aunque pertenezcan a la misma década.
        val mesInicio = inicio.mes
        val mesFin = fin?.mes
        val diaInicio = inicio.dia
        val diaFin = fin?.dia
        if (fin != null && a == b && mesInicio != null && mesFin != null &&
            (mesInicio > mesFin || (mesInicio == mesFin && diaInicio != null && diaFin != null && diaInicio > diaFin))
        ) return null
        return (a / 10 * 10).takeIf { it >= 10 }
    }
    private fun normal(s: String) = s.trim().lowercase().replace(Regex("\\s+"), " ")
    fun iniciar(c: CatalogoMemoria, modo: JuegoMemoriaI, revision: Int, banco: List<FichaJuegoI>, semilla: Long, cantidad: Int = 5): SesionJuegoI {
        val eventos = c.acontecimientos.groupBy { it.id }
        val hechos = c.afirmaciones.groupBy { it.id }
        val contextos = mutableMapOf<IdMemoria, ContextoParalelo>()
        val preguntas = banco.groupBy { it.pregunta.id }.values.mapNotNull { grupo ->
            val ficha = grupo.singleOrNull() ?: return@mapNotNull null
            val p = ficha.pregunta
            val a = hechos[p.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
            val origen = eventos[a.acontecimientoId]?.singleOrNull() ?: return@mapNotNull null
            if (origen.revision.estado != EstadoEditorial.APROBADO || origen.revision.numero != ficha.revisionEvento ||
                a.tipo != TipoAfirmacion.HECHO || p.correctas.size != 1) return@mapNotNull null
            val correcta = p.correctas.single()
            when (ficha) {
                is FichaJuegoI.Fragmento -> {
                    if (modo != JuegoMemoriaI.FRAGMENTOS || ficha.respuesta.isBlank() ||
                        (ficha.prefijo.isBlank() && ficha.sufijo.isBlank()) ||
                        ficha.prefijo + ficha.respuesta + ficha.sufijo != a.texto ||
                        p.opciones.singleOrNull { it.id == correcta }?.texto != ficha.respuesta ||
                        p.opciones.count { normal(it.texto) == normal(ficha.respuesta) } != 1) return@mapNotNull null
                    p.copy(enunciado = "Completa esta afirmación del catálogo (no es una cita literal de la fuente):\n${ficha.prefijo} […] ${ficha.sufijo}")
                }
                is FichaJuegoI.Epoca -> {
                    if (modo != JuegoMemoriaI.EPOCA) return@mapNotNull null
                    val d = decada(origen.fecha) ?: return@mapNotNull null
                    if (ficha.decadas.any { it !in 10..9990 || it % 10 != 0 } || ficha.decadas.distinct().size != ficha.decadas.size ||
                        d !in ficha.decadas || correcta != idDecada(d) ||
                        p.opciones.toSet() != ficha.decadas.map { OpcionEducativa(idDecada(it), etiquetaDecada(it)) }.toSet()) return@mapNotNull null
                    p.copy(enunciado = "¿En qué década se sitúa este acontecimiento?\n${origen.titulo}",
                        explicacion = "Fecha documentada: ${origen.fecha.etiqueta}. ${p.explicacion}")
                }
                is FichaJuegoI.Paralela -> {
                    if (modo != JuegoMemoriaI.PARALELAS || correcta == origen.id ||
                        ficha.revisionesOpciones.keys != p.opciones.map { it.id }.toSet() || origen.id in ficha.revisionesOpciones) return@mapNotNull null
                    for (op in p.opciones) {
                        val evento = eventos[op.id]?.singleOrNull() ?: return@mapNotNull null
                        if (evento.revision.estado != EstadoEditorial.APROBADO || evento.revision.numero != ficha.revisionesOpciones[op.id] ||
                            op.texto != evento.titulo) return@mapNotNull null
                    }
                    val relaciones = c.relaciones.filter { it.desdeId == origen.id && it.haciaId in ficha.revisionesOpciones && it.tipo == ficha.tipo }
                    val r = relaciones.singleOrNull { it.haciaId == correcta } ?: return@mapNotNull null
                    if (r.revision.estado != EstadoEditorial.APROBADO || r.revision.numero != ficha.revisionRelacion || r.fundamento.isBlank() ||
                        relaciones.any { it.haciaId != correcta && it.revision.estado == EstadoEditorial.APROBADO } ||
                        c.relaciones.any { it.haciaId == origen.id && it.desdeId in ficha.revisionesOpciones && it.desdeId != correcta &&
                            it.tipo == ficha.tipo && it.revision.estado == EstadoEditorial.APROBADO }) return@mapNotNull null
                    val destino = ficha.respaldoDestino
                    val aDestino = hechos[destino.afirmacionId]?.singleOrNull() ?: return@mapNotNull null
                    if (aDestino.acontecimientoId != correcta || aDestino.tipo != TipoAfirmacion.HECHO ||
                        r.fuenteIds.toSet() != setOf(p.fuenteId, destino.fuenteId)) return@mapNotNull null
                    val prueba = MotorEducativoMemoria.iniciar(c, BancoEducativo(revision, listOf(destino)), semilla, 1)
                    val cita = destino.correctas.firstOrNull()?.let { prueba.responder(destino.id, it)?.cita } ?: return@mapNotNull null
                    contextos[p.id] = ContextoParalelo(r.fundamento, r.tipo, cita)
                    p.copy(enunciado = "¿Qué acontecimiento tiene esta relación documentada (${r.tipo.name.lowercase().replace('_', ' ')}) con ${origen.titulo}?\n${p.enunciado}")
                }
            }
        }
        val sesion = MotorEducativoMemoria.iniciar(c, BancoEducativo(revision, preguntas), semilla, cantidad)
        return SesionJuegoI(modo, sesion, contextos.filterKeys { id -> sesion.tarjetas.any { it.id == id } })
    }
}
