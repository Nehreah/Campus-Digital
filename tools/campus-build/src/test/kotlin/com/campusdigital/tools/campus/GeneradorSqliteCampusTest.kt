package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ZonaCampus
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.SQLException
import java.sql.Statement

class GeneradorSqliteCampusTest {
    @Test
    fun `catalogo sintetico determinista con FTS y fotos relacionadas`(@TempDir salida: Path) {
        val a = edificio("A1", "Ágora")
        val b = edificio("A2", "Museo", EstadoEdificio.PROYECTADO).copy(nomenclaturaPrevia = null)
        val fotos = listOf(foto("A1", 2), foto("A1", 1))
        val db = salida.resolve("campus.db")
        val otra = salida.resolve("otra.db")
        GeneradorSqliteCampus.generar(listOf(a, b), fotos, db)
        GeneradorSqliteCampus.generar(listOf(b, a), fotos.reversed(), otra)
        assertArrayEquals(Files.readAllBytes(db), Files.readAllBytes(otra))
        DriverManager.getConnection("jdbc:sqlite:$db").use { conn ->
            conn.createStatement().use { st ->
                assertEquals(2, contar(st, "edificios"))
                assertEquals(2, contar(st, "edificios_fts"))
                assertEquals(2, contar(st, "fotos_campus"))
                assertEquals(listOf("A1"), buscarFts(st, "agor*"))
                assertEquals(listOf("A1"), buscarFts(st, "305"))
                assertEquals(listOf("A2"), buscarFts(st, "museo"))
                st.executeQuery("PRAGMA user_version").use { rs ->
                    assertTrue(rs.next())
                    assertEquals(2, rs.getInt(1))
                }
                st.execute("PRAGMA foreign_keys=ON")
                assertThrows(SQLException::class.java) { st.execute("DELETE FROM edificios WHERE codigo='A1'") }
            }
        }
    }

    @Test
    fun `un fallo conserva el catalogo anterior`(@TempDir salida: Path) {
        val db = salida.resolve("campus.db")
        val a = edificio("A1", "Ágora")
        GeneradorSqliteCampus.generar(listOf(a), emptyList(), db)
        val anterior = Files.readAllBytes(db)
        assertThrows(IllegalArgumentException::class.java) {
            GeneradorSqliteCampus.generar(listOf(a), listOf(foto("B1", 1)), db)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GeneradorSqliteCampus.generar(listOf(a, a), emptyList(), db)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GeneradorSqliteCampus.generar(listOf(a.copy(estadoSegunCarpetas = EstadoEdificio.PROYECTADO)), listOf(foto("A1", 1)), db)
        }
        assertThrows(SQLException::class.java) {
            GeneradorSqliteCampus.generar(listOf(a), listOf(foto("A1", 1), foto("A1", 1)), db)
        }
        assertArrayEquals(anterior, Files.readAllBytes(db))
        Files.list(salida).use { assertEquals(1L, it.count()) }
    }

    @Test
    fun `genera campus db con 131 edificios y busqueda fts sin tildes`(@TempDir salida: Path) {
        val univalle = requireNotNull(
            generateSequence(Path.of("").toAbsolutePath()) { it.parent }
                .flatMap { sequenceOf(it.resolve("Univalle"), it.resolve("content/campus/fuentes")) }
                .firstOrNull { Files.isDirectory(it) },
        ) { "Se esperaba Univalle/ o content/campus/fuentes/ en el espacio de trabajo." }
        val informe = generarCatalogoCampus(univalle, salida)
        assertEquals(131, informe.totalRegistros)
        assertTrue(Files.readString(salida.resolve("campus.db.sha256")).trim().matches(Regex("[a-f0-9]{64}")))
        DriverManager.getConnection("jdbc:sqlite:${salida.resolve("campus.db")}").use { conn ->
            conn.createStatement().use { st ->
                assertEquals(131, contar(st, "edificios"))
                assertTrue("A1" in buscarFts(st, "agora"))
                assertTrue("B13" in buscarFts(st, "sistemas"))
            }
        }
    }

    private fun edificio(codigo: String, nombre: String, estado: EstadoEdificio = EstadoEdificio.EXISTENTE) =
        EdificioCampus(codigo, ZonaCampus.A, "Cultura", codigo.drop(1).toInt(), "305", nombre, nombre, null,
            estado, estado, emptyList(), emptyList(), "Encuentro", listOf(CategoriaCampus.ARTE_Y_CULTURA))

    private fun foto(codigo: String, n: Int) = FotoCampus(codigo, "$codigo/$n-mini.webp", "$codigo/$n.webp",
        "a".repeat(64), "b".repeat(64), 100, 200, "test", "Autor", "CC BY 4.0", "Archivo", "https://example.org", "2026")

    private fun contar(st: Statement, tabla: String): Int = st.executeQuery("SELECT COUNT(*) FROM $tabla").use { rs ->
        assertTrue(rs.next())
        rs.getInt(1)
    }

    private fun buscarFts(st: Statement, termino: String): List<String> =
        st.connection.prepareStatement("SELECT codigo FROM edificios_fts WHERE contenido_norm MATCH ?").use { ps ->
            ps.setString(1, termino)
            ps.executeQuery().use { rs -> buildList { while (rs.next()) add(rs.getString(1)) } }
        }
}
