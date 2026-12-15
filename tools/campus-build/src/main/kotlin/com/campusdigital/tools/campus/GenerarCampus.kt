package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.EdificioCampus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.file.Path
import java.nio.file.Files
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

private val jsonFormateado = Json { prettyPrint = true }

/**
 * Punto de entrada CLI de `:tools:campus-build` para migrar `Univalle/` a
 * `edificios.json` e `informe_campus.md` (plan 11.1 y 11.2).
 */
fun main(argumentos: Array<String>) {
    require(argumentos.size == 2) { "Uso: generarCampus <directorio Univalle> <directorio salida>" }
    val informe = generarCatalogoCampus(Path.of(argumentos[0]), Path.of(argumentos[1]))
    println(
        "Campus validado: ${informe.totalRegistros} registros " +
            "(JSON ${informe.existentesJson}/${informe.proyectadosJson}, " +
            "carpetas ${informe.existentesCarpetas}/${informe.proyectadosCarpetas}, " +
            "huecos=${informe.huecosNumeracion.joinToString(",")}).",
    )
}

internal fun generarCatalogoCampus(
    origenUnivalle: Path,
    destino: Path,
): InformeCampus {
    val leidas = LectorFuentesCampus.leer(origenUnivalle)
    val informe = AuditorDeCampus.auditar(leidas)
    val imgs = TuberiaImagenesCampus.procesar(origenUnivalle, leidas.edificios, destino.resolve("imagenes"))
    InventarioLicenciasCampus.escribir(imgs.atribuciones, destino.resolve("inventario_licencias.csv"))
    val db = destino.resolve("campus.db")
    GeneradorSqliteCampus.generar(leidas.edificios, imgs.fotos, db)
    val huella = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(db)))
    destino.resolve("campus.db.sha256").writeText("$huella\n")
    val documento =
        buildJsonObject {
            put("schema", 1)
            put("totalRegistros", leidas.edificios.size)
            put(
                "edificios",
                buildJsonArray {
                    leidas.edificios.forEach { add(it.aJsonObject()) }
                },
            )
        }
    destino.createDirectories()
    val textoJson = jsonFormateado.encodeToString(JsonObject.serializer(), documento)
    destino.resolve("edificios.json").writeText("$textoJson\n")
    destino.resolve("informe_campus.md").writeText(
        informe.aMarkdown() + "\n## Base precargada\n\n" +
            "- SQLite schema 2 / FTS4: ${leidas.edificios.size} edificios, ${imgs.fotos.size} fotos.\n" +
            "- Integridad SQLite, FTS y claves foráneas comprobadas.\n" +
            "- Base: ${Files.size(db)} bytes. SHA-256: `$huella`.\n" +
            "- Imágenes: ${imgs.bytesTotales} bytes.\n" +
            "- Atribuciones registradas: ${imgs.atribuciones.size}; consultar `inventario_licencias.csv`.\n" +
            "- La presencia de metadatos no acredita permiso: revisión documental pendiente.\n",
    )
    return informe
}

private fun EdificioCampus.aJsonObject(): JsonObject =
    buildJsonObject {
        put("codigo", codigo)
        put("zona", zona.clave)
        put("nombreZona", nombreZona)
        put("numero", numero)
        if (nomenclaturaPrevia != null) put("nomenclaturaPrevia", nomenclaturaPrevia)
        put("nombreCompleto", nombreCompleto)
        put("edificioPrincipal", edificioPrincipal)
        if (nombrePropio != null) put("nombrePropio", nombrePropio)
        put("estado", estado.clave)
        put("estadoSegunCarpetas", estadoSegunCarpetas.clave)
        put("dependencias", JsonArray(dependencias.map(::JsonPrimitive)))
        put("dependenciasLeyenda", JsonArray(dependenciasLeyenda.map(::JsonPrimitive)))
        put("descripcion", descripcion)
        put("categorias", JsonArray(categorias.map { JsonPrimitive(it.clave) }))
        ubicacion?.let { u ->
            put(
                "ubicacion",
                buildJsonObject {
                    put("latitud", u.latitud)
                    put("longitud", u.longitud)
                    put("precision", u.precision)
                    put("metodo", u.metodo)
                },
            )
        }
        put("fuentes", JsonArray(fuentes.map(::JsonPrimitive)))
    }
