package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*

/** Solo catálogo temporal, sin afirmar que las preguntas se revisaron individualmente. */
internal object BancoTemporalMemoria {
    private val revision = RevisionMemoria(1, EstadoEditorial.APROBADO, "Autorización temporal de prueba")
    private data class Base(val evento: AcontecimientoMemoria, val hecho: AfirmacionMemoria,
        val fuente: FuenteMemoria, val evidencia: EvidenciaMemoria)
    // No usar sucesos violentos como material de competición o cronología.
    private val sensible = Regex("masacre|matanza|asesin|muerte|muert|mártir|martir|víctima|victima|atentad|ataque|represi|violenc|dispar|herid|militar|dictadur|desaparici|tortur|sangr|bomb|ejecuci|fallec|fusil|traged|terror|armad|policial|crimen|conflicto", RegexOption.IGNORE_CASE)
    private fun bases(c: CatalogoMemoria): List<Base> {
        if (c.revisionContenido != REVISION_TEMPORAL_MEMORIA) return emptyList()
        return c.acontecimientos.mapNotNull { evento ->
            val hecho = c.afirmaciones.firstOrNull { it.acontecimientoId == evento.id && it.tipo == TipoAfirmacion.HECHO } ?: return@mapNotNull null
            if (sensible.containsMatchIn(evento.titulo + " " + hecho.texto)) return@mapNotNull null
            val evidencia = c.evidencias.firstOrNull { it.afirmacionId == hecho.id && it.papel == PapelEvidencia.RESPALDA && it.localizador.isNotBlank() } ?: return@mapNotNull null
            val fuente = c.fuentes.singleOrNull { it.id == evidencia.fuenteId } ?: return@mapNotNull null
            Base(evento, hecho, fuente, evidencia)
        }
    }
    fun fechas(c: CatalogoMemoria): List<FechaRevisadaHuellas> = bases(c).filter {
        it.evento.fecha.inicio != null && it.evento.fecha.fin == null && !it.evento.fecha.aproximada
    }.map { (v,a,f,e) ->
        FechaRevisadaHuellas(v.id, revision, c.revisionContenido, v.revision.numero, v.fecha,
            a.id, a.revision.numero, f.id, f.revision.numero, e.revision.numero, e.localizador)
    }
    private fun pregunta(c: CatalogoMemoria, b: Base, prefijo: String, opciones: List<OpcionEducativa>,
        correcta: IdMemoria, enunciado: String, pista: String, explicacion: String): PreguntaEducativa =
        PreguntaEducativa(IdMemoria("tmp_"+prefijo+"_"+b.hecho.id.valor.take(75)), revision, c.revisionContenido,
            b.hecho.id, b.hecho.revision.numero, b.fuente.id, b.fuente.revision.numero,
            b.evidencia.revision.numero, b.evidencia.localizador, enunciado, opciones, setOf(correcta),
            listOf(pista), explicacion)
    fun epocas(c: CatalogoMemoria): List<FichaJuegoI.Epoca> = bases(c).mapNotNull { b ->
        val fecha = b.evento.fecha
        val anio = fecha.inicio?.anio ?: return@mapNotNull null
        if (fecha.aproximada || (fecha.fin?.anio ?: anio) / 10 != anio / 10) return@mapNotNull null
        val d = anio / 10 * 10
        if (d !in 20..9980) return@mapNotNull null
        val decadas = listOf(d-10,d,d+10)
        val opciones = decadas.map { OpcionEducativa(MotorJuegosAdicionalesMemoria.idDecada(it), MotorJuegosAdicionalesMemoria.etiquetaDecada(it)) }
        FichaJuegoI.Epoca(pregunta(c,b,"epoca",opciones,MotorJuegosAdicionalesMemoria.idDecada(d),
            "Identifica la década.", "Consulta el contexto de la ficha.", "Pregunta temporal, pendiente de verificación individual."),
            b.evento.revision.numero, decadas)
    }
    fun detective(c: CatalogoMemoria): List<ExpedienteDetective> {
        val bs = bases(c)
        return bs.mapNotNull { b ->
            val alternativas = bs.filter { it.evento.id != b.evento.id && it.evento.titulo != b.evento.titulo && it.evento.titulo !in b.hecho.texto }
                .distinctBy { it.evento.titulo }.take(2)
            if (alternativas.size < 2) return@mapNotNull null
            val eventos = listOf(b) + alternativas
            val opciones = eventos.map { OpcionEducativa(it.evento.id,it.evento.titulo) }
            val p = pregunta(c,b,"detective",opciones,b.evento.id,"¿A qué ficha corresponde esta afirmación del catálogo?\n${b.hecho.texto}",
                "Territorio: ${b.evento.pais ?: b.evento.territorio.name}.", "Correspondencia temporal del catálogo. Revisa la referencia antes de confirmar.")
            ExpedienteDetective(p,eventos.associate { it.evento.id to it.evento.revision.numero })
        }
    }
    fun clasificar(c: CatalogoMemoria): List<FichaJuegoII.Clasificar> = bases(c).map { b ->
        val opciones = TipoAfirmacion.entries.map { OpcionEducativa(MotorJuegosCriticosMemoria.idTipo(it),MotorJuegosCriticosMemoria.etiquetaTipo(it)) }
        FichaJuegoII.Clasificar(pregunta(c,b,"tipo",opciones,MotorJuegosCriticosMemoria.idTipo(b.hecho.tipo),
            "Clasificación del catálogo.", "Comprueba si la afirmación es contrastable.", "Clasificación provisional; el conjunto actual contiene hechos respaldados."),
            b.evento.revision.numero)
    }
}
