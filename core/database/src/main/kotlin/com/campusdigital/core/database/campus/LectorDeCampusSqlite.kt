package com.campusdigital.core.database.campus

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.campusdigital.core.common.texto.NormalizadorDeBusqueda
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.UbicacionCampus
import com.campusdigital.core.model.campus.ZonaCampus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Construye consultas SQL y filtros sobre el esquema precargado `campus.db`
 * (`edificios` + `edificios_fts`, plan 11.4 y 12.3).
 */
object ConsultasCampusSql {
    private val SEPARADOR_ESPACIOS = Regex("\\s+")

    /**
     * Convierte una búsqueda de usuario (posiblemente con tildes o signos) en
     * expresión segura `FTS4 MATCH` con prefijos (`agora*`, `sistemas*`).
     */
    fun expresionFts(consulta: String): String? {
        val normalizada = NormalizadorDeBusqueda.normalizar(consulta)
        if (normalizada.isBlank()) return null
        val terminos = normalizada.split(SEPARADOR_ESPACIOS).filter { it.isNotBlank() }
        if (terminos.isEmpty()) return null
        return terminos.joinToString(" AND ") { "$it*" }
    }

    fun sqlConsulta(
        tieneFts: Boolean,
        zona: ZonaCampus?,
        estado: EstadoEdificio?,
        categoria: CategoriaCampus?,
        ocultarProyectados: Boolean,
    ): Pair<String, List<String>> {
        val selects =
            "SELECT e.codigo, e.zona, e.nombre_zona, e.numero, e.nomenclatura_previa, " +
                "e.nombre_completo, e.edificio_principal, e.nombre_propio, e.estado, " +
                "e.estado_carpetas, e.categorias, e.dependencias, e.dependencias_leyenda, " +
                "e.descripcion, e.latitud, e.longitud, e.precision_geo, e.metodo_geo, e.fuentes " +
                "FROM edificios e"
        val condiciones = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (tieneFts) {
            condiciones += "e.codigo IN (SELECT codigo FROM edificios_fts WHERE contenido_norm MATCH ?)"
        }
        if (zona != null) {
            condiciones += "e.zona = ?"
            args += zona.clave
        }
        val estadoEfectivo = if (ocultarProyectados) EstadoEdificio.EXISTENTE else estado
        if (estadoEfectivo != null) {
            condiciones += "e.estado = ?"
            args += estadoEfectivo.clave
        }
        if (categoria != null) {
            condiciones += "(',' || e.categorias || ',') LIKE ?"
            args += "%,${categoria.clave},%"
        }
        val where = if (condiciones.isEmpty()) "" else " WHERE ${condiciones.joinToString(" AND ")}"
        return "$selects$where ORDER BY e.zona, e.numero, e.codigo" to args
    }
}

/**
 * Abre la copia local de `assets/campus/campus.db` en solo lectura y ejecuta
 * búsquedas FTS4 sin conexión (plan 11.4 y 12.3).
 */
class LectorDeCampusSqlite(
    private val contexto: Context,
) {
    private val archivoLocal: File get() = File(contexto.noBackupFilesDir, "campus/campus.db")

    suspend fun buscar(
        consulta: String = "",
        zona: ZonaCampus? = null,
        estado: EstadoEdificio? = null,
        categoria: CategoriaCampus? = null,
        ocultarProyectados: Boolean = false,
    ): List<EdificioCampus> =
        withContext(Dispatchers.IO) {
            val dbFile = asegurarCopiaLocal() ?: return@withContext emptyList()
            val fts = ConsultasCampusSql.expresionFts(consulta)
            val (sql, filtroArgs) =
                ConsultasCampusSql.sqlConsulta(
                    tieneFts = fts != null,
                    zona = zona,
                    estado = estado,
                    categoria = categoria,
                    ocultarProyectados = ocultarProyectados,
                )
            val args = if (fts != null) (listOf(fts) + filtroArgs).toTypedArray() else filtroArgs.toTypedArray()
            SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                db.rawQuery(sql, args).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(leerFila(cursor))
                    }
                }
            }
        }

    suspend fun obtenerPorCodigo(codigo: String): EdificioCampus? =
        withContext(Dispatchers.IO) {
            val dbFile = asegurarCopiaLocal() ?: return@withContext null
            val sql =
                "SELECT codigo, zona, nombre_zona, numero, nomenclatura_previa, nombre_completo, " +
                    "edificio_principal, nombre_propio, estado, estado_carpetas, categorias, " +
                    "dependencias, dependencias_leyenda, descripcion, latitud, longitud, " +
                    "precision_geo, metodo_geo, fuentes FROM edificios WHERE codigo = ? LIMIT 1"
            SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val cursor = db.rawQuery(sql, arrayOf(codigo.trim().uppercase()))
                cursor.use { if (it.moveToFirst()) leerFila(it) else null }
            }
        }

    private fun asegurarCopiaLocal(): File? {
        val destino = archivoLocal
        val carpeta = destino.parentFile ?: return null
        carpeta.mkdirs()
        val temporal = File(carpeta, "campus.db.tmp")
        val copiado =
            runCatching {
                contexto.assets.open(RUTA_ASSET_DB).use { entrada ->
                    temporal.outputStream().use { salida -> entrada.copyTo(salida) }
                }
                true
            }.getOrDefault(false)
        if (!copiado) {
            temporal.delete()
            return destino.takeIf(File::isFile)
        }
        if (!destino.exists() || destino.length() != temporal.length()) {
            if (!temporal.renameTo(destino)) {
                temporal.copyTo(destino, overwrite = true)
                temporal.delete()
            }
        } else {
            temporal.delete()
        }
        return destino
    }

    private fun leerFila(c: Cursor): EdificioCampus {
        val zona = ZonaCampus.desdeClave(c.getString(1)) ?: ZonaCampus.E
        val clavesCategorias = c.getString(10).split(",")
        val categorias =
            clavesCategorias.mapNotNull { clave ->
                CategoriaCampus.entries.firstOrNull { it.clave == clave }
            }
        val lat = if (c.isNull(14)) null else c.getDouble(14)
        val lon = if (c.isNull(15)) null else c.getDouble(15)
        val ubicacion =
            if (lat != null && lon != null) {
                UbicacionCampus(
                    latitud = lat,
                    longitud = lon,
                    precision = c.getString(16).orEmpty(),
                    metodo = c.getString(17).orEmpty(),
                )
            } else {
                null
            }
        return EdificioCampus(
            codigo = c.getString(0),
            zona = zona,
            nombreZona = c.getString(2),
            numero = c.getInt(3),
            nomenclaturaPrevia = c.getString(4),
            nombreCompleto = c.getString(5),
            edificioPrincipal = c.getString(6),
            nombrePropio = c.getString(7),
            estado = EstadoEdificio.desdeTexto(c.getString(8)),
            estadoSegunCarpetas = EstadoEdificio.desdeTexto(c.getString(9)),
            dependencias = dividirLineas(c.getString(11)),
            dependenciasLeyenda = dividirLineas(c.getString(12)),
            descripcion = c.getString(13),
            categorias = categorias,
            ubicacion = ubicacion,
            fuentes = dividirLineas(c.getString(18)),
        )
    }

    private fun dividirLineas(texto: String?): List<String> =
        texto.orEmpty().split("\n").mapNotNull { it.trim().ifBlank { null } }

    private companion object {
        const val RUTA_ASSET_DB = "campus/campus.db"
    }
}
