package com.campusdigital.core.database.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.ZonaCampus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.sql.DriverManager

class ConsultaCampusSqliteTest {
    @Test
    fun `fts trata signos y operadores como texto literal`() {
        assertEquals("\"agora*\" AND \"sistemas*\"", ConsultasCampusSql.expresionFts("A\u0301gora, SÍSTEMAS!"))
        assertEquals("\"or*\" AND \"near*\"", ConsultasCampusSql.expresionFts("OR NEAR OR"))
        assertEquals(null, ConsultasCampusSql.expresionFts("***\""))
    }

    @Test
    fun `construye fts sin tildes y ejecuta filtros de zona estado y categoria`(
        @TempDir temp: Path,
    ) {
        val dbFile = temp.resolve("prueba_campus.db")
        DriverManager.getConnection("jdbc:sqlite:${dbFile.toAbsolutePath()}").use { conn ->
            conn.createStatement().use { st ->
                st.execute(
                    """
                    CREATE TABLE edificios (
                        codigo TEXT PRIMARY KEY, zona TEXT, nombre_zona TEXT, numero INTEGER,
                        nomenclatura_previa TEXT, nombre_completo TEXT, edificio_principal TEXT,
                        nombre_propio TEXT, estado TEXT, estado_carpetas TEXT, categorias TEXT,
                        dependencias TEXT, dependencias_leyenda TEXT, descripcion TEXT,
                        latitud REAL, longitud REAL, precision_geo TEXT, metodo_geo TEXT, fuentes TEXT
                    )
                    """.trimIndent(),
                )
                st.execute("CREATE VIRTUAL TABLE edificios_fts USING fts4(codigo, contenido_norm)")
                st.execute(
                    "INSERT INTO edificios VALUES ('A1','A','Cultural',1,'305','Edificio el Ágora'," +
                        "'Edificio el Ágora','Ágora','Existente','Existente','arte_cultura,servicios'," +
                        "'','','Encuentro',3.37,-76.53,'50 m','Plano','')",
                )
                st.execute("INSERT INTO edificios_fts VALUES ('A1','a1 305 edificio el agora cultural')")
                st.execute(
                    "INSERT INTO edificios VALUES ('A3','A','Cultural',3,NULL,'Museo Proyectado'," +
                        "'Museo','','Proyectado','Proyectado','arte_cultura','','','Proyecto',NULL,NULL,'','','')",
                )
                st.execute("INSERT INTO edificios_fts VALUES ('A3','a3 museo proyectado')")
            }

            val fts = requireNotNull(ConsultasCampusSql.expresionFts("Ágora"))
            assertEquals("\"agora*\"", fts)
            val (sql, filtros) =
                ConsultasCampusSql.sqlConsulta(
                    tieneFts = true,
                    zona = ZonaCampus.A,
                    estado = null,
                    categoria = CategoriaCampus.ARTE_Y_CULTURA,
                    ocultarProyectados = true,
                )
            conn.prepareStatement(sql).use { ps ->
                val params = listOf(fts) + filtros
                params.forEachIndexed { idx, v -> ps.setString(idx + 1, v) }
                ps.executeQuery().use { rs ->
                    assertTrue(rs.next())
                    assertEquals("A1", rs.getString(1))
                    assertEquals(false, rs.next())
                }
            }
        }
    }
}
