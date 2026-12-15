package com.campusdigital.core.domain.feed

/** Versión del esquema de feed soportada por la app (plan 8.10 y 9.1). */
const val SCHEMA_FEED_V1 = 1

/** Límite superior en bytes para `feed.json` antes de analizarlo. */
const val TAMANO_MAXIMO_FEED_BYTES = 256 * 1024

/** Límite superior en bytes para cada imagen WebP referenciada por el feed. */
const val TAMANO_MAXIMO_IMAGEN_BYTES = 300 * 1024

/** Límite máximo de entradas por documento para evitar saturación en memoria. */
const val MAXIMO_ENTRADAS_FEED = 200

/** Categorías admitidas por los tres canales de notificación del feed. */
enum class TipoEntradaFeed(
    val clave: String,
) {
    NOTICIA("noticia"),
    NOTIFICACION("notificacion"),
    ALERTA("alerta"),
    ;

    companion object {
        fun desdeClave(clave: String): TipoEntradaFeed? = entries.firstOrNull { it.clave == clave }
    }
}

/** Nivel de prioridad de cada entrada del feed. */
enum class NivelEntradaFeed(
    val clave: String,
) {
    INFORMATIVO("informativo"),
    IMPORTANTE("importante"),
    CRITICO("critico"),
    ;

    companion object {
        fun desdeClave(clave: String): NivelEntradaFeed? = entries.firstOrNull { it.clave == clave }
    }
}

/** Imagen WebP opcional asociada a una entrada, con su SHA-256 y atribución. */
data class ImagenFeed(
    val archivo: String,
    val sha256: String,
    val bytes: Int,
    val ancho: Int,
    val alto: Int,
    val alt: String,
    val atribucion: String,
)

/** Entrada individual del feed firmado. */
data class EntradaFeed(
    val id: String,
    val tipo: TipoEntradaFeed,
    val nivel: NivelEntradaFeed,
    val titulo: String,
    val resumen: String,
    val cuerpo: String? = null,
    val enlace: String? = null,
    val publicadoEpochSeg: Long,
    val venceEpochSeg: Long? = null,
    val imagen: ImagenFeed? = null,
)

/** Documento completo del feed firmado tras validar esquema y reglas. */
data class FeedFirmado(
    val schema: Int,
    val version: Long,
    val generadoEpochSeg: Long,
    val expiraEpochSeg: Long? = null,
    val kid: String,
    val entradas: List<EntradaFeed>,
)
