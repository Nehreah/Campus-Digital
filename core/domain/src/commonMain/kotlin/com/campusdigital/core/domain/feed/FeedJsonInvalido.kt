package com.campusdigital.core.domain.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

internal class FeedJsonInvalido(
    val codigo: String,
    override val message: String,
) : Exception(message)

internal fun JsonObject.exigirClavesPermitidas(permitidas: Set<String>) {
    val extra = keys.firstOrNull { it !in permitidas }
    if (extra != null) throw FeedJsonInvalido("feed_clave_desconocida", "Campo no permitido en el feed.")
}

internal fun JsonObject.textoObligatorio(clave: String): String {
    val prim = this[clave] as? JsonPrimitive ?: throw FeedJsonInvalido("feed_campo_faltante", "Falta $clave.")
    if (!prim.isString) throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser texto.")
    return prim.content
}

internal fun JsonObject.textoOpcional(clave: String): String? {
    val elem = this[clave] ?: return null
    val prim = elem as? JsonPrimitive ?: throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser texto.")
    if (!prim.isString) throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser texto.")
    return prim.content
}

private fun JsonObject.primitivoNumerico(clave: String): JsonPrimitive {
    val prim = this[clave] as? JsonPrimitive ?: throw FeedJsonInvalido("feed_campo_faltante", "Falta $clave.")
    if (prim.isString) throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser entero.")
    return prim
}

internal fun JsonObject.enteroObligatorio(clave: String): Int =
    primitivoNumerico(clave).intOrNull
        ?: throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser entero.")

internal fun JsonObject.largoObligatorio(clave: String): Long =
    primitivoNumerico(clave).longOrNull
        ?: throw FeedJsonInvalido("feed_tipo_invalido", "El campo $clave debe ser entero.")

internal fun JsonObject.instanteObligatorio(clave: String): Long =
    InstanteUtcIso.aEpochSegundos(textoObligatorio(clave))
        ?: throw FeedJsonInvalido("feed_fecha_invalida", "Fecha inválida en $clave.")

internal fun JsonObject.instanteOpcional(clave: String): Long? =
    textoOpcional(clave)?.let { texto ->
        InstanteUtcIso.aEpochSegundos(texto)
            ?: throw FeedJsonInvalido("feed_fecha_invalida", "Fecha inválida en $clave.")
    }

internal fun JsonObject.listaEntradas(clave: String): JsonArray =
    this[clave] as? JsonArray ?: throw FeedJsonInvalido("feed_tipo_invalido", "Falta la lista $clave.")

internal fun parsearObjetoJson(texto: String): JsonObject =
    try {
        Json.parseToJsonElement(texto) as? JsonObject
            ?: throw FeedJsonInvalido("feed_json_invalido", "La raíz del feed debe ser un objeto JSON.")
    } catch (_: SerializationException) {
        throw FeedJsonInvalido("feed_json_invalido", "El archivo del feed no es JSON válido.")
    }

internal fun falloFeed(
    codigo: String,
    mensaje: String,
): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
