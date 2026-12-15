package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ThumbHash
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.awt.image.BufferedImage
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import javax.imageio.ImageIO
import kotlin.io.path.createDirectories
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.io.path.writeText

/** Resultado del procesamiento de imágenes WebP del campus (plan 4.3 y 11.3). */
internal data class InformeImagenesCampus(
    val fotos: List<FotoCampus>,
    val bytesTotalesMiniaturas: Long,
    val bytesTotalesDetalle: Long,
) {
    val bytesTotales: Long get() = bytesTotalesMiniaturas + bytesTotalesDetalle
}

private data class LicenciaArchivoImagen(
    val autor: String,
    val licencia: String,
    val fuente: String,
    val urlFuente: String,
    val fecha: String,
    val esPanoramica: Boolean,
)

/**
 * Convierte fotografías locales del campus en dos tamaños WebP sin metadatos EXIF
 * (`320 px` miniatura <= 15 KB y `1280 px` detalle <= 140 KB), exige licencia
 * obligatoria, prohíbe fotos en registros proyectados y verifica el presupuesto
 * total de la sección 4.3 (<= 10 MB).
 */
internal object TuberiaImagenesCampus {
    const val ANCHO_MINIATURA = 320
    const val ANCHO_DETALLE = 1280
    const val MAX_BYTES_MINIATURA = 15 * 1024
    const val MAX_BYTES_DETALLE = 140 * 1024
    const val PRESUPUESTO_TOTAL_BYTES = 10L * 1024 * 1024

    private val EXTENSIONES = setOf("jpg", "jpeg", "png", "webp", "bmp")
    private val jsonPretty = Json { prettyPrint = true }

    fun procesar(
        origenUnivalle: Path,
        edificios: List<EdificioCampus>,
        destinoImagenes: Path,
        comandoFfmpeg: String = "ffmpeg",
    ): InformeImagenesCampus {
        val carpetasPorCodigo = mapearCarpetas(origenUnivalle)
        val fotos = mutableListOf<FotoCampus>()
        var totalMini = 0L
        var totalDetalle = 0L
        destinoImagenes.createDirectories()

        for (edificio in edificios) {
            val carpeta = carpetasPorCodigo[edificio.codigo]
            val procesadas = procesarEdificio(edificio, carpeta, destinoImagenes, comandoFfmpeg)
            procesadas.forEach { foto ->
                totalMini += foto.bytesMiniatura
                totalDetalle += foto.bytesDetalle
                fotos += foto
            }
        }
        val total = totalMini + totalDetalle
        require(total <= PRESUPUESTO_TOTAL_BYTES) {
            "Las imágenes del campus ($total bytes) superan el presupuesto de 10 MB."
        }
        escribirManifiesto(fotos, destinoImagenes, totalMini, totalDetalle)
        return InformeImagenesCampus(fotos, totalMini, totalDetalle)
    }

    private fun procesarEdificio(
        edificio: EdificioCampus,
        carpeta: Path?,
        destinoImagenes: Path,
        comandoFfmpeg: String,
    ): List<FotoCampus> {
        if (carpeta == null) return emptyList()
        val dirImagenes = carpeta.resolve("imagenes")
        val archivos = listarImagenes(dirImagenes)
        if (archivos.isEmpty()) return emptyList()
        require(edificio.estado != EstadoEdificio.PROYECTADO) {
            "El edificio proyectado ${edificio.codigo} no puede incluir fotografías locales."
        }
        val licencias = leerLicencias(dirImagenes.resolve("licencias.json"))
        return archivos.mapIndexed { indice, origen ->
            val meta = licencias[origen.fileName.toString()]
            require(meta != null) {
                "Falta registro de licencia en ${dirImagenes.resolve("licencias.json")} para ${origen.fileName}."
            }
            generarParWebp(edificio.codigo, indice + 1, origen, meta, destinoImagenes, comandoFfmpeg)
        }
    }

    private fun generarParWebp(
        codigo: String,
        indice: Int,
        origen: Path,
        meta: LicenciaArchivoImagen,
        destino: Path,
        ffmpeg: String,
    ): FotoCampus {
        val carpetaSalida = destino.resolve(codigo).createDirectories()
        val nombreMini = "${codigo}_$indice.thumb.webp"
        val nombreDet = "${codigo}_$indice.webp"
        val outMini = carpetaSalida.resolve(nombreMini)
        val outDet = carpetaSalida.resolve(nombreDet)

        ejecutarFfmpegWebp(ffmpeg, origen, outMini, ANCHO_MINIATURA, calidad = 70)
        ejecutarFfmpegWebp(ffmpeg, origen, outDet, ANCHO_DETALLE, calidad = 78)

        val bytesMini = outMini.readBytes()
        val bytesDet = outDet.readBytes()
        require(bytesMini.size <= MAX_BYTES_MINIATURA) {
            "$nombreMini (${bytesMini.size} B) supera el máximo de $MAX_BYTES_MINIATURA B."
        }
        require(bytesDet.size <= MAX_BYTES_DETALLE) {
            "$nombreDet (${bytesDet.size} B) supera el máximo de $MAX_BYTES_DETALLE B."
        }
        val hashThumb = calcularThumbHash(origen)
        return FotoCampus(
            codigoEdificio = codigo,
            archivoMiniatura = "$codigo/$nombreMini",
            archivoDetalle = "$codigo/$nombreDet",
            sha256Miniatura = sha256Hex(bytesMini),
            sha256Detalle = sha256Hex(bytesDet),
            bytesMiniatura = bytesMini.size,
            bytesDetalle = bytesDet.size,
            thumbHash = hashThumb,
            autor = meta.autor,
            licencia = meta.licencia,
            fuente = meta.fuente,
            urlFuente = meta.urlFuente,
            fecha = meta.fecha,
            esPanoramica = meta.esPanoramica,
        )
    }

    private fun ejecutarFfmpegWebp(
        ffmpeg: String,
        origen: Path,
        destino: Path,
        anchoMaximo: Int,
        calidad: Int,
    ) {
        val proceso =
            ProcessBuilder(
                ffmpeg,
                "-y",
                "-i",
                origen.toAbsolutePath().toString(),
                "-map_metadata",
                "-1",
                "-vf",
                "scale='min($anchoMaximo,iw)':-1",
                "-c:v",
                "libwebp",
                "-lossless",
                "0",
                "-quality",
                calidad.toString(),
                destino.toAbsolutePath().toString(),
            ).redirectErrorStream(true).start()
        val salida = proceso.inputStream.bufferedReader().readText()
        val codigo = proceso.waitFor()
        require(codigo == 0) { "ffmpeg falló ($codigo) al convertir ${origen.fileName}: $salida" }
    }

    private fun calcularThumbHash(origen: Path): String {
        val imagen = ImageIO.read(origen.toFile()) ?: return ""
        return ThumbHash.codificarRgba(imagenARgba(imagen), imagen.width, imagen.height)
    }

    private fun leerLicencias(archivo: Path): Map<String, LicenciaArchivoImagen> {
        require(archivo.isRegularFile()) { "Falta el manifiesto de licencias: ${archivo.toAbsolutePath()}" }
        val raiz = Json.parseToJsonElement(archivo.readText()) as? JsonObject
        require(raiz != null) { "licencias.json debe ser un objeto indexado por nombre de archivo." }
        val mapa = linkedMapOf<String, LicenciaArchivoImagen>()
        for ((archivoNombre, valor) in raiz) {
            val obj = valor as? JsonObject ?: error("Entrada inválida en licencias.json para $archivoNombre")
            mapa[archivoNombre] =
                LicenciaArchivoImagen(
                    autor = obj.campoObligatorio("autor"),
                    licencia = obj.campoObligatorio("licencia"),
                    fuente = obj.campoObligatorio("fuente"),
                    urlFuente = obj.campoObligatorio("url"),
                    fecha = obj.campoObligatorio("fecha"),
                    esPanoramica = (obj["panoramica"] as? JsonPrimitive)?.booleanOrNull ?: false,
                )
        }
        return mapa
    }

    private fun listarImagenes(dir: Path): List<Path> {
        if (!dir.isDirectory()) return emptyList()
        return Files.list(dir).use { flujo ->
            flujo
                .toList()
                .filter { p -> p.isRegularFile() && EXTENSIONES.contains(extensionDe(p)) }
                .sortedBy { it.name }
        }
    }

    private fun mapearCarpetas(origen: Path): Map<String, Path> {
        val regex = Regex("^([A-E]\\d{1,3})\\s*-.*")
        val mapa = linkedMapOf<String, Path>()
        Files.list(origen).use { flujo ->
            for (p in flujo.toList()) {
                val hallazgo = if (p.isDirectory()) regex.matchEntire(p.name) else null
                val cod = if (hallazgo != null) hallazgo.groupValues[1] else null
                if (cod != null) mapa[cod] = p
            }
        }
        return mapa
    }

    private fun escribirManifiesto(
        fotos: List<FotoCampus>,
        destino: Path,
        totalMini: Long,
        totalDetalle: Long,
    ) {
        val doc =
            buildJsonObject {
                put("schema", 1)
                put("bytesMiniaturas", totalMini)
                put("bytesDetalle", totalDetalle)
                put("bytesTotales", totalMini + totalDetalle)
                put(
                    "fotos",
                    buildJsonArray {
                        fotos.forEach { f ->
                            add(
                                buildJsonObject {
                                    put("codigo", f.codigoEdificio)
                                    put("miniatura", f.archivoMiniatura)
                                    put("detalle", f.archivoDetalle)
                                    put("sha256Miniatura", f.sha256Miniatura)
                                    put("sha256Detalle", f.sha256Detalle)
                                    put("bytesMiniatura", f.bytesMiniatura)
                                    put("bytesDetalle", f.bytesDetalle)
                                    put("thumbHash", f.thumbHash)
                                    put("autor", f.autor)
                                    put("licencia", f.licencia)
                                    put("fuente", f.fuente)
                                    put("url", f.urlFuente)
                                    put("fecha", f.fecha)
                                    put("esPanoramica", f.esPanoramica)
                                },
                            )
                        }
                    },
                )
            }
        val texto = jsonPretty.encodeToString(JsonObject.serializer(), doc)
        destino.resolve("imagenes_campus.json").writeText("$texto\n")
    }
}

private fun extensionDe(p: Path): String = p.name.substringAfterLast('.', "").lowercase()

private fun imagenARgba(imagen: BufferedImage): ByteArray {
    val w = imagen.width
    val h = imagen.height
    val salida = ByteArray(w * h * 4)
    var i = 0
    for (y in 0 until h) {
        for (x in 0 until w) {
            val argb = imagen.getRGB(x, y)
            salida[i++] = ((argb ushr 16) and 0xFF).toByte()
            salida[i++] = ((argb ushr 8) and 0xFF).toByte()
            salida[i++] = (argb and 0xFF).toByte()
            salida[i++] = ((argb ushr 24) and 0xFF).toByte()
        }
    }
    return salida
}

private fun sha256Hex(bytes: ByteArray): String =
    HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))

private fun JsonObject.campoObligatorio(clave: String): String {
    val elem = get(clave)
    val texto = if (elem == null || elem is JsonNull) "" else (elem as? JsonPrimitive)?.content.orEmpty().trim()
    require(texto.isNotEmpty()) { "Falta el metadato obligatorio de licencia '$clave'." }
    return texto
}
