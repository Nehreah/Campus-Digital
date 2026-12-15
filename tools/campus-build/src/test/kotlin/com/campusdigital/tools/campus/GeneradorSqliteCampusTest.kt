package com.campusdigital.tools.campus

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.Statement
import kotlin.io.path.exists

class GeneradorSqliteCampusTest {
    @Test
    fun `genera campus db con 131 edificios y busqueda fts sin tildes`(
        @TempDir salida: Path,
    ) {
        val univalle =
            requireNotNull(
                generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                    .map { it.resolve("Univalle") }
                    .firstOrNull { Files.isDirectory(it) },
            ) { "Se esperaba Univalle/ en el espacio de trabajo." }

        val informe = generarCatalogoCampus(univalle, salida)
        assertEquals(131, informe.totalRegistros)

        val db = salida.resolve("campus.db")
        assertTrue(db.exists())
        DriverManager.getConnection("jdbc:sqlite:${db.toAbsolutePath()}").use { conn ->
            conn.createStatement().use { st ->
                assertEquals(131, contarEdificios(st))
                assertTrue("A1" in buscarFts(st, "agora"))
                assertTrue("B13" in buscarFts(st, "sistemas"))
            }
        }
    }

    private fun contarEdificios(st: Statement): Int =
        st.executeQuery("SELECT COUNT(*) FROM edificios").use { rs ->
            assertTrue(rs.next())
            rs.getInt(1)
        }

    private fun buscarFts(
        st: Statement,
        termino: String,
    ): List<String> =
        st.executeQuery("SELECT codigo FROM edificios_fts WHERE contenido_norm MATCH '$termino'").use { rs ->
            val codigos = mutableListOf<String>()
            while (rs.next()) codigos += rs.getString(1)
            codigos
        }
}
