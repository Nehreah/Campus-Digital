package com.campusdigital.core.database

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Companero
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.ModalidadDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioPendiente
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import com.campusdigital.core.model.academico.tareas.Tarea as TareaDelDominio

class RepositorioDeTareasTest {
    @TempDir
    lateinit var carpeta: Path

    @Test
    fun `migra una base v3 con datos y permite guardar tareas`() =
        runBlocking {
            val archivo = carpeta.resolve("academico.db")
            Files.copy(Path.of("src/main/sqldelight/databases/3.db"), archivo)
            conDriver("jdbc:sqlite:$archivo") { driver ->
                driver.execute(null, "INSERT INTO periodo VALUES ('II-2026', 2026, 8, 2026, 12)", 0)
                driver.execute(null, "INSERT INTO programa VALUES ('1000', '', 'Programa de prueba')", 0)
                driver.execute(
                    null,
                    "INSERT INTO matricula (periodo_clave, programa_codigo) VALUES ('II-2026', '1000')",
                    0,
                )
                driver.execute(
                    null,
                    "INSERT INTO asignatura_cursada " +
                        "(periodo_clave, programa_codigo, codigo, grupo, nombre, creditos, estado) " +
                        "VALUES ('II-2026', '1000', '101', '01', 'Materia de prueba', 3, 'CURSADA')",
                    0,
                )
                CampusDigitalBase.Schema.migrate(driver, 3, CampusDigitalBase.Schema.version)
                val base = CampusDigitalBase(driver)
                val tareas = RepositorioDeTareasSql { base }

                assertEquals(1L, base.academicoQueries.contarAsignaturas().executeAsOne())
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                assertEquals(listOf(tarea), leer(tareas))
            }
        }

    @Test
    fun `actualiza el agregado y borra sus dependencias en cascada`() =
        runBlocking {
            conBase { _, base, tareas ->
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                assertEquals(
                    Resultado.Exito(listOf(tarea)),
                    tareas.porAsignatura(periodo, programa.codigo, "101", "01"),
                )
                assertEquals(Resultado.Exito(emptyList()), tareas.porAsignatura(periodo, programa.codigo, "101", "02"))
                assertEquals(Resultado.Exito(emptyList()), tareas.porSemestre(periodo, "otro"))

                val editada = tarea.copy(titulo = "Nuevo título", anexos = emptyList())
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(editada, programa.codigo))
                assertEquals(listOf(editada), leer(tareas))
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                assertIs<Resultado.Exito<Unit>>(tareas.borrar(tarea.id))

                assertTrue(leer(tareas).isEmpty())
                assertTrue(
                    base.tareasQueries
                        .companerosDeTarea(tarea.id)
                        .executeAsList()
                        .isEmpty(),
                )
                assertTrue(
                    base.tareasQueries
                        .anexosDeTarea(tarea.id)
                        .executeAsList()
                        .isEmpty(),
                )
            }
        }

    @Test
    fun `reimportar una cancelacion conserva sus tareas y permite archivarlas`() =
        runBlocking {
            conBase { _, base, tareas ->
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                val academico = RepositorioAcademicoSql(base)
                assertIs<Resultado.Exito<*>>(academico.importar(tabla(EstadoAsignatura.CANCELADA), programa))
                assertEquals(listOf(tarea), leer(tareas))
                assertEquals(Resultado.Exito(emptyList()), tareas.recordatoriosPendientes())

                assertEquals(
                    "asignatura_cancelada",
                    assertIs<Resultado.Fallo>(tareas.guardar(tarea, programa.codigo)).error.codigo,
                )
                assertIs<Resultado.Exito<Unit>>(tareas.archivar(tarea.id))
                assertEquals(listOf(tarea.copy(archivada = true)), leer(tareas))
                assertEquals(
                    "tarea_archivada",
                    assertIs<Resultado.Fallo>(tareas.guardar(tarea, programa.codigo)).error.codigo,
                )
            }
        }

    @Test
    fun `un recordatorio personalizado se conserva al editar y sale de la lista al entregar`() =
        runBlocking {
            conBase { _, _, tareas ->
                val personalizada =
                    tarea.copy(
                        recordatorio = RecordatorioDeTarea.PERSONALIZADO,
                        fechaRecordatorio = "2026-10-20T18:00",
                    )
                val aviso =
                    RecordatorioPendiente(
                        personalizada.id,
                        personalizada.fechaEntrega,
                        personalizada.recordatorio,
                        personalizada.fechaRecordatorio,
                        periodo.clave,
                    )
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(personalizada, programa.codigo))
                assertEquals(listOf(personalizada), leer(tareas))
                assertEquals(Resultado.Exito(listOf(aviso)), tareas.recordatoriosPendientes())

                val nuevaEntrega = personalizada.copy(fechaEntrega = "2026-10-22T23:59")
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(nuevaEntrega, programa.codigo))
                assertEquals(
                    Resultado.Exito(listOf(aviso.copy(entrega = nuevaEntrega.fechaEntrega))),
                    tareas.recordatoriosPendientes(),
                )
                val entregada =
                    nuevaEntrega.copy(
                        estado = EstadoDeTarea.ENTREGADA,
                        fechaEntregaReal = "2026-10-21T12:30",
                    )
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(entregada, programa.codigo))
                assertEquals(Resultado.Exito(emptyList()), tareas.recordatoriosPendientes())
            }
        }

    @Test
    fun `omitir una asignatura al reimportar archiva su tarea sin perder anexos`() =
        runBlocking {
            conBase { _, base, tareas ->
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                val academico = RepositorioAcademicoSql(base)
                val otra = AsignaturaCursada(periodo, "102", "01", "Otra materia", 3)
                val tabulado = TablaDeTabulado(listOf(TablaDePeriodo(periodo, listOf(otra), ResumenDePeriodo())))
                val reimportacion = assertIs<Resultado.Exito<ResultadoDeFusion>>(academico.importar(tabulado, programa))
                assertEquals(1, reimportacion.valor.tareasArchivadas)
                assertEquals(listOf(tarea.copy(archivada = true)), leer(tareas))
                assertEquals(Resultado.Exito(emptyList()), tareas.recordatoriosPendientes())
                assertIs<Resultado.Fallo>(tareas.guardar(tarea.copy(id = "nueva"), programa.codigo))
            }
        }

    @Test
    fun `archivar con confirmacion obsoleta conserva todo y la confirmacion valida solo borra PDF`() =
        runBlocking {
            conBase { _, base, tareas ->
                val enlace = Anexo(TipoDeAnexo.ENLACE, url = "https://example.com")
                assertIs<Resultado.Exito<Unit>>(
                    tareas.guardar(tarea.copy(anexos = tarea.anexos + enlace), programa.codigo),
                )
                val almacen = AlmacenDeAnexosSql { base }
                val pdf =
                    assertIs<Resultado.Exito<Anexo>>(
                        almacen.guardar(tarea.id, "copia.pdf", "application/pdf", byteArrayOf(1)),
                    ).valor
                val imagen =
                    assertIs<Resultado.Exito<Anexo>>(
                        almacen.guardar(tarea.id, "imagen.png", "image/png", byteArrayOf(2)),
                    ).valor

                assertIs<Resultado.Fallo>(tareas.archivarConPdf(tarea.id, tarea.anexos))
                val pendiente = leer(tareas).single()
                assertEquals(tarea.anexos + listOf(enlace, pdf, imagen), pendiente.anexos)
                assertTrue(!pendiente.archivada)
                assertIs<Resultado.Exito<Unit>>(tareas.archivarConPdf(tarea.id, tarea.anexos + pdf))
                assertEquals(pendiente.copy(archivada = true, anexos = listOf(enlace, imagen)), leer(tareas).single())
                assertIs<Resultado.Fallo>(almacen.ficha(requireNotNull(pdf.archivoId)))
                assertIs<Resultado.Exito<*>>(almacen.ficha(requireNotNull(imagen.archivoId)))
            }
        }

    @Test
    fun `un fallo al escribir un anexo revierte la edicion completa`() =
        runBlocking {
            conBase { driver, _, tareas ->
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                driver.execute(
                    null,
                    """
                    CREATE TRIGGER interrumpir_anexo BEFORE INSERT ON anexo_de_tarea
                    BEGIN SELECT RAISE(ABORT, 'prueba de transaccion'); END
                    """.trimIndent(),
                    0,
                )

                assertIs<Resultado.Fallo>(tareas.guardar(tarea.copy(titulo = "Edición fallida"), programa.codigo))
                assertEquals(listOf(tarea), leer(tareas))
            }
        }

    @Test
    fun `las copias sobreviven a un reintento y se eliminan junto con la tarea`() =
        runBlocking {
            conBase { _, base, tareas ->
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                val almacen = AlmacenDeAnexosSql { base }
                val datos = ByteArray(600_000) { it.toByte() }
                val guardado = almacen.guardar(tarea.id, "guia.pdf", "application/pdf", datos)
                val copia = assertIs<Resultado.Exito<Anexo>>(guardado).valor
                val id = requireNotNull(copia.archivoId)
                val reintento = almacen.guardar(tarea.id, "guia.pdf", "application/pdf", datos, id)
                assertEquals(guardado, reintento)

                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea.copy(titulo = "Título editado"), programa.codigo))
                assertEquals(listOf(copia) + tarea.anexos, leer(tareas).single().anexos)
                val tramo = ByteArray(200_000)
                val inicio = 220_000
                val leidos = assertIs<Resultado.Exito<Int>>(almacen.leer(id, inicio.toLong(), tramo, tramo.size)).valor
                assertEquals(tramo.size, leidos)
                assertContentEquals(datos.copyOfRange(inicio, inicio + leidos), tramo)
                assertIs<Resultado.Exito<Unit>>(tareas.borrar(tarea.id))
                assertIs<Resultado.Fallo>(almacen.ficha(id))
                assertEquals(0L, base.archivosDeTareaQueries.totalBytes().executeAsOne())
            }
        }

    @Test
    fun `acepta diez megas y aplica la cuota global de cien megas`() =
        runBlocking {
            conBase { _, base, tareas ->
                val segunda = tarea.copy(id = "tarea-2")
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(tarea, programa.codigo))
                assertIs<Resultado.Exito<Unit>>(tareas.guardar(segunda, programa.codigo))
                val almacen = AlmacenDeAnexosSql { base }
                val maximo = 10 * 1024 * 1024
                val completo = ByteArray(maximo)
                val demasiadoGrande = almacen.guardar(tarea.id, "grande.png", "image/png", ByteArray(maximo + 1))
                assertEquals("anexo_demasiado_grande", assertIs<Resultado.Fallo>(demasiadoGrande).error.codigo)
                val ids =
                    (1..10).map { numero ->
                        val tareaId = if (numero <= 5) tarea.id else segunda.id
                        val guardado = almacen.guardar(tareaId, "imagen-$numero.png", "image/png", completo)
                        requireNotNull(assertIs<Resultado.Exito<Anexo>>(guardado).valor.archivoId)
                    }

                val excedente = almacen.guardar(segunda.id, "otra.png", "image/png", byteArrayOf(1))
                assertEquals("cuota_de_anexos", assertIs<Resultado.Fallo>(excedente).error.codigo)
                assertIs<Resultado.Exito<Unit>>(almacen.borrar(tarea.id, ids.first()))
                assertTrue(leer(tareas).first { it.id == tarea.id }.anexos.none { it.archivoId == ids.first() })
                assertIs<Resultado.Exito<Anexo>>(almacen.guardar(segunda.id, "otra.png", "image/png", byteArrayOf(1)))
            }
        }

    private suspend fun leer(tareas: RepositorioDeTareasSql): List<TareaDelDominio> =
        assertIs<Resultado.Exito<List<TareaDelDominio>>>(tareas.porSemestre(periodo, programa.codigo)).valor

    private suspend fun conBase(bloque: suspend (JdbcSqliteDriver, CampusDigitalBase, RepositorioDeTareasSql) -> Unit) =
        conDriver(JdbcSqliteDriver.IN_MEMORY) { driver ->
            CampusDigitalBase.Schema.create(driver)
            val base = CampusDigitalBase(driver)
            assertIs<Resultado.Exito<*>>(RepositorioAcademicoSql(base).importar(tabla(), programa))
            bloque(driver, base, RepositorioDeTareasSql { base })
        }

    private suspend fun conDriver(
        url: String,
        bloque: suspend (JdbcSqliteDriver) -> Unit,
    ) {
        val driver = JdbcSqliteDriver(url, Properties().apply { setProperty("foreign_keys", "true") })
        try {
            bloque(driver)
        } finally {
            driver.close()
        }
    }

    private fun tabla(estado: EstadoAsignatura = EstadoAsignatura.CURSADA): TablaDeTabulado {
        val asignatura = AsignaturaCursada(periodo, "101", "01", "Materia de prueba", 3, estado = estado)
        return TablaDeTabulado(listOf(TablaDePeriodo(periodo, listOf(asignatura), ResumenDePeriodo())))
    }

    private val periodo = PeriodoAcademico(2026, MesAcademico.AGOSTO, 2026, MesAcademico.DICIEMBRE)
    private val programa = ProgramaAcademico("1000", "Programa de prueba")
    private val tarea =
        TareaDelDominio(
            id = "tarea-1",
            periodo = periodo,
            codigo = "101",
            grupo = "01",
            titulo = "Taller",
            fechaEntrega = "2026-10-20T23:59",
            modalidad = ModalidadDeTarea.GRUPO,
            companeros = listOf(Companero("Persona de prueba")),
            anexos = listOf(Anexo(TipoDeAnexo.PDF, nombreArchivo = "guia.pdf", tamanoBytes = 1024)),
        )
}
