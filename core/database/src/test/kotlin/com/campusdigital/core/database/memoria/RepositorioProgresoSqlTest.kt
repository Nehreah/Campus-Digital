package com.campusdigital.core.database.memoria

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria
import kotlinx.coroutines.runBlocking
import kotlin.test.*
import java.nio.file.Files
import java.nio.file.Path

class RepositorioProgresoSqlTest {
    @Test fun `migracion real desde referencia siete conserva perfil y permite progreso idempotente`() = runBlocking {
        val archivo = Files.createTempFile("memoria-migracion", ".db")
        try {
            Files.copy(Path.of("src/main/sqldelight/databases/7.db"), archivo, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            JdbcSqliteDriver("jdbc:sqlite:${archivo.toAbsolutePath()}").use { driver ->
                driver.execute(null, "INSERT INTO perfil(nombre) VALUES ('Ejemplo')", 0)
                CampusDigitalBase.Schema.migrate(driver, 7, CampusDigitalBase.Schema.version)
                val base = CampusDigitalBase(driver)
                val repo = RepositorioProgresoSql { base }
                val clave = ClaveContenidoMemoria(IdMemoria("evento_uno"), TipoContenidoMemoria.ACONTECIMIENTO)
                repo.explorar(clave, 10); repo.explorar(clave, 20); repo.explorar(clave, 5)
                repo.marcar(clave, true, 10); repo.marcar(clave, true, 20)
                val intento = IntentoMemoria(IdMemoria("intento_uno"), IdMemoria("reto_uno"), 10, 2, 3)
                repo.registrar(intento); repo.registrar(intento)
                assertFails { repo.registrar(intento.copy(aciertos = 1)) }
                repo.otorgar(SelloMemoria(IdMemoria("sello_uno"), 10)); repo.otorgar(SelloMemoria(IdMemoria("sello_uno"), 20))
                val p = repo.obtener()
                assertEquals(ExploracionMemoria(clave, 5, 20), p.exploraciones.single())
                assertEquals(MarcadorMemoria(clave, 10), p.marcadores.single())
                assertEquals(intento, p.intentos.single())
                assertEquals(10L, p.sellos.single().obtenido)
                repo.marcar(clave, false, 30); assertTrue(repo.obtener().marcadores.isEmpty())
                repo.borrar(); assertEquals(ProgresoMemoria(), repo.obtener())
                assertEquals("Ejemplo", base.perfilQueries.obtener().executeAsOne().nombre)
            }
        } finally { Files.deleteIfExists(archivo) }
    }
}
