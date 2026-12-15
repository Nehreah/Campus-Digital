package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.UbicacionCampus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText

/** Aplica correcciones editoriales sin alterar identidad, estados ni archivos fuente originales. */
internal object CorreccionesCatalogoCampus {
    private val campos =
        setOf(
            "nombreCompleto", "edificioPrincipal", "nombrePropio", "nomenclaturaPrevia",
            "descripcion", "dependencias", "dependenciasLeyenda", "categorias", "ubicacion", "fuentes",
        )
    private val url = Regex("https?://[^\\s]+", RegexOption.IGNORE_CASE)

    fun aplicar(origen: Path, edificios: List<EdificioCampus>): List<EdificioCampus> {
        val archivo = origen.resolve("_fuentes_datos/correcciones_catalogo.json")
        if (!archivo.exists()) return edificios
        require(archivo.isRegularFile()) { "Correcciones: se esperaba un archivo JSON." }
        val raiz = Json.parseToJsonElement(archivo.readText()) as? JsonObject
        require(raiz != null && raiz.keys == setOf("schema", "correcciones") && raiz["schema"] == JsonPrimitive(1)) {
            "Correcciones: schema 1 requerido."
        }
        val cambios = raiz["correcciones"] as? JsonObject ?: error("Correcciones: se esperaba un objeto.")
        val codigos = edificios.map { it.codigo }.toSet()
        require(cambios.keys.all { it in codigos }) { "Correcciones: código de edificio desconocido." }
        return edificios.map { edificio ->
            val valor = cambios[edificio.codigo] ?: return@map edificio
            val parche = valor as? JsonObject ?: error("Corrección inválida: ${edificio.codigo}")
            require(parche.isNotEmpty() && parche.keys.all { it in campos }) {
                "Correcciones: campo no permitido en ${edificio.codigo}."
            }
            aplicarCampos(edificio, parche)
        }
    }

    private fun aplicarCampos(e: EdificioCampus, p: JsonObject): EdificioCampus =
        e.copy(
            nombreCompleto = p["nombreCompleto"]?.let(::texto) ?: e.nombreCompleto,
            edificioPrincipal = p["edificioPrincipal"]?.let(::texto) ?: e.edificioPrincipal,
            nombrePropio = p.opcional("nombrePropio", e.nombrePropio),
            nomenclaturaPrevia = p.opcional("nomenclaturaPrevia", e.nomenclaturaPrevia),
            descripcion = p["descripcion"]?.let(::texto) ?: e.descripcion,
            dependencias = p["dependencias"]?.let(::lista) ?: e.dependencias,
            dependenciasLeyenda = p["dependenciasLeyenda"]?.let(::lista) ?: e.dependenciasLeyenda,
            categorias = p["categorias"]?.let(::categorias) ?: e.categorias,
            ubicacion = if (p.containsKey("ubicacion")) ubicacion(p.getValue("ubicacion")) else e.ubicacion,
            fuentes = p["fuentes"]?.let(::fuentes) ?: e.fuentes,
        )

    private fun texto(elemento: JsonElement): String {
        require(elemento is JsonPrimitive && elemento.isString && elemento.content.isNotBlank()) {
            "Correcciones: texto obligatorio."
        }
        return elemento.content
    }

    private fun JsonObject.opcional(clave: String, anterior: String?): String? =
        when (val valor = this[clave]) {
            null -> anterior
            JsonNull -> null
            else -> texto(valor)
        }

    private fun lista(elemento: JsonElement): List<String> {
        require(elemento is JsonArray) { "Correcciones: se esperaba una lista." }
        return elemento.map(::texto).also { valores ->
            require(valores.distinct().size == valores.size) { "Correcciones: valores duplicados." }
        }
    }

    private fun categorias(elemento: JsonElement): List<CategoriaCampus> =
        lista(elemento).also { require(it.isNotEmpty()) { "Correcciones: categorías vacías." } }.map { clave ->
            requireNotNull(CategoriaCampus.entries.firstOrNull { it.clave == clave }) { "Categoría desconocida: $clave" }
        }

    private fun fuentes(elemento: JsonElement): List<String> =
        lista(elemento).also { valores ->
            require(valores.all { url.matches(it) }) { "Correcciones: fuentes HTTP(S) requeridas." }
        }

    private fun ubicacion(elemento: JsonElement): UbicacionCampus? {
        if (elemento == JsonNull) return null
        require(elemento is JsonObject && elemento.keys == setOf("latitud", "longitud", "precision", "metodo")) {
            "Correcciones: ubicación inválida."
        }
        val lat = coordenada(elemento.getValue("latitud"))
        val lon = coordenada(elemento.getValue("longitud"))
        require(lat in 3.35..3.41 && lon in -76.56..-76.50) { "Correcciones: ubicación fuera de Meléndez." }
        return UbicacionCampus(lat, lon, metadato(elemento.getValue("precision")), metadato(elemento.getValue("metodo")))
    }

    private fun coordenada(elemento: JsonElement): Double {
        require(elemento is JsonPrimitive && !elemento.isString) { "Correcciones: coordenada numérica requerida." }
        return requireNotNull(elemento.doubleOrNull) { "Correcciones: coordenada inválida." }
    }

    private fun metadato(elemento: JsonElement): String {
        require(elemento is JsonPrimitive && elemento.isString) { "Correcciones: metadato de ubicación inválido." }
        return elemento.content
    }
}
