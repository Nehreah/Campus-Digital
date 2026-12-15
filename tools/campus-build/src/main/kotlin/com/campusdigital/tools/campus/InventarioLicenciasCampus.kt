package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.FotoCampus
import java.net.URI
import java.nio.file.Path
import kotlin.io.path.writeText

/** Atribución trazable de una foto publicada; no constituye una autorización jurídica. */
internal data class RegistroLicenciaCampus(
    val original: String,
    val sha256Original: String,
    val foto: FotoCampus,
)

internal object InventarioLicenciasCampus {
    private val pendientes = setOf("desconocido", "desconocida", "pendiente", "sin licencia", "sin autor", "n/a", "na", "unknown", "tbd", "?", "-")

    fun validarCampo(campo: String, valor: String): String {
        val limpio = valor.trim()
        require(limpio.isNotEmpty() && limpio.lowercase() !in pendientes) {
            "Metadato de licencia ausente o pendiente: $campo."
        }
        require(limpio.none { it.isISOControl() }) { "Caracter de control en metadato: $campo." }
        return limpio
    }

    fun validarUrl(valor: String): String {
        val texto = validarCampo("url", valor)
        val uri = runCatching { URI(texto) }.getOrNull()
        require(uri != null && uri.scheme?.lowercase() in setOf("http", "https") &&
            !uri.host.isNullOrBlank() && uri.userInfo == null) {
            "La URL de atribución debe ser HTTP(S), con host y sin credenciales."
        }
        return texto
    }

    // Protege al abrir en una hoja de cálculo. Los valores originales siguen en JSON/SQLite.
    private fun celda(valor: String): String {
        val protegido = if (valor.trimStart().firstOrNull() in setOf('=', '+', '-', '@', '\t', '\r', '\n')) "'$valor" else valor
        return "\"${protegido.replace("\"", "\"\"")}\""
    }

    fun aCsv(registros: List<RegistroLicenciaCampus>): String = buildString {
        appendLine("codigo,archivo_original,sha256_original,autor,licencia,fuente,url,fecha,panoramica,miniatura,detalle,sha256_detalle,revision")
        for (r in registros.sortedWith(compareBy({ it.foto.codigoEdificio }, { it.original }))) {
            val f = r.foto
            appendLine(listOf(f.codigoEdificio, r.original, r.sha256Original, f.autor, f.licencia,
                f.fuente, f.urlFuente, f.fecha, f.esPanoramica.toString(), f.archivoMiniatura,
                f.archivoDetalle, f.sha256Detalle, "revision_documental_requerida").joinToString(",", transform = ::celda))
        }
    }

    fun escribir(registros: List<RegistroLicenciaCampus>, destino: Path) {
        require(registros.map { it.original }.distinct().size == registros.size) { "Original duplicado en inventario." }
        destino.writeText(aCsv(registros))
    }
}
