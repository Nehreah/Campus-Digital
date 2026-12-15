package com.campusdigital.core.model.memoria

/** IDs opacos, estables entre revisiones. No derivarlos de títulos editables. */
data class IdMemoria(val valor: String) {
    init { require(Regex("[a-z][a-z0-9]*(?:_[a-z0-9]+)*").matches(valor) && valor.length <= 96) }
    override fun toString(): String = valor
}

enum class EstadoEditorial { PENDIENTE, APROBADO, RETENIDO, RETIRADO }
enum class PrecisionFecha { ANIO, MES, DIA, INTERVALO, DESCONOCIDA }

/** Calendario gregoriano proleptico. Mes y día ausentes NO equivalen a enero/1. */
data class FechaParcial(val anio: Int, val mes: Int? = null, val dia: Int? = null) {
    init {
        require(anio in 1..9999)
        require(mes == null || mes in 1..12)
        require(dia == null || (mes != null && dia in 1..diasMes(anio, mes)))
    }
    private fun diasMes(a: Int, m: Int): Int = when (m) {
        2 -> if (a % 4 == 0 && (a % 100 != 0 || a % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
}

data class FechaHistorica(
    val etiqueta: String,
    val inicio: FechaParcial? = null,
    val fin: FechaParcial? = null,
    val aproximada: Boolean = false,
) {
    init { require(etiqueta.isNotBlank()); require(fin == null || inicio != null) }
    val precision: PrecisionFecha get() = when {
        inicio == null -> PrecisionFecha.DESCONOCIDA
        fin != null -> PrecisionFecha.INTERVALO
        inicio.dia != null -> PrecisionFecha.DIA
        inicio.mes != null -> PrecisionFecha.MES
        else -> PrecisionFecha.ANIO
    }
}

enum class TerritorioMemoria { AMERICA_LATINA, COLOMBIA, CALI_UNIVALLE }
enum class TipoFuente { ARCHIVO, ARTICULO, LIBRO, PRENSA, INSTITUCIONAL, TESTIMONIO, OTRA }
enum class TipoAfirmacion { HECHO, TESTIMONIO, INTERPRETACION, HIPOTESIS }
enum class PapelEvidencia { RESPALDA, CONTRADICE, CONTEXTUALIZA }
enum class TipoRelacion { TEMPORAL, TEMATICA, ANTECEDENTE_DOCUMENTADO }
enum class DerechosMedio { PENDIENTES, AUTORIZADO, DOMINIO_PUBLICO, RESTRINGIDO }

data class RevisionMemoria(val numero: Int = 1, val estado: EstadoEditorial = EstadoEditorial.PENDIENTE, val nota: String = "") {
    init { require(numero >= 1) }
}

data class AcontecimientoMemoria(
    val id: IdMemoria, val fecha: FechaHistorica, val territorio: TerritorioMemoria,
    val titulo: String, val pais: String? = null, val revision: RevisionMemoria = RevisionMemoria(),
)

data class FuenteMemoria(
    val id: IdMemoria, val titulo: String, val autores: List<String>, val tipo: TipoFuente,
    val referenciaApa: String, val anio: Int? = null, val publicacion: String? = null,
    val doi: String? = null, val urlOriginal: String? = null, val notaAcceso: String = "",
    val revision: RevisionMemoria = RevisionMemoria(),
)

/** Contexto, relevancia e interpretación también son afirmaciones, no texto sin trazabilidad. */
data class AfirmacionMemoria(
    val id: IdMemoria, val acontecimientoId: IdMemoria, val tipo: TipoAfirmacion,
    val texto: String, val revision: RevisionMemoria = RevisionMemoria(),
)

data class EvidenciaMemoria(
    val afirmacionId: IdMemoria, val fuenteId: IdMemoria, val papel: PapelEvidencia,
    val localizador: String = "", val nota: String = "",
    val revision: RevisionMemoria = RevisionMemoria(),
)

data class MedioMemoria(
    val id: IdMemoria, val acontecimientoId: IdMemoria, val fuenteId: IdMemoria,
    val rutaLocal: String, val alt: String, val pie: String, val autor: String,
    val fechaEtiqueta: String, val licencia: String, val derechos: DerechosMedio,
    val sha256: String, val ancho: Int, val alto: Int,
    val urlOrigen: String? = null, val revision: RevisionMemoria = RevisionMemoria(),
)

data class LugarMemoria(
    val id: IdMemoria, val territorio: TerritorioMemoria, val nombre: String,
    val descripcion: String, val fuenteId: IdMemoria,
    // Solo ubicación de lugares públicos. No domicilios ni posiciones de personas.
    val latitud: Double? = null, val longitud: Double? = null,
    val ubicacionPublicaConfirmada: Boolean = false,
    val revision: RevisionMemoria = RevisionMemoria(),
)

data class ConceptoMemoria(
    val id: IdMemoria, val titulo: String, val definicion: String, val fuenteId: IdMemoria,
    val revision: RevisionMemoria = RevisionMemoria(),
)

data class VinculoConceptoMemoria(
    val acontecimientoId: IdMemoria, val conceptoId: IdMemoria, val afirmacionId: IdMemoria,
    val explicacion: String, val revision: RevisionMemoria = RevisionMemoria(),
)

data class VinculoLugarMemoria(val acontecimientoId: IdMemoria, val lugarId: IdMemoria)

data class RelacionMemoria(
    val desdeId: IdMemoria, val haciaId: IdMemoria, val tipo: TipoRelacion,
    val fundamento: String, val fuenteIds: List<IdMemoria>, val revision: RevisionMemoria = RevisionMemoria(),
)

/** Alias del atlas, directo al ID canónico; nunca se resuelve por el título. */
data class AliasAcontecimiento(val original: String, val destino: IdMemoria)

data class CatalogoMemoria(
    val versionEsquema: Int = 1, val revisionContenido: Int = 1,
    val acontecimientos: List<AcontecimientoMemoria> = emptyList(),
    val fuentes: List<FuenteMemoria> = emptyList(),
    val afirmaciones: List<AfirmacionMemoria> = emptyList(),
    val evidencias: List<EvidenciaMemoria> = emptyList(),
    val medios: List<MedioMemoria> = emptyList(),
    val lugares: List<LugarMemoria> = emptyList(),
    val conceptos: List<ConceptoMemoria> = emptyList(),
    val vinculosConceptos: List<VinculoConceptoMemoria> = emptyList(),
    val vinculosLugares: List<VinculoLugarMemoria> = emptyList(),
    val relaciones: List<RelacionMemoria> = emptyList(),
    val alias: List<AliasAcontecimiento> = emptyList(),
)

/** Identificador reservado del catálogo de prueba; no se publica ni se reutiliza en producción. */
const val REVISION_TEMPORAL_MEMORIA = 900000001
