package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Resultado de generar una nueva clave para rotación sin perder respaldo (plan 9.3). */
data class ResultadoRotacion(
    val kid: String,
    val par: ParClavesEd25519,
    val kidAnterior: String?,
)

/**
 * Rota el identificador de clave (`kid`) del feed manteniendo la clave anterior
 * documentada hasta que la app reciba el cambio en sus dos claves incrustadas.
 */
object RotacionDeClaves {
    private val PATRON_KID = Regex("^[A-Za-z0-9._-]{1,64}$")

    @OptIn(ExperimentalSerializationApi::class)
    private val JSON_FORMATEADO =
        Json {
            prettyPrint = true
            prettyPrintIndent = "  "
        }

    fun rotar(
        nuevoKid: String,
        rutaPrivada: Path,
        rutaPublica: Path,
        rutaFeedJson: Path? = null,
    ): Resultado<ResultadoRotacion> {
        if (!PATRON_KID.matches(nuevoKid)) {
            return fallo("kid_invalido", "El kid solo puede usar letras, números, punto, guion y guion bajo.")
        }
        val par =
            when (val res = ComandosFeedctl.generarClaves(rutaPrivada, rutaPublica)) {
                is Resultado.Fallo -> return res
                is Resultado.Exito -> res.valor
            }
        val anterior =
            if (rutaFeedJson != null && rutaFeedJson.exists()) {
                when (val act = actualizarKidEnFeed(rutaFeedJson, nuevoKid)) {
                    is Resultado.Fallo -> return act
                    is Resultado.Exito -> act.valor
                }
            } else {
                null
            }
        return Resultado.Exito(ResultadoRotacion(nuevoKid, par, anterior))
    }

    private fun actualizarKidEnFeed(
        rutaFeedJson: Path,
        nuevoKid: String,
    ): Resultado<String?> {
        val objeto =
            runCatching { Json.parseToJsonElement(rutaFeedJson.readText()) as? JsonObject }.getOrNull()
                ?: return fallo("feed_json_invalido", "El archivo del feed no es un objeto JSON válido.")
        val anterior = (objeto["kid"] as? JsonPrimitive)?.content
        val actualizado =
            JsonObject(
                objeto.toMutableMap().apply {
                    put("kid", JsonPrimitive(nuevoKid))
                },
            )
        rutaFeedJson.writeText("${JSON_FORMATEADO.encodeToString(JsonObject.serializer(), actualizado)}\n")
        return Resultado.Exito(anterior)
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
}
