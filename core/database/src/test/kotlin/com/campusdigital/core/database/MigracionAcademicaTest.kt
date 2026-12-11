package com.campusdigital.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Criterio de aceptación de la fase 4.1: la migración 1→2 está probada.
 *
 * Se parte del esquema 1 real (`databases/1.db`, solo la tabla `perfil`), se
 * aplica la migración y se comprueba que el perfil sobrevive y que las tablas
 * académicas ya aceptan una matrícula completa.
 */
class MigracionAcademicaTest {
    @TempDir
    lateinit var carpeta: Path

    @Test
    fun `la migracion 1 a 2 conserva el perfil y crea el modelo academico`() {
        val archivo = carpeta.resolve("campusdigital.db")
        Files.copy(Path.of("src/main/sqldelight/databases/1.db"), archivo)

        val driver = JdbcSqliteDriver("jdbc:sqlite:${archivo.toAbsolutePath()}")
        try {
            driver.execute(null, "INSERT INTO perfil (nombre) VALUES ('Ana')", 0)

            CampusDigitalBase.Schema.migrate(driver, 1, 2)

            val base = CampusDigitalBase(driver)
            val perfil = base.perfilQueries.obtener().executeAsOne()
            assertEquals("Ana", perfil.nombre)
            assertEquals(0, base.academicoQueries.contarPeriodos().executeAsOne())
            assertEquals(0, base.academicoQueries.contarMatriculas().executeAsOne())
            assertEquals(0, base.academicoQueries.contarAsignaturas().executeAsOne())
        } finally {
            driver.close()
        }
    }

    @Test
    fun `una matricula se guarda con sus asignaturas y cancelaciones`() {
        val base = crearBaseMigrada()

        base.academicoQueries.insertarPeriodo(
            clave = "II-2025",
            anio_inicio = 2025,
            mes_inicio = 8,
            anio_fin = 2025,
            mes_fin = 12,
        )
        base.academicoQueries.insertarPrograma(
            codigo = "2724",
            jornada = "NOC",
            nombre = "TECNOLOGÍA EN DESARROLLO DE SOFTWARE",
        )
        base.academicoQueries.insertarMatricula(
            periodo_clave = "II-2025",
            programa_codigo = "2724",
            creditos_matriculados = 20,
            creditos_aprobados = 15,
            creditos_acumulados = 14,
            promedio_semestral = 4.1,
            promedio_acumulado = 3.9,
            estimulo_puesto = null,
        )
        base.academicoQueries.insertarAsignaturaCursada(
            periodo_clave = "II-2025",
            programa_codigo = "2724",
            codigo = "750001",
            grupo = "01",
            nombre = "PROGRAMACIÓN I",
            creditos = 4,
            nota = 4.3,
            estado = "CURSADA",
            fecha_cancelacion = null,
            estimulo_puesto = 1,
            editado_manual = 0,
        )
        base.academicoQueries.insertarAsignaturaCursada(
            periodo_clave = "II-2025",
            programa_codigo = "2724",
            codigo = "750002",
            grupo = "02",
            nombre = "MATEMÁTICAS I",
            creditos = 3,
            nota = null,
            estado = "CANCELADA",
            fecha_cancelacion = "2025-09-12",
            estimulo_puesto = null,
            editado_manual = 0,
        )

        assertEquals(1, base.academicoQueries.contarPeriodos().executeAsOne())
        assertEquals(1, base.academicoQueries.contarMatriculas().executeAsOne())
        assertEquals(2, base.academicoQueries.contarAsignaturas().executeAsOne())

        val asignaturas = base.academicoQueries.obtenerAsignaturas("II-2025").executeAsList()
        assertEquals(listOf("MATEMÁTICAS I", "PROGRAMACIÓN I"), asignaturas.map { it.nombre })
        val cancelada = asignaturas.first { it.estado == "CANCELADA" }
        assertEquals("2025-09-12", cancelada.fecha_cancelacion)
        assertEquals(1, asignaturas.first { it.estimulo_puesto != null }.estimulo_puesto)
    }

    @Test
    fun `la migracion 2 a 3 agrega la bandera de edicion y el estimulo`() {
        val archivo = carpeta.resolve("campusdigital_v3.db")
        Files.copy(Path.of("src/main/sqldelight/databases/2.db"), archivo)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${archivo.toAbsolutePath()}")
        try {
            driver.execute(
                null,
                "INSERT INTO periodo VALUES ('II-2025', 2025, 8, 2025, 12)",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO programa VALUES ('2724', 'NOC', 'TECNOLOGÍA EN DESARROLLO DE SOFTWARE')",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO matricula (periodo_clave, programa_codigo) VALUES ('II-2025', '2724')",
                0,
            )
            driver.execute(
                null,
                "INSERT INTO asignatura_cursada " +
                    "(periodo_clave, programa_codigo, codigo, grupo, nombre, creditos, nota, estado) " +
                    "VALUES ('II-2025', '2724', '750001', '01', 'PROGRAMACIÓN I', 4, 4.3, 'CURSADA')",
                0,
            )

            CampusDigitalBase.Schema.migrate(driver, 2, CampusDigitalBase.Schema.version)

            val base = CampusDigitalBase(driver)
            val asignatura = base.academicoQueries.obtenerAsignaturas("II-2025").executeAsOne()
            assertEquals("PROGRAMACIÓN I", asignatura.nombre)
            assertEquals(0L, asignatura.editado_manual)
            val matricula = base.academicoQueries.obtenerMatricula("II-2025", "2724").executeAsOne()
            assertEquals(null, matricula.estimulo_puesto)
        } finally {
            driver.close()
        }
    }

    private fun crearBaseMigrada(): CampusDigitalBase {
        val archivo = carpeta.resolve("campusdigital_${System.nanoTime()}.db")
        Files.copy(Path.of("src/main/sqldelight/databases/1.db"), archivo)
        val driver = JdbcSqliteDriver("jdbc:sqlite:${archivo.toAbsolutePath()}")
        CampusDigitalBase.Schema.migrate(driver, 1, CampusDigitalBase.Schema.version)
        return CampusDigitalBase(driver)
    }
}
