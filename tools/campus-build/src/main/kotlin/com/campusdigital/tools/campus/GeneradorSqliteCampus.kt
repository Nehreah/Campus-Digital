package com.campusdigital.tools.campus

import com.campusdigital.core.common.texto.NormalizadorDeBusqueda
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Types

/**
 * Genera de forma determinista la base SQLite precargada `campus.db` con
 * índice FTS4 normalizado sin tildes (plan 4.2, 11.4 y 12.3).
 */
internal object GeneradorSqliteCampus {
    fun generar(
        edificios: List<EdificioCampus>,
        fotos: List<FotoCampus>,
        archivoDb: Path,
    ) {
        val destino = archivoDb.toAbsolutePath()
        Files.createDirectories(destino.parent)
        require(edificios.isNotEmpty()) { "El catálogo de campus está vacío." }
        val porCodigo = edificios.associateBy { it.codigo }
        require(porCodigo.size == edificios.size) { "Códigos de edificio duplicados." }
        for (foto in fotos) {
            val edificio = requireNotNull(porCodigo[foto.codigoEdificio]) { "Foto huérfana: ${foto.codigoEdificio}" }
            require(edificio.estado == EstadoEdificio.EXISTENTE && edificio.estadoSegunCarpetas == EstadoEdificio.EXISTENTE) {
                "Foto de edificio proyectado: ${foto.codigoEdificio}"
            }
        }
        val temporal = Files.createTempFile(destino.parent, "campus-", ".db")
        try {
            DriverManager.getConnection("jdbc:sqlite:$temporal").use { conn ->
                conn.createStatement().use { st ->
                    st.execute("PRAGMA journal_mode = DELETE")
                    st.execute("PRAGMA foreign_keys = ON")
                }
                conn.autoCommit = false
                crearEsquema(conn)
                insertarEdificios(conn, edificios.sortedBy { it.codigo })
                insertarFotos(conn, fotos.sortedWith(compareBy({ it.codigoEdificio }, { it.archivoMiniatura })))
                verificar(conn, edificios.size, fotos.size)
                conn.commit()
            }
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporal)
        }
    }

    private fun verificar(conn: Connection, edificios: Int, fotos: Int) {
        conn.createStatement().use { st ->
            for ((tabla, esperado) in listOf("edificios" to edificios, "edificios_fts" to edificios, "fotos_campus" to fotos)) {
                st.executeQuery("SELECT COUNT(*) FROM $tabla").use { rs ->
                    check(rs.next() && rs.getInt(1) == esperado) { "Conteo incorrecto: $tabla" }
                }
            }
            st.executeQuery("PRAGMA foreign_key_check").use { rs -> check(!rs.next()) { "Referencias huérfanas" } }
            st.execute("INSERT INTO edificios_fts(edificios_fts) VALUES ('integrity-check')")
            st.executeQuery("PRAGMA integrity_check").use { rs ->
                check(rs.next() && rs.getString(1) == "ok" && !rs.next()) { "SQLite no supera integrity_check" }
            }
        }
    }

    private fun crearEsquema(conn: Connection) {
        conn.createStatement().use { st ->
            st.execute("PRAGMA user_version = 2")
            st.execute(
                """
                CREATE TABLE edificios (
                    codigo TEXT PRIMARY KEY,
                    zona TEXT NOT NULL,
                    nombre_zona TEXT NOT NULL,
                    numero INTEGER NOT NULL,
                    nomenclatura_previa TEXT,
                    nombre_completo TEXT NOT NULL,
                    edificio_principal TEXT NOT NULL,
                    nombre_propio TEXT,
                    estado TEXT NOT NULL,
                    estado_carpetas TEXT NOT NULL,
                    categorias TEXT NOT NULL,
                    dependencias TEXT NOT NULL,
                    dependencias_leyenda TEXT NOT NULL,
                    descripcion TEXT NOT NULL,
                    latitud REAL,
                    longitud REAL,
                    precision_geo TEXT,
                    metodo_geo TEXT,
                    fuentes TEXT NOT NULL
                )
                """.trimIndent(),
            )
            st.execute(
                """
                CREATE TABLE fotos_campus (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    codigo_edificio TEXT NOT NULL REFERENCES edificios(codigo),
                    miniatura TEXT NOT NULL UNIQUE,
                    detalle TEXT NOT NULL UNIQUE,
                    sha256_mini TEXT NOT NULL,
                    sha256_detalle TEXT NOT NULL,
                    bytes_mini INTEGER NOT NULL,
                    bytes_detalle INTEGER NOT NULL,
                    thumb_hash TEXT NOT NULL,
                    autor TEXT NOT NULL,
                    licencia TEXT NOT NULL,
                    fuente TEXT NOT NULL,
                    url_fuente TEXT NOT NULL,
                    fecha TEXT NOT NULL,
                    es_panoramica INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            st.execute(
                """
                CREATE VIRTUAL TABLE edificios_fts USING fts4(
                    codigo,
                    contenido_norm,
                    tokenize=unicode61
                )
                """.trimIndent(),
            )
            st.execute("CREATE INDEX idx_edificios_filtro ON edificios(zona, estado, numero)")
            st.execute("CREATE INDEX idx_fotos_edificio ON fotos_campus(codigo_edificio)")
        }
    }

    private fun insertarEdificios(
        conn: Connection,
        edificios: List<EdificioCampus>,
    ) {
        val sqlEd =
            """
            INSERT INTO edificios (
                codigo, zona, nombre_zona, numero, nomenclatura_previa, nombre_completo,
                edificio_principal, nombre_propio, estado, estado_carpetas, categorias,
                dependencias, dependencias_leyenda, descripcion, latitud, longitud,
                precision_geo, metodo_geo, fuentes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        val sqlFts = "INSERT INTO edificios_fts (codigo, contenido_norm) VALUES (?, ?)"

        conn.prepareStatement(sqlEd).use { psEd ->
            conn.prepareStatement(sqlFts).use { psFts ->
                for (e in edificios) {
                    vincularEdificio(psEd, e)
                    psEd.addBatch()
                    psFts.setString(1, e.codigo)
                    psFts.setString(2, textoBuscable(e))
                    psFts.addBatch()
                }
                psEd.executeBatch()
                psFts.executeBatch()
            }
        }
    }

    private fun vincularEdificio(
        psEd: java.sql.PreparedStatement,
        e: EdificioCampus,
    ) {
        psEd.setString(1, e.codigo)
        psEd.setString(2, e.zona.clave)
        psEd.setString(3, e.nombreZona)
        psEd.setInt(4, e.numero)
        psEd.setStringOrNull(5, e.nomenclaturaPrevia)
        psEd.setString(6, e.nombreCompleto)
        psEd.setString(7, e.edificioPrincipal)
        psEd.setStringOrNull(8, e.nombrePropio)
        psEd.setString(9, e.estado.clave)
        psEd.setString(10, e.estadoSegunCarpetas.clave)
        psEd.setString(11, e.categorias.joinToString(",") { it.clave })
        psEd.setString(12, e.dependencias.joinToString("\n"))
        psEd.setString(13, e.dependenciasLeyenda.joinToString("\n"))
        psEd.setString(14, e.descripcion)
        val ubi = e.ubicacion
        if (ubi != null) {
            psEd.setDouble(15, ubi.latitud)
            psEd.setDouble(16, ubi.longitud)
            psEd.setString(17, ubi.precision)
            psEd.setString(18, ubi.metodo)
        } else {
            psEd.setNull(15, Types.REAL)
            psEd.setNull(16, Types.REAL)
            psEd.setNull(17, Types.VARCHAR)
            psEd.setNull(18, Types.VARCHAR)
        }
        psEd.setString(19, e.fuentes.joinToString("\n"))
    }

    private fun insertarFotos(
        conn: Connection,
        fotos: List<FotoCampus>,
    ) {
        val sql =
            """
            INSERT INTO fotos_campus (
                codigo_edificio, miniatura, detalle, sha256_mini, sha256_detalle,
                bytes_mini, bytes_detalle, thumb_hash, autor, licencia, fuente,
                url_fuente, fecha, es_panoramica
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent()
        conn.prepareStatement(sql).use { ps ->
            for (f in fotos) {
                ps.setString(1, f.codigoEdificio)
                ps.setString(2, f.archivoMiniatura)
                ps.setString(3, f.archivoDetalle)
                ps.setString(4, f.sha256Miniatura)
                ps.setString(5, f.sha256Detalle)
                ps.setInt(6, f.bytesMiniatura)
                ps.setInt(7, f.bytesDetalle)
                ps.setString(8, f.thumbHash)
                ps.setString(9, f.autor)
                ps.setString(10, f.licencia)
                ps.setString(11, f.fuente)
                ps.setString(12, f.urlFuente)
                ps.setString(13, f.fecha)
                ps.setInt(14, if (f.esPanoramica) 1 else 0)
                ps.addBatch()
            }
            ps.executeBatch()
        }
    }

    private fun textoBuscable(e: EdificioCampus): String {
        val partes =
            listOfNotNull(
                e.codigo,
                e.nomenclaturaPrevia,
                e.nombreCompleto,
                e.edificioPrincipal,
                e.nombrePropio,
                e.nombreZona,
                e.dependencias.joinToString(" "),
                e.dependenciasLeyenda.joinToString(" "),
                e.descripcion,
                e.categorias.joinToString(" ") { it.etiqueta },
            )
        return NormalizadorDeBusqueda.normalizar(partes.joinToString(" "))
    }
}

private fun java.sql.PreparedStatement.setStringOrNull(
    indice: Int,
    valor: String?,
) {
    if (valor == null) setNull(indice, Types.VARCHAR) else setString(indice, valor)
}
