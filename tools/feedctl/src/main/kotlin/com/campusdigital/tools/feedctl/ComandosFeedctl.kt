package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.AnalizadorDeFeed
import com.campusdigital.core.domain.feed.FeedFirmado
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.PosixFilePermissions
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * Operaciones principales de `feedctl` para validar, versionar y firmar (plan 9.2).
 *
 * Reutiliza [AnalizadorDeFeed] del dominio para que las reglas del servidor
 * estático y de la app sean exactamente las mismas.
 */
object ComandosFeedctl {
    @OptIn(ExperimentalSerializationApi::class)
    private val JSON_FORMATEADO =
        Json {
            prettyPrint = true
            prettyPrintIndent = "  "
        }

    fun generarClaves(
        rutaPrivada: Path,
        rutaPublica: Path,
    ): Resultado<ParClavesEd25519> {
        if (rutaPrivada.exists()) {
            return fallo("clave_ya_existe", "Ya existe un archivo en ${rutaPrivada.fileName}.")
        }
        val par = ClavesEd25519Jvm.generarPar()
        rutaPrivada.parent?.createDirectories()
        rutaPublica.parent?.createDirectories()
        rutaPrivada.writeText("${par.privadaHex}\n")
        runCatching {
            Files.setPosixFilePermissions(rutaPrivada, PosixFilePermissions.fromString("rw-------"))
        }
        rutaPublica.writeText("${par.publicaHex}\n")
        return Resultado.Exito(par)
    }

    fun validar(
        rutaJson: Path,
        versionAnterior: Long? = null,
        ahoraEpochSeg: Long = Instant.now().epochSecond,
    ): Resultado<FeedFirmado> {
        if (!rutaJson.exists()) return fallo("archivo_no_encontrado", "No existe $rutaJson.")
        return AnalizadorDeFeed.analizar(rutaJson.readBytes(), ahoraEpochSeg, versionAnterior)
    }

    fun incrementarVersion(
        rutaJson: Path,
        ahoraIso: String = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString(),
    ): Resultado<Long> {
        if (!rutaJson.exists()) return fallo("archivo_no_encontrado", "No existe $rutaJson.")
        val objeto =
            runCatching { Json.parseToJsonElement(rutaJson.readText()) as? JsonObject }.getOrNull()
                ?: return fallo("feed_json_invalido", "El archivo no es un objeto JSON válido.")
        val versionActual =
            (objeto["version"] as? JsonPrimitive)?.longOrNull
                ?: return fallo("feed_version_invalida", "No se encontró una versión numérica.")
        val nuevaVersion = versionActual + 1
        val actualizado =
            JsonObject(
                objeto.toMutableMap().apply {
                    put("version", JsonPrimitive(nuevaVersion))
                    put("generado", JsonPrimitive(ahoraIso))
                },
            )
        val textoNuevo = "${JSON_FORMATEADO.encodeToString(JsonObject.serializer(), actualizado)}\n"
        val bytesNuevos = textoNuevo.encodeToByteArray()
        val validacion = AnalizadorDeFeed.analizar(bytesNuevos, Instant.now().epochSecond, versionActual)
        return when (validacion) {
            is Resultado.Fallo -> validacion
            is Resultado.Exito -> {
                rutaJson.writeText(textoNuevo)
                Resultado.Exito(nuevaVersion)
            }
        }
    }

    fun firmar(
        rutaJson: Path,
        rutaPrivada: Path,
        rutaFirmaSalida: Path,
        rutaPublica: Path? = null,
        versionAnterior: Long? = null,
        ahoraEpochSeg: Long = Instant.now().epochSecond,
    ): Resultado<String> {
        if (!rutaJson.exists()) return fallo("archivo_no_encontrado", "No existe $rutaJson.")
        if (!rutaPrivada.exists()) return fallo("clave_no_encontrada", "No existe la clave privada.")

        val bytes = rutaJson.readBytes()
        val validacion = AnalizadorDeFeed.analizar(bytes, ahoraEpochSeg, versionAnterior)
        if (validacion is Resultado.Fallo) return validacion

        return firmarYGuardar(bytes, rutaPrivada, rutaFirmaSalida, rutaPublica)
    }

    private fun firmarYGuardar(
        bytes: ByteArray,
        rutaPrivada: Path,
        rutaFirmaSalida: Path,
        rutaPublica: Path?,
    ): Resultado<String> {
        val privada =
            when (val dec = ClavesEd25519Jvm.decodificarClave(rutaPrivada.readText())) {
                is Resultado.Fallo -> return dec
                is Resultado.Exito -> dec.valor
            }
        val firma =
            when (val res = ClavesEd25519Jvm.firmar(bytes, privada)) {
                is Resultado.Fallo -> return res
                is Resultado.Exito -> res.valor
            }
        val errorPublica = verificarSiHayPublica(bytes, firma, rutaPublica)
        if (errorPublica != null) return errorPublica

        val firmaBase64 = ClavesEd25519Jvm.codificarFirmaBase64(firma)
        rutaFirmaSalida.parent?.createDirectories()
        rutaFirmaSalida.writeText("$firmaBase64\n")
        return Resultado.Exito(firmaBase64)
    }

    fun verificar(
        rutaJson: Path,
        rutaFirma: Path,
        rutaPublica: Path,
        ahoraEpochSeg: Long = Instant.now().epochSecond,
    ): Resultado<FeedFirmado> {
        if (!rutaJson.exists() || !rutaFirma.exists() || !rutaPublica.exists()) {
            return fallo("archivo_no_encontrado", "Falta el JSON, la firma o la clave pública.")
        }
        val bytes = rutaJson.readBytes()
        val firma =
            when (val res = ClavesEd25519Jvm.decodificarFirmaBase64(rutaFirma.readText())) {
                is Resultado.Fallo -> return res
                is Resultado.Exito -> res.valor
            }
        val publica =
            when (val res = ClavesEd25519Jvm.decodificarClave(rutaPublica.readText())) {
                is Resultado.Fallo -> return res
                is Resultado.Exito -> res.valor
            }
        if (!ClavesEd25519Jvm.verificar(bytes, firma, publica)) {
            return fallo("firma_invalida", "La firma Ed25519 no corresponde al archivo.")
        }
        return AnalizadorDeFeed.analizar(bytes, ahoraEpochSeg)
    }

    private fun verificarSiHayPublica(
        bytes: ByteArray,
        firma: ByteArray,
        rutaPublica: Path?,
    ): Resultado.Fallo? {
        if (rutaPublica == null) return null
        if (!rutaPublica.exists()) return fallo("clave_no_encontrada", "No existe la clave pública.")
        return when (val pub = ClavesEd25519Jvm.decodificarClave(rutaPublica.readText())) {
            is Resultado.Fallo -> pub
            is Resultado.Exito ->
                if (!ClavesEd25519Jvm.verificar(bytes, firma, pub.valor)) {
                    fallo("firma_no_coincide_con_publica", "La clave pública no verifica la firma.")
                } else {
                    null
                }
        }
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
}
