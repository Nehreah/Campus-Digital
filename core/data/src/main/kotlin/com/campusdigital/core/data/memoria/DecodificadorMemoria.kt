package com.campusdigital.core.data.memoria

import com.campusdigital.core.domain.memoria.ValidadorCatalogoMemoria
import com.campusdigital.core.model.memoria.*
import kotlinx.serialization.json.*

/** Contrato público estricto v1. Solo familias habilitadas en 17.15; no acepta el borrador. */
object DecodificadorMemoria {
    const val MAX_BYTES = 2 * 1024 * 1024

    fun leer(bytes: ByteArray): CatalogoMemoria {
        require(bytes.size in 1..MAX_BYTES)
        val raiz = Objeto(Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)),
            "versionEsquema revisionContenido acontecimientos fuentes afirmaciones evidencias medios lugares conceptos vinculosConceptos vinculosLugares relaciones alias")
        // Las restantes familias se habilitarán con su contrato de distribución, no por omisión.
        for (k in listOf("medios", "lugares", "conceptos", "vinculosConceptos", "vinculosLugares", "relaciones")) {
            require(raiz.lista(k).isEmpty())
        }
        val c = CatalogoMemoria(
            versionEsquema = raiz.entero("versionEsquema"), revisionContenido = raiz.entero("revisionContenido"),
            acontecimientos = raiz.lista("acontecimientos").map(::evento),
            fuentes = raiz.lista("fuentes").map(::fuente),
            afirmaciones = raiz.lista("afirmaciones").map(::afirmacion),
            evidencias = raiz.lista("evidencias").map(::evidencia),
            alias = raiz.lista("alias").map { Objeto(it, "original destino").run { AliasAcontecimiento(texto("original"), id("destino")) } },
        )
        require(ValidadorCatalogoMemoria.validar(c, paraPublicacion = true).isEmpty())
        return c
    }

    private fun revision(e: JsonElement) = Objeto(e, "numero estado nota").run {
        require(texto("estado") == "APROBADO" && texto("nota").isEmpty())
        RevisionMemoria(entero("numero"), EstadoEditorial.APROBADO)
    }
    private fun parcial(e: JsonElement) = if (e == JsonNull) null else Objeto(e, "anio mes dia").run {
        FechaParcial(entero("anio"), enteroNulo("mes"), enteroNulo("dia"))
    }
    private fun fecha(e: JsonElement) = Objeto(e, "etiqueta inicio fin aproximada").run {
        FechaHistorica(texto("etiqueta"), parcial(valor("inicio")), parcial(valor("fin")), booleano("aproximada"))
    }
    private fun evento(e: JsonElement) = Objeto(e, "id fecha territorio titulo pais revision").run {
        AcontecimientoMemoria(id("id"), fecha(valor("fecha")), TerritorioMemoria.valueOf(texto("territorio")), texto("titulo"), textoNulo("pais"), revision(valor("revision")))
    }
    private fun fuente(e: JsonElement) = Objeto(e, "id titulo autores tipo referenciaApa anio publicacion doi urlOriginal notaAcceso revision").run {
        FuenteMemoria(id("id"), texto("titulo"), lista("autores").map(::cadena), TipoFuente.valueOf(texto("tipo")), texto("referenciaApa"), enteroNulo("anio"), textoNulo("publicacion"), textoNulo("doi"), textoNulo("urlOriginal"), texto("notaAcceso"), revision(valor("revision")))
    }
    private fun afirmacion(e: JsonElement) = Objeto(e, "id acontecimientoId tipo texto revision").run {
        require(texto("tipo") == "HECHO") // interpretaciones y testimonios requieren otro contrato
        AfirmacionMemoria(id("id"), id("acontecimientoId"), TipoAfirmacion.HECHO, texto("texto"), revision(valor("revision")))
    }
    private fun evidencia(e: JsonElement) = Objeto(e, "afirmacionId fuenteId papel localizador nota revision").run {
        require(texto("nota").isEmpty())
        EvidenciaMemoria(id("afirmacionId"), id("fuenteId"), PapelEvidencia.valueOf(texto("papel")), texto("localizador"), "", revision(valor("revision")))
    }
    private fun cadena(e: JsonElement): String {
        val p = e as? JsonPrimitive ?: error("Tipo inválido")
        require(p.isString && p.content.length <= 32_768)
        return p.content
    }
    private class Objeto(e: JsonElement, campos: String) {
        private val o = e as? JsonObject ?: error("Objeto inválido")
        init { require(o.keys == campos.split(' ').toSet()) }
        fun valor(k: String) = o.getValue(k)
        fun texto(k: String) = cadena(valor(k))
        fun textoNulo(k: String) = valor(k).takeUnless { it == JsonNull }?.let(::cadena)
        fun id(k: String) = IdMemoria(texto(k))
        fun entero(k: String): Int = enteroNulo(k) ?: error("Entero obligatorio")
        fun enteroNulo(k: String): Int? {
            val v = valor(k)
            if (v == JsonNull) return null
            require(v is JsonPrimitive && !v.isString)
            return v.content.toIntOrNull() ?: error("Entero inválido")
        }
        fun booleano(k: String): Boolean {
            val v = valor(k)
            require(v is JsonPrimitive && !v.isString)
            return when (v.content) { "true" -> true; "false" -> false; else -> error("Booleano inválido") }
        }
        fun lista(k: String): JsonArray = (valor(k) as? JsonArray ?: error("Lista inválida")).also { require(it.size <= 5000) }
    }
}
