package com.campusdigital.core.domain.actualizaciones

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.InstanteUtcIso
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

/**
 * Valida y analiza `version.json` únicamente después de verificar su firma
 * Ed25519 en bytes crudos (plan 8.11 y 10.1).
 */
object AnalizadorDeVersionFirmada {
    private val PATRON_SHA = Regex("^[0-9a-f]{64}$")
    private const val MAX_NOTAS = 1_000

    fun analizar(
        bytes: ByteArray,
        ahoraEpochSeg: Long,
    ): Resultado<VersionPublicada> {
        if (bytes.isEmpty() || bytes.size > TAMANO_MAXIMO_VERSION_BYTES) {
            return fallo("version_tamano_invalido", "El archivo version.json excede el tamaño permitido.")
        }
        return try {
            val raiz =
                Json.parseToJsonElement(bytes.decodeToString().removePrefix("\uFEFF")) as? JsonObject
                    ?: return fallo("version_json_invalido", "version.json debe ser un objeto JSON.")
            Resultado.Exito(construir(raiz, ahoraEpochSeg))
        } catch (error: VersionJsonInvalida) {
            fallo("version_esquema_invalido", error.message.orEmpty())
        } catch (_: SerializationException) {
            fallo("version_json_invalido", "version.json no es JSON válido.")
        } catch (_: IllegalArgumentException) {
            fallo("version_json_invalido", "version.json no es JSON válido.")
        }
    }

    private fun construir(
        obj: JsonObject,
        ahoraEpochSeg: Long,
    ): VersionPublicada {
        exigir(obj.entero("schema") == SCHEMA_VERSION_APP_V1, "Esquema de versión no soportado.")
        val versionCode = obj.entero("versionCode")
        exigir(versionCode > 0, "versionCode debe ser positivo.")
        val versionName = obj.texto("versionName", 32)
        exigir(VersionSemantica.analizar(versionName) != null, "versionName no tiene formato semántico.")
        val url = obj.texto("urlDescarga", 512)
        exigir(ValidadorDeUrl.validar(url) == null, "La URL de descarga debe usar https://.")
        val notas = obj.texto("notas", MAX_NOTAS)
        val sha256 = obj.texto("sha256Apk", 64).lowercase()
        exigir(PATRON_SHA.matches(sha256), "sha256Apk debe ser SHA-256 hexadecimal de 64 caracteres.")
        val critica = obj.booleanoOpcional("critica") ?: false
        val kid = obj.texto("kid", 64)
        val generado = parsearEpoch(obj.texto("generado", 40), "generado")
        val expira = obj.textoOpcional("expira", 40)?.let { parsearEpoch(it, "expira") }
        if (expira != null) {
            exigir(expira >= generado, "expira no puede ser anterior a generado.")
            exigir(ahoraEpochSeg <= expira, "El manifiesto de versión está vencido.")
        }
        return VersionPublicada(
            schema = SCHEMA_VERSION_APP_V1,
            versionCode = versionCode,
            versionName = versionName,
            urlDescarga = url,
            notas = notas,
            sha256Apk = sha256,
            critica = critica,
            kid = kid,
            generadoEpochSeg = generado,
            expiraEpochSeg = expira,
        )
    }

    private fun parsearEpoch(
        iso: String,
        campo: String,
    ): Long =
        InstanteUtcIso.aEpochSegundos(iso)
            ?: throw VersionJsonInvalida("Campo '$campo' inválido: debe ser ISO-8601 UTC.")

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
}

private class VersionJsonInvalida(
    mensaje: String,
) : IllegalArgumentException(mensaje)

private fun exigir(
    condicion: Boolean,
    mensaje: String,
) {
    if (!condicion) throw VersionJsonInvalida(mensaje)
}

private fun JsonObject.entero(nombre: String): Int =
    (get(nombre) as? JsonPrimitive)?.intOrNull
        ?: throw VersionJsonInvalida("'$nombre' debe ser entero.")

private fun JsonObject.booleanoOpcional(nombre: String): Boolean? {
    val valor = get(nombre) ?: return null
    if (valor is JsonNull) return null
    val prim = valor as? JsonPrimitive ?: throw VersionJsonInvalida("'$nombre' debe ser booleano.")
    return prim.booleanOrNull ?: throw VersionJsonInvalida("'$nombre' debe ser booleano.")
}

private fun JsonObject.texto(
    nombre: String,
    maximo: Int,
): String = textoOpcional(nombre, maximo) ?: throw VersionJsonInvalida("'$nombre' es obligatorio.")

private fun JsonObject.textoOpcional(
    nombre: String,
    maximo: Int,
): String? {
    val valor = get(nombre) ?: return null
    if (valor is JsonNull) return null
    val prim = valor as? JsonPrimitive ?: throw VersionJsonInvalida("'$nombre' debe ser texto.")
    if (!prim.isString) throw VersionJsonInvalida("'$nombre' debe ser texto.")
    val limpio = prim.content.trim()
    if (limpio.isEmpty()) return null
    exigir(limpio.length <= maximo, "'$nombre' excede el máximo permitido.")
    return limpio
}
