package com.campusdigital.core.domain.objetos

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.*
import kotlinx.serialization.json.JsonObject

const val ARCHIVO_OBJETOS = "objetos_perdidos.json"
const val MAX_BYTES_OBJETOS = 256 * 1024
const val MAX_IMAGENES_OBJETOS = 40
const val MAX_BYTES_PAQUETE_OBJETOS = 13 * 1024 * 1024

enum class EstadoObjeto(val clave: String) {
    PERDIDO("perdido"), ENCONTRADO("encontrado"), ENTREGADO("entregado"),
}

data class ObjetoPerdido(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val lugar: String?,
    val fecha: String?,
    val estado: EstadoObjeto,
    val imagen: ImagenFeed?,
)

data class CatalogoObjetos(
    val version: Long,
    val kid: String,
    val generado: Long,
    val expira: Long,
    val objetos: List<ObjetoPerdido>,
) {
    val imagenes: List<ImagenFeed> get() = objetos.mapNotNull { it.imagen }.distinctBy { it.sha256 }
}

/** Contrato separado del feed; no permite contactos ni campos libres adicionales. */
object AnalizadorObjetos {
    fun analizar(bytes: ByteArray, ahora: Long, anterior: Long? = null): Resultado<CatalogoObjetos> {
        if (bytes.size !in 1..MAX_BYTES_OBJETOS) return falloFeed("objetos_tamano", "Tamaño de catálogo inválido.")
        return try {
            val raiz = parsearObjetoJson(bytes.decodeToString(throwOnInvalidSequence = true))
            raiz.exigirClavesPermitidas(setOf("schema", "tipo", "version", "kid", "generado", "expira", "objetos"))
            exigir(raiz.enteroObligatorio("schema") == 1 && raiz.textoObligatorio("tipo") == "objetos_perdidos", "esquema")
            val lista = raiz.listaEntradas("objetos")
            exigir(lista.size <= MAXIMO_ENTRADAS_FEED, "cantidad")
            val catalogo = CatalogoObjetos(
                raiz.largoObligatorio("version"), raiz.textoObligatorio("kid"),
                raiz.instanteObligatorio("generado"), raiz.instanteObligatorio("expira"),
                lista.map { leer(it as? JsonObject ?: invalido("registro")) },
            )
            // Reutiliza límites, IDs, fechas, metadatos WebP y detección básica de datos personales del feed.
            val equivalente = FeedFirmado(1, catalogo.version, catalogo.generado, catalogo.expira, catalogo.kid,
                catalogo.objetos.map { objeto ->
                    EntradaFeed(objeto.id, TipoEntradaFeed.NOTICIA, NivelEntradaFeed.INFORMATIVO,
                        objeto.titulo, objeto.descripcion, listOfNotNull(objeto.lugar, objeto.imagen?.alt,
                            objeto.imagen?.atribucion).joinToString("\n").ifBlank { null },
                        publicadoEpochSeg = catalogo.generado, imagen = objeto.imagen)
                })
            val validacion = ValidadorDeFeed.validar(equivalente, anterior, ahora)
            if (validacion is Resultado.Fallo) return validacion
            exigir(catalogo.imagenes.size <= MAX_IMAGENES_OBJETOS, "cantidad_imagenes")
            exigir(catalogo.objetos.mapNotNull { it.imagen }.groupBy { it.sha256 }.values.all { grupo ->
                grupo.all { it.archivo == grupo.first().archivo && it.bytes == grupo.first().bytes &&
                    it.ancho == grupo.first().ancho && it.alto == grupo.first().alto }
            }, "imagen_discrepante")
            Resultado.Exito(catalogo)
        } catch (e: FeedJsonInvalido) {
            falloFeed(e.codigo, e.message)
        } catch (_: CharacterCodingException) {
            falloFeed("objetos_utf8", "El catálogo no es UTF-8 válido.")
        }
    }

    private fun leer(obj: JsonObject): ObjetoPerdido {
        obj.exigirClavesPermitidas(setOf("id", "titulo", "descripcion", "lugar", "fecha", "estado", "imagen"))
        val lugar = obj.textoOpcional("lugar")
        val fecha = obj.textoOpcional("fecha")
        exigir(lugar != null || fecha != null, "referencia")
        exigir(lugar == null || (lugar.isNotBlank() && lugar.length <= 160), "lugar")
        exigir(fecha == null || (Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(fecha) &&
            InstanteUtcIso.aEpochSegundos("${fecha}T00:00:00Z") != null), "fecha")
        val estado = EstadoObjeto.entries.firstOrNull { it.clave == obj.textoObligatorio("estado") } ?: invalido("estado")
        val imagen = obj["imagen"]?.let { valor ->
            val img = valor as? JsonObject ?: invalido("imagen")
            img.exigirClavesPermitidas(setOf("archivo", "sha256", "bytes", "ancho", "alto", "alt", "atribucion"))
            ImagenFeed(img.textoObligatorio("archivo"), img.textoObligatorio("sha256"), img.enteroObligatorio("bytes"),
                img.enteroObligatorio("ancho"), img.enteroObligatorio("alto"), img.textoObligatorio("alt"),
                img.textoObligatorio("atribucion")).also {
                exigir(it.archivo == "img/${it.sha256}.webp" && it.alt.length <= 200 && it.atribucion.length <= 300, "imagen")
            }
        }
        return ObjetoPerdido(obj.textoObligatorio("id"), obj.textoObligatorio("titulo"),
            obj.textoObligatorio("descripcion"), lugar, fecha, estado, imagen)
    }

    private fun exigir(condicion: Boolean, campo: String) { if (!condicion) invalido(campo) }
    private fun invalido(campo: String): Nothing = throw FeedJsonInvalido("objetos_$campo", "Campo inválido: $campo.")
}

/** Comprueba contenedor RIFF/WebP y longitud declarada; no sustituye la decodificación de imagen. */
fun esWebPObjeto(bytes: ByteArray): Boolean {
    if (bytes.size < 20) return false
    fun marca(i: Int, texto: String) = texto.indices.all { bytes[i + it].toInt() == texto[it].code }
    val longitud = (0..3).sumOf { (bytes[4 + it].toLong() and 255L) shl (8 * it) }
    return marca(0, "RIFF") && marca(8, "WEBP") && longitud == bytes.size.toLong() - 8 &&
        (marca(12, "VP8 ") || marca(12, "VP8L") || marca(12, "VP8X"))
}
