package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ThumbHash
import kotlinx.serialization.json.Json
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
    val atribuciones: List<RegistroLicenciaCampus>,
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
        val atribuciones = mutableListOf<RegistroLicenciaCampus>()
        val codigos = edificios.map { it.codigo }.toSet()
        // Auditar todos los manifiestos antes de ejecutar FFmpeg o escribir resultados.
        for ((codigo, carpeta) in carpetasPorCodigo) {
            val dir = carpeta.resolve("imagenes")
            val archivos = listarImagenes(dir)
            if (archivos.isNotEmpty()) require(codigo in codigos) { "Fotos de edificio desconocido: $codigo" }
            if (archivos.isNotEmpty() || dir.resolve("licencias.json").isRegularFile()) {
                val licencias = leerLicencias(dir.resolve("licencias.json"))
                val nombres = archivos.map { it.name }.toSet()
                require(licencias.keys == nombres) {
                    "Inventario inconsistente para $codigo: faltan ${nombres - licencias.keys}; sobran ${licencias.keys - nombres}."
                }
            }
        }
        for (edificio in edificios) {
            if (edificio.estado == EstadoEdificio.PROYECTADO || edificio.estadoSegunCarpetas == EstadoEdificio.PROYECTADO) {
                require(carpetasPorCodigo[edificio.codigo]?.let { listarImagenes(it.resolve("imagenes")).isEmpty() } != false) {
                    "El edificio proyectado ${edificio.codigo} no puede incluir fotografías locales."
                }
            }
        }
        var totalMini = 0L
        var totalDetalle = 0L
        destinoImagenes.createDirectories()

        for (edificio in edificios.sortedBy { it.codigo }) {
            val carpeta = carpetasPorCodigo[edificio.codigo]
            val procesadas = procesarEdificio(edificio, carpeta, destinoImagenes, comandoFfmpeg)
            procesadas.forEach { registro ->
                val foto = registro.foto
                atribuciones += registro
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
        return InformeImagenesCampus(fotos, totalMini, totalDetalle, atribuciones)
    }

    private fun procesarEdificio(
        edificio: EdificioCampus,
        carpeta: Path?,
        destinoImagenes: Path,
        comandoFfmpeg: String,
    ): List<RegistroLicenciaCampus> {
        if (carpeta == null) return emptyList()
        val dirImagenes = carpeta.resolve("imagenes")
        val archivos = listarImagenes(dirImagenes)
        if (archivos.isEmpty()) return emptyList()
        require(
            edificio.estado != EstadoEdificio.PROYECTADO && edificio.estadoSegunCarpetas != EstadoEdificio.PROYECTADO,
        ) {
            "El edificio proyectado ${edificio.codigo} no puede incluir fotografías locales."
        }
        val licencias = leerLicencias(dirImagenes.resolve("licencias.json"))
        return archivos.mapIndexed { indice, origen ->
            val meta = licencias[origen.fileName.toString()]
            require(meta != null) {
                "Falta registro de licencia en ${dirImagenes.resolve("licencias.json")} para ${origen.fileName}."
            }
            val huella = sha256Hex(origen.readBytes())
            val foto = generarParWebp(edificio.codigo, indice + 1, origen, meta, destinoImagenes, comandoFfmpeg)
            RegistroLicenciaCampus("${carpeta.name}/imagenes/${origen.name}", huella, foto)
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

        generarWebpAcotado(ffmpeg, origen, outMini, ANCHO_MINIATURA, 70, MAX_BYTES_MINIATURA)
        generarWebpAcotado(ffmpeg, origen, outDet, ANCHO_DETALLE, 78, MAX_BYTES_DETALLE)

        val bytesMini = outMini.readBytes()
        val bytesDet = outDet.readBytes()
        require(bytesMini.size <= MAX_BYTES_MINIATURA) {
            "$nombreMini (${bytesMini.size} B) supera el máximo de $MAX_BYTES_MINIATURA B."
        }
        require(bytesDet.size <= MAX_BYTES_DETALLE) {
            "$nombreDet (${bytesDet.size} B) supera el máximo de $MAX_BYTES_DETALLE B."
        }
        val hashThumb = calcularThumbHash(ffmpeg, outMini)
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

    private fun generarWebpAcotado(
        ffmpeg: String,
        origen: Path,
        destino: Path,
        ancho: Int,
        calidad: Int,
        maxBytes: Int,
    ) {
        // Reduce la calidad gradualmente sin recortar ni deformar la fotografía.
        for (q in (calidad downTo 30 step 5).toList() + 25) {
            ejecutarFfmpegWebp(ffmpeg, origen, destino, ancho, q)
            if (Files.size(destino) <= maxBytes) return
        }
        error("${origen.fileName} no cabe en $maxBytes B sin sacrificar la calidad mínima.")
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
                "-frames:v",
                "1",
                "-map_metadata",
                "-1",
                "-vf",
                "scale='min($anchoMaximo,iw)':'max(1,round(ih*min($anchoMaximo,iw)/iw))'",
                "-c:v",
                "libwebp",
                "-lossless",
                "0",
                "-quality",
                calidad.toString(),
                destino.toAbsolutePath().toString(),
            ).redirectErrorStream(true).start()
        val salida = proceso.inputStream.bufferedReader().use { it.readText() }
        val codigo = proceso.waitFor()
        require(codigo == 0) { "ffmpeg falló ($codigo) al convertir ${origen.fileName}: $salida" }
    }

    private fun calcularThumbHash(ffmpeg: String, origen: Path): String {
        // ImageIO no decodifica WebP de serie. Usar la misma imagen ya orientada
        // que se distribuye, con un límite de 100×100 para el ThumbHash real.
        val png = Files.createTempFile("campus-thumb-", ".png")
        try {
            val proceso = ProcessBuilder(
                ffmpeg, "-y", "-i", origen.toAbsolutePath().toString(),
                "-frames:v", "1", "-vf",
                "scale='max(1,round(iw*min(1,100/max(iw,ih))))':'max(1,round(ih*min(1,100/max(iw,ih))))'",
                "-threads", "1", png.toAbsolutePath().toString(),
            ).redirectErrorStream(true).start()
            val salida = proceso.inputStream.bufferedReader().use { it.readText() }
            require(proceso.waitFor() == 0) { "No se pudo generar ThumbHash: $salida" }
            val imagen = requireNotNull(ImageIO.read(png.toFile())) { "PNG de muestra inválido" }
            return ThumbHash.codificarRgba(imagenARgba(imagen), imagen.width, imagen.height)
        } finally {
            Files.deleteIfExists(png)
        }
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
                    urlFuente = InventarioLicenciasCampus.validarUrl(obj.campoObligatorio("url")),
                    fecha = obj.campoObligatorio("fecha"),
                    esPanoramica = if ("panoramica" in obj) {
                        val campo = obj["panoramica"] as? JsonPrimitive
                        require(campo != null && !campo.isString && campo.booleanOrNull != null) {
                            "panoramica debe ser booleano para $archivoNombre"
                        }
                        campo.booleanOrNull ?: false
                    } else false,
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
                if (cod != null) require(mapa.put(cod, p) == null) { "Carpetas duplicadas para $cod" }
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
                put("schema", 2)
                put("placeholder", "thumbhash")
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
    val texto = (elem as? JsonPrimitive)?.takeIf { it.isString }?.content.orEmpty().trim()
    return InventarioLicenciasCampus.validarCampo(clave, texto)
}
