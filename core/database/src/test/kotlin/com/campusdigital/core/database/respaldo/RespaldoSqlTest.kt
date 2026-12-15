package com.campusdigital.core.database.respaldo

import app.cash.sqldelight.db.QueryResult
import com.campusdigital.core.security.respaldo.ArchivoRespaldo
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.database.CampusDigitalBase
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

class RespaldoSqlTest {
    private val clave = "frase de ensayo no real".toCharArray()
    private fun crear(): JdbcSqliteDriver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also {
        CampusDigitalBase.Schema.create(it)
        it.execute(null, "PRAGMA user_version=8", 0)
        it.execute(null, "PRAGMA foreign_keys=ON", 0)
    }
    private fun leerNombre(driver: JdbcSqliteDriver): String? = driver.executeQuery(null,
        "SELECT nombre FROM perfil", { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getString(0) else null) }, 0).value

    @Test fun `migra las catorce tablas y revierte una copia truncada`() = runBlocking {
        crear().use { origen ->
            crear().use { destino ->
                val baseOrigen = CampusDigitalBase(origen)
                val baseDestino = CampusDigitalBase(destino)
                origen.execute(null, "INSERT INTO perfil (nombre) VALUES ('Perfil origen')", 0)
                origen.execute(null, "INSERT INTO periodo VALUES ('II-2026',2026,8,2026,12)", 0)
                origen.execute(null, "INSERT INTO programa VALUES ('1','','Programa')", 0)
                origen.execute(null, "INSERT INTO matricula(periodo_clave,programa_codigo) VALUES ('II-2026','1')", 0)
                origen.execute(null, "INSERT INTO asignatura_cursada(periodo_clave,programa_codigo,codigo,grupo,nombre,creditos,estado) VALUES ('II-2026','1','M','01','Materia',3,'CURSADA')", 0)
                origen.execute(null, "INSERT INTO tarea(id,periodo_clave,programa_codigo,codigo,grupo,titulo,fecha_entrega,descripcion,tipo,prioridad,estado,modalidad,recordatorio) VALUES ('T','II-2026','1','M','01','Tarea','2026-12-16T12:00','','OTRO','MEDIA','PENDIENTE','GRUPO','NINGUNO')", 0)
                origen.execute(null, "INSERT INTO companero_de_tarea(tarea_id,posicion,nombre) VALUES ('T',0,'Compañero ficticio')", 0)
                origen.execute(null, "INSERT INTO archivo_anexo VALUES ('A','T','prueba.pdf','application/pdf',3)", 0)
                origen.execute(null, "INSERT INTO fragmento_de_anexo VALUES ('A',0,X'010203')", 0)
                origen.execute(null, "INSERT INTO anexo_de_tarea(tarea_id,posicion,tipo,nombre_archivo,tamano_bytes,archivo_id) VALUES ('T',0,'PDF','prueba.pdf',3,'A')", 0)
                origen.execute(null, "INSERT INTO memoria_exploracion VALUES ('evento_uno','ACONTECIMIENTO',1,2)", 0)
                origen.execute(null, "INSERT INTO memoria_marcador VALUES ('lectura_uno','LECTURA',1)", 0)
                origen.execute(null, "INSERT INTO memoria_intento VALUES ('intento_uno','actividad_uno',2,1,2)", 0)
                origen.execute(null, "INSERT INTO memoria_sello VALUES ('sello_uno',2)", 0)
                destino.execute(null, "INSERT INTO memoria_sello VALUES ('sello_previo',2)", 0)
                destino.execute(null, "INSERT INTO perfil (nombre) VALUES ('Perfil destino')", 0)
                val salida = ByteArrayOutputStream()
                RespaldoSql { baseOrigen to origen }.exportar(salida, clave)
                val archivo = salida.toByteArray()
                val servicio = RespaldoSql { baseDestino to destino }
                assertFails { servicio.restaurar(ByteArrayInputStream(archivo.copyOf(archivo.size-1)), clave) }
                assertEquals("Perfil destino", leerNombre(destino))
                assertEquals("sello_previo", CampusDigitalBase(destino).progresoMemoriaQueries.obtenerSellos().executeAsOne().sello_id)
                servicio.restaurar(ByteArrayInputStream(archivo), clave)
                assertEquals("Perfil origen", leerNombre(destino))
                assertEquals("sello_uno", CampusDigitalBase(destino).progresoMemoriaQueries.obtenerSellos().executeAsOne().sello_id)
                for (tabla in tablasRespaldo) {
                    val cantidad = destino.executeQuery(null, "SELECT count(*) FROM ${tabla.nombre}", { cursor ->
                        check(cursor.next().value); QueryResult.Value(cursor.getLong(0))
                    }, 0).value
                    assertEquals(1L, cantidad, tabla.nombre)
                }
            }
        }
    }
    @Test fun `copia antigua autentica conserva progreso nuevo y truncamiento lo revierte`() = runBlocking {
        crear().use { destino ->
            destino.execute(null, "INSERT INTO perfil(nombre) VALUES ('Anterior')", 0)
            destino.execute(null, "INSERT INTO memoria_sello VALUES ('sello_previo',1)", 0)
            val salida = ByteArrayOutputStream()
            ArchivoRespaldo.escribir(salida, clave) { escritor ->
                tablasRespaldoOriginales.forEachIndexed { i, tabla ->
                    escritor.registro(byteArrayOf(1, i.toByte()))
                    if (i == 0) {
                        val valores: List<Any?> = listOf(1L, "Antiguo", "", "", "", "", "", "", "", "", 1L, 1L, 1L, 1L, 0L, 0L, 1L, 1L, 1L)
                        escritor.registro(codificarFila(tabla, valores))
                    }
                    escritor.registro(byteArrayOf(2))
                }
            }
            val datos = salida.toByteArray()
            val base = CampusDigitalBase(destino)
            val servicio = RespaldoSql { base to destino }
            assertFails { servicio.restaurar(ByteArrayInputStream(datos.copyOf(datos.size - 1)), clave) }
            assertEquals("Anterior", leerNombre(destino))
            servicio.restaurar(ByteArrayInputStream(datos), clave)
            assertEquals("Antiguo", leerNombre(destino))
            assertEquals("sello_previo", base.progresoMemoriaQueries.obtenerSellos().executeAsOne().sello_id)
        }
    }

}
