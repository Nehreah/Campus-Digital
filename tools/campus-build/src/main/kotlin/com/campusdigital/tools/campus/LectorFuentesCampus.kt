package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.UbicacionCampus
import com.campusdigital.core.model.campus.ZonaCampus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText

/** Ficha extraída de `<codigo> - .../info.txt` junto con el estado de su carpeta. */
internal data class FichaCarpetaCampus(
    val codigo: String,
    val estadoCarpeta: EstadoEdificio,
    val descripcion: String,
    val fuentes: List<String>,
)

/** Resultado crudo de leer JSON, CSV e `info.txt` cruzados por `codigo` (plan 11.1). */
internal data class FuentesCampusLeidas(
    val edificios: List<EdificioCampus>,
    val codigosJson: Set<String>,
    val codigosCsv: Set<String>,
    val codigosCarpetas: Set<String>,
)

/**
 * Migra los 131 registros del paquete `Univalle/` (`datos_edificios.json`,
 * `indice_edificios.csv` y carpetas con `info.txt`) usando únicamente `codigo`
 * como identificador canónico.
 */
internal object LectorFuentesCampus {
    private val PATRON_CARPETA = Regex("^([A-E]\\d{1,3})\\s*-.*\\[(EXISTENTE|PROYECTADO)]$")
    private val PATRON_DESC =
        Regex(
            "^#Descripción[ \\t]*\\n([\\s\\S]*?)(?=\\n#|\\n\\nDATOS DEL REGISTRO|\\z)",
            setOf(RegexOption.MULTILINE),
        )
    private val PATRON_URL = Regex("https?://[^)\\s>\"']+")

    fun leer(origenUnivalle: Path): FuentesCampusLeidas {
        val archivoJson = origenUnivalle.resolve("_fuentes_datos/datos_edificios.json")
        val archivoCsv = origenUnivalle.resolve("_fuentes_datos/indice_edificios.csv")
        require(archivoJson.isRegularFile() && archivoCsv.isRegularFile()) {
            "Faltan datos_edificios.json o indice_edificios.csv en ${origenUnivalle.toAbsolutePath()}."
        }
        val fichas = leerCarpetas(origenUnivalle)
        val codigosCsv = leerCodigosCsv(archivoCsv)
        val arreglo = Json.parseToJsonElement(archivoJson.readText()) as? JsonArray
        require(arreglo != null && arreglo.isNotEmpty()) { "datos_edificios.json debe ser una lista no vacía." }

        val edificios = mutableListOf<EdificioCampus>()
        val codigosJson = linkedSetOf<String>()
        for (elemento in arreglo) {
            val obj = elemento as? JsonObject ?: error("Cada registro de datos_edificios.json debe ser un objeto.")
            val codigo = obj.textoObligatorio("codigo")
            require(codigosJson.add(codigo)) { "Código duplicado en datos_edificios.json: $codigo" }
            val ficha = fichas[codigo]
            edificios += construirEdificio(obj, codigo, ficha)
        }
        val ordenados = edificios.sortedWith(compareBy({ it.zona.clave }, { it.numero }, { it.codigo }))
        return FuentesCampusLeidas(
            edificios = CorreccionesCatalogoCampus.aplicar(origenUnivalle, ordenados),
            codigosJson = codigosJson,
            codigosCsv = codigosCsv,
            codigosCarpetas = fichas.keys,
        )
    }

    private fun leerCarpetas(origen: Path): Map<String, FichaCarpetaCampus> {
        val mapa = linkedMapOf<String, FichaCarpetaCampus>()
        val carpetas = Files.list(origen).use { it.toList() }.sortedBy { it.name }
        for (carpeta in carpetas) {
            leerUnaCarpeta(carpeta)?.let { ficha -> mapa[ficha.codigo] = ficha }
        }
        return mapa
    }

    private fun leerUnaCarpeta(carpeta: Path): FichaCarpetaCampus? {
        if (!carpeta.isDirectory()) return null
        val coincidencia = PATRON_CARPETA.matchEntire(carpeta.name) ?: return null
        val codigo = coincidencia.groupValues[1]
        val estadoCarpeta = EstadoEdificio.desdeTexto(coincidencia.groupValues[2])
        val archivoInfo = carpeta.resolve("info.txt")
        require(archivoInfo.isRegularFile()) { "Falta info.txt en ${carpeta.name}" }
        val texto = archivoInfo.readText().replace("\r\n", "\n")
        val hallazgo = PATRON_DESC.find(texto)
        val cruda = if (hallazgo != null) hallazgo.groupValues[1] else ""
        val desc = cruda.trim()
        val enlaces = PATRON_URL.findAll(texto).map { it.value }
        val fuentes = enlaces.distinct().toList()
        return FichaCarpetaCampus(codigo, estadoCarpeta, desc, fuentes)
    }

    private fun leerCodigosCsv(archivoCsv: Path): Set<String> {
        val contenidoCsv = archivoCsv.readText().removePrefix("\uFEFF")
        val lineas = contenidoCsv.lines().filter { it.isNotBlank() }
        require(lineas.size >= 2) { "indice_edificios.csv no tiene filas de datos." }
        val encabezado = dividirCsv(lineas.first())
        val indiceCodigo = encabezado.indexOf("codigo")
        require(indiceCodigo >= 0) { "Falta la columna 'codigo' en indice_edificios.csv." }
        return lineas
            .drop(1)
            .mapNotNull { fila ->
                dividirCsv(fila).getOrNull(indiceCodigo)?.trim()?.ifBlank { null }
            }.toSet()
    }

    private fun dividirCsv(linea: String): List<String> {
        val campos = mutableListOf<String>()
        val actual = StringBuilder()
        var enComillas = false
        for (c in linea) {
            when {
                c == '"' -> enComillas = !enComillas
                c == ',' && !enComillas -> {
                    campos += actual.toString()
                    actual.clear()
                }
                else -> actual.append(c)
            }
        }
        campos += actual.toString()
        return campos
    }

    private fun construirEdificio(
        obj: JsonObject,
        codigo: String,
        ficha: FichaCarpetaCampus?,
    ): EdificioCampus {
        val zonaClave = obj.textoObligatorio("zona")
        val zona = requireNotNull(ZonaCampus.desdeClave(zonaClave)) { "Zona desconocida en $codigo: $zonaClave" }
        val estado = EstadoEdificio.desdeTexto(obj.textoObligatorio("estado"))
        val nombreCompleto = obj.textoObligatorio("nombre_completo")
        val dependencias = dividirLista(obj.textoOpcional("dependencias_adicionales"))
        val leyenda = dividirLista(obj.textoOpcional("dependencias_leyenda"))
        val ubicacion = leerUbicacion(obj, codigo)
        val descripcion = ficha?.descripcion?.ifBlank { null } ?: "Espacio registrado como $nombreCompleto."
        return EdificioCampus(
            codigo = codigo,
            zona = zona,
            nombreZona = obj.textoObligatorio("nombre_zona"),
            numero = obj.enteroObligatorio("numero"),
            nomenclaturaPrevia = obj.textoOpcional("nomenclatura_previa")?.takeUnless { it == "—" },
            nombreCompleto = nombreCompleto,
            edificioPrincipal = obj.textoObligatorio("edificio_principal"),
            nombrePropio = obj.textoOpcional("nombre_propio"),
            estado = estado,
            estadoSegunCarpetas = ficha?.estadoCarpeta ?: estado,
            dependencias = dependencias,
            dependenciasLeyenda = leyenda,
            descripcion = descripcion,
            categorias = derivarCategorias(zona, nombreCompleto, dependencias),
            ubicacion = ubicacion,
            fuentes = ficha?.fuentes.orEmpty(),
        )
    }

    private fun leerUbicacion(
        obj: JsonObject,
        codigo: String,
    ): UbicacionCampus? {
        val lat = obj.dobleOpcional("latitud")
        val lon = obj.dobleOpcional("longitud")
        if (lat == null || lon == null) return null
        require(lat in 3.35..3.41 && lon in -76.56..-76.50) {
            "Coordenadas fuera del rango del Campus Meléndez para $codigo: ($lat, $lon)"
        }
        return UbicacionCampus(
            latitud = lat,
            longitud = lon,
            precision = obj.textoOpcional("precision").orEmpty(),
            metodo = obj.textoOpcional("ubicacion_metodo").orEmpty(),
        )
    }

    private fun dividirLista(texto: String?): List<String> =
        texto.orEmpty().split(";").mapNotNull { it.trim().ifBlank { null } }

    private fun derivarCategorias(
        zona: ZonaCampus,
        nombreCompleto: String,
        dependencias: List<String>,
    ): List<CategoriaCampus> {
        val texto = (listOf(nombreCompleto) + dependencias).joinToString(" ").lowercase()
        val salida = linkedSetOf<CategoriaCampus>()
        if (zona == ZonaCampus.C || PALABRAS_DEPORTE.any { texto.contains(it) }) {
            salida += CategoriaCampus.DEPORTE
        }
        if (zona == ZonaCampus.A || PALABRAS_ARTE.any { texto.contains(it) }) {
            salida += CategoriaCampus.ARTE_Y_CULTURA
        }
        if (PALABRAS_SALUD.any { texto.contains(it) }) {
            salida += CategoriaCampus.SALUD
        }
        if (PALABRAS_INVESTIGACION.any { texto.contains(it) }) {
            salida += CategoriaCampus.INVESTIGACION
        }
        if (zona == ZonaCampus.D || PALABRAS_ACADEMICO.any { texto.contains(it) }) {
            salida += CategoriaCampus.ACADEMICO
        }
        if (salida.isEmpty() || zona == ZonaCampus.E || PALABRAS_SERVICIOS.any { texto.contains(it) }) {
            salida += CategoriaCampus.SERVICIOS
        }
        return salida.toList()
    }

    private val PALABRAS_DEPORTE = listOf("deport", "cancha", "coliseo", "piscina", "gimnasio", "c.d.u", "dojo")
    private val PALABRAS_ARTE = listOf("cultura", "música", "museo", "teatro", "galería", "artes", "ágora")
    private val PALABRAS_SALUD = listOf("salud", "médico", "clínic", "odontolog", "psicol")
    private val PALABRAS_INVESTIGACION =
        listOf("laboratorio", "investigaci", "herbario", "estación experimental", "ingeominas", "tecnológico")
    private val PALABRAS_ACADEMICO = listOf("facultad", "escuela", "aulas", "biblioteca", "docencia")
    private val PALABRAS_SERVICIOS =
        listOf("cafeter", "bienestar", "administr", "rector", "porter", "parque", "lago")
}

private fun JsonObject.textoOpcional(clave: String): String? {
    val elem = get(clave) ?: return null
    if (elem is JsonNull) return null
    val prim = elem as? JsonPrimitive ?: return null
    return prim.content.trim().takeIf { it.isNotEmpty() }
}

private fun JsonObject.textoObligatorio(clave: String): String =
    requireNotNull(textoOpcional(clave)) { "Falta el campo obligatorio '$clave'." }

private fun JsonObject.enteroObligatorio(clave: String): Int =
    (get(clave) as? JsonPrimitive)?.intOrNull ?: error("El campo '$clave' debe ser entero.")

private fun JsonObject.dobleOpcional(clave: String): Double? {
    val elem = get(clave) ?: return null
    if (elem is JsonNull) return null
    return (elem as? JsonPrimitive)?.doubleOrNull
}
