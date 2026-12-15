package com.campusdigital.core.database.campus

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.UbicacionCampus
import com.campusdigital.core.model.campus.ZonaCampus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * Abre la copia local de `assets/campus/campus.db` en solo lectura y ejecuta
 * búsquedas FTS4 sin conexión (plan 11.4 y 12.3).
 */
class LectorDeCampusSqlite(
    private val contexto: Context,
) {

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
            if (consulta.isNotBlank() && fts == null) return@withContext emptyList()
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

    /** Fotografías locales, en el orden estable del catálogo. No accede a la red. */
    suspend fun fotografiasPorCodigo(codigo: String): List<FotoCampus> = withContext(Dispatchers.IO) {
        val dbFile = asegurarCopiaLocal() ?: return@withContext emptyList()
        val sql = "SELECT codigo_edificio, miniatura, detalle, sha256_mini, sha256_detalle, " +
            "bytes_mini, bytes_detalle, thumb_hash, autor, licencia, fuente, url_fuente, fecha, es_panoramica " +
            "FROM fotos_campus WHERE codigo_edificio = ? ORDER BY id"
        SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery(sql, arrayOf(codigo)).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(FotoCampus(
                            codigoEdificio = c.getString(0), archivoMiniatura = c.getString(1),
                            archivoDetalle = c.getString(2), sha256Miniatura = c.getString(3),
                            sha256Detalle = c.getString(4), bytesMiniatura = c.getInt(5),
                            bytesDetalle = c.getInt(6), thumbHash = c.getString(7), autor = c.getString(8),
                            licencia = c.getString(9), fuente = c.getString(10), urlFuente = c.getString(11),
                            fecha = c.getString(12), esPanoramica = c.getInt(13) != 0,
                        ))
                    }
                }
            }
        }
    }

    private fun asegurarCopiaLocal(): File? = synchronized(BLOQUEO_COPIA) {
        val huella = try {
            contexto.assets.open("$RUTA_ASSET_DB.sha256").bufferedReader().use { it.readText().trim() }
        } catch (_: FileNotFoundException) {
            return@synchronized null
        }
        require(huella.matches(Regex("[a-f0-9]{64}"))) { "Huella de campus inválida." }
        val carpeta = File(contexto.noBackupFilesDir, "campus")
        check(carpeta.isDirectory || carpeta.mkdirs()) { "No se pudo crear el directorio del campus." }
        // El nombre versionado evita sustituir una base abierta por otra consulta.
        val destino = File(carpeta, "campus-$huella.db")
        if (destino.isFile) return@synchronized destino
        val temporal = File.createTempFile("campus-", ".tmp", carpeta)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            contexto.assets.open(RUTA_ASSET_DB).use { entrada ->
                temporal.outputStream().use { salida ->
                    java.security.DigestInputStream(entrada, digest).use { it.copyTo(salida) }
                }
            }
            val real = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            check(real == huella) { "El catálogo de campus no coincide con su huella." }
            Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.ATOMIC_MOVE)
            destino
        } finally {
            temporal.delete()
        }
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
        private val BLOQUEO_COPIA = Any()
        const val RUTA_ASSET_DB = "campus/campus.db"
    }
}
