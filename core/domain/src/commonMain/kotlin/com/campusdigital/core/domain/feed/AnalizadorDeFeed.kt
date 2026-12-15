package com.campusdigital.core.domain.feed

import com.campusdigital.core.common.resultado.Resultado
import kotlinx.serialization.json.JsonObject

/**
 * Analiza y valida `feed.json` desde bytes o texto (plan 8.10 y 9.1).
 *
 * Rechaza archivos mayores a 256 KB antes de analizar el JSON y exige todas las
 * reglas de esquema, monotonicidad y ausencia de datos personales.
 */
object AnalizadorDeFeed {
    private val CLAVES_RAIZ = setOf("schema", "version", "generado", "expira", "kid", "entradas")
    private val CLAVES_ENTRADA =
        setOf("id", "tipo", "nivel", "titulo", "resumen", "cuerpo", "enlace", "publicado", "vence", "imagen")
    private val CLAVES_IMAGEN = setOf("archivo", "sha256", "bytes", "ancho", "alto", "alt", "atribucion")

    fun analizar(
        bytes: ByteArray,
        ahoraEpochSeg: Long,
        versionGuardada: Long? = null,
        permitirExpiradoGuardado: Boolean = false,
    ): Resultado<FeedFirmado> {
        if (bytes.isEmpty()) return falloFeed("feed_vacio", "El feed está vacío.")
        if (bytes.size > TAMANO_MAXIMO_FEED_BYTES) {
            return falloFeed("feed_demasiado_grande", "El feed supera el límite de 256 KB.")
        }
        val texto =
            try {
                bytes.decodeToString(throwOnInvalidSequence = true)
            } catch (_: CharacterCodingException) {
                return falloFeed("feed_utf8_invalido", "El feed no está codificado en UTF-8.")
            }
        return analizarTexto(texto, ahoraEpochSeg, versionGuardada, permitirExpiradoGuardado)
    }

    fun analizarTexto(
        texto: String,
        ahoraEpochSeg: Long,
        versionGuardada: Long? = null,
        permitirExpiradoGuardado: Boolean = false,
    ): Resultado<FeedFirmado> {
        if (texto.encodeToByteArray().size > TAMANO_MAXIMO_FEED_BYTES) {
            return falloFeed("feed_demasiado_grande", "El feed supera el límite de 256 KB.")
        }
        val feed =
            try {
                leerFeed(parsearObjetoJson(texto))
            } catch (error: FeedJsonInvalido) {
                return falloFeed(error.codigo, error.message)
            }
        return ValidadorDeFeed.validar(feed, versionGuardada, ahoraEpochSeg, permitirExpiradoGuardado)
    }

    private fun leerFeed(raiz: JsonObject): FeedFirmado {
        raiz.exigirClavesPermitidas(CLAVES_RAIZ)
        val entradasJson = raiz.listaEntradas("entradas")
        if (entradasJson.size > MAXIMO_ENTRADAS_FEED) {
            throw FeedJsonInvalido("feed_demasiadas_entradas", "El feed supera el límite de entradas.")
        }
        val entradas =
            entradasJson.map { elemento ->
                val obj =
                    elemento as? JsonObject
                        ?: throw FeedJsonInvalido("feed_tipo_invalido", "Cada entrada debe ser un objeto.")
                leerEntrada(obj)
            }
        return FeedFirmado(
            schema = raiz.enteroObligatorio("schema"),
            version = raiz.largoObligatorio("version"),
            generadoEpochSeg = raiz.instanteObligatorio("generado"),
            expiraEpochSeg = raiz.instanteOpcional("expira"),
            kid = raiz.textoObligatorio("kid"),
            entradas = entradas,
        )
    }

    private fun leerEntrada(obj: JsonObject): EntradaFeed {
        obj.exigirClavesPermitidas(CLAVES_ENTRADA)
        val imagenObj = obj["imagen"]?.let(::objetoImagen)
        return EntradaFeed(
            id = obj.textoObligatorio("id"),
            tipo = tipoEntrada(obj.textoObligatorio("tipo")),
            nivel = nivelEntrada(obj.textoObligatorio("nivel")),
            titulo = obj.textoObligatorio("titulo"),
            resumen = obj.textoObligatorio("resumen"),
            cuerpo = obj.textoOpcional("cuerpo"),
            enlace = obj.textoOpcional("enlace"),
            publicadoEpochSeg = obj.instanteObligatorio("publicado"),
            venceEpochSeg = obj.instanteOpcional("vence"),
            imagen = imagenObj?.let(::leerImagen),
        )
    }

    private fun tipoEntrada(clave: String): TipoEntradaFeed =
        TipoEntradaFeed.desdeClave(clave)
            ?: throw FeedJsonInvalido("entrada_tipo_invalido", "Tipo de entrada no reconocido.")

    private fun nivelEntrada(clave: String): NivelEntradaFeed =
        NivelEntradaFeed.desdeClave(clave)
            ?: throw FeedJsonInvalido("entrada_nivel_invalido", "Nivel de entrada no reconocido.")

    private fun objetoImagen(elemento: kotlinx.serialization.json.JsonElement): JsonObject =
        elemento as? JsonObject
            ?: throw FeedJsonInvalido("feed_tipo_invalido", "La imagen debe ser un objeto.")

    private fun leerImagen(obj: JsonObject): ImagenFeed {
        obj.exigirClavesPermitidas(CLAVES_IMAGEN)
        return ImagenFeed(
            archivo = obj.textoObligatorio("archivo"),
            sha256 = obj.textoObligatorio("sha256"),
            bytes = obj.enteroObligatorio("bytes"),
            ancho = obj.enteroObligatorio("ancho"),
            alto = obj.enteroObligatorio("alto"),
            alt = obj.textoObligatorio("alt"),
            atribucion = obj.textoObligatorio("atribucion"),
        )
    }
}
