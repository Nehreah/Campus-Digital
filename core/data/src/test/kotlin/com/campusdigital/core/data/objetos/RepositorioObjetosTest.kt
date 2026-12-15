package com.campusdigital.core.data.objetos

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.feed.InstanteUtcIso
import com.campusdigital.core.domain.objetos.AnalizadorObjetos
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed
import com.campusdigital.core.security.firma.VerificadorDeFirma
import kotlinx.coroutines.runBlocking
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import kotlin.test.*

class RepositorioObjetosTest {
    private val ahora = InstanteUtcIso.aEpochSegundos("2026-12-14T12:00:00Z")!!
    private val par = KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
    private val claves = ClavesPublicasFeed(mapOf("objetos-1" to VerificadorDeFirma { mensaje, firma ->
        runCatching { Signature.getInstance("Ed25519").run { initVerify(par.public); update(mensaje); verify(firma) } }.getOrDefault(false)
    }))
    private val webp = Base64.getDecoder().decode("UklGRhwAAABXRUJQVlA4TA8AAAAvAUAAAAcQ0f/+ByKi/wEA")
    private val hash = CacheArchivosFeed.sha256Hex(webp)
    private fun json(v: Int = 1, kid: String = "objetos-1") = """{
        "schema":1,"tipo":"objetos_perdidos","version":$v,"kid":"$kid",
        "generado":"2026-12-14T00:00:00Z","expira":"2026-12-15T00:00:00Z",
        "objetos":[{"id":"ejemplo","titulo":"Cuaderno","descripcion":"Cuaderno azul","lugar":"Biblioteca",
        "estado":"encontrado","imagen":{"archivo":"img/$hash.webp","sha256":"$hash","bytes":${webp.size},
        "ancho":2,"alto":2,"alt":"Cuaderno","atribucion":"Archivo autorizado"}}]}""".encodeToByteArray()

    private fun firmada(bytes: ByteArray, correcta: Boolean = true): RespuestaRemotaFeed.Contenido {
        val firma = if (correcta) Signature.getInstance("Ed25519").run { initSign(par.private); update(bytes); sign() } else ByteArray(64)
        return RespuestaRemotaFeed.Contenido(bytes, Base64.getEncoder().encodeToString(firma), "\"v1\"")
    }

    private inner class Fuente : FuenteRemotaFeed {
        var respuesta: Resultado<RespuestaRemotaFeed> = Resultado.Exito(firmada(json()))
        var imagen = webp
        var descargas = 0
        var etag: String? = null
        override suspend fun consultarFeed(urlJson: String, urlFirma: String, etagActual: String?): Resultado<RespuestaRemotaFeed> {
            assertTrue(urlJson.endsWith("/objetos_perdidos.json")); assertEquals("$urlJson.sig", urlFirma)
            etag = etagActual
            return respuesta
        }
        override suspend fun descargarImagen(urlImagen: String, maximoBytes: Int): Resultado<ByteArray> {
            descargas++; assertTrue(urlImagen.endsWith("/$hash.webp")); return Resultado.Exito(imagen)
        }
    }

    private fun conRepo(bloque: suspend (RepositorioObjetos, Fuente, File) -> Unit) = runBlocking {
        val carpeta = java.nio.file.Files.createTempDirectory("objetos-test").toFile()
        try { val fuente = Fuente(); bloque(RepositorioObjetos(fuente, claves, "https://example.org/objetos", carpeta), fuente, carpeta) }
        finally { carpeta.deleteRecursively() }
    }

    @Test fun esquemaEstricto() {
        assertIs<Resultado.Exito<*>>(AnalizadorObjetos.analizar(json(), ahora))
        listOf("encontrado" to "desconocido", "Biblioteca" to "correo@example.org", "img/" to "../",
            "\"schema\":1" to "\"schema\":2", "\"lugar\":\"Biblioteca\"," to "",
            "\"id\":\"ejemplo\"" to "\"id\":\"ejemplo\",\"contacto\":\"dato\"").forEach { (a,b) ->
            assertIs<Resultado.Fallo>(AnalizadorObjetos.analizar(json().decodeToString().replace(a,b).encodeToByteArray(), ahora))
        }
        assertIs<Resultado.Fallo>(AnalizadorObjetos.analizar(json(), ahora, 1))
    }

    @Test fun cacheSinRedYReuso() = conRepo { repo, fuente, _ ->
        assertIs<Resultado.Fallo>(repo.sincronizar(ahora, false)); assertEquals(0, fuente.descargas)
        val primera = assertIs<Resultado.Exito<LecturaObjetos>>(repo.sincronizar(ahora, true)).valor
        assertFalse(primera.desdeCache); assertContentEquals(webp, primera.imagen(hash))
        fuente.respuesta = Resultado.Exito(firmada(json(2)))
        assertEquals(2L, assertIs<Resultado.Exito<LecturaObjetos>>(repo.sincronizar(ahora, false)).valor.catalogo.version)
        assertEquals(1, fuente.descargas)
        fuente.respuesta = Resultado.Exito(RespuestaRemotaFeed.SinCambios)
        assertTrue(assertIs<Resultado.Exito<LecturaObjetos>>(repo.sincronizar(ahora, false)).valor.desdeCache)
        assertEquals("\"v1\"", fuente.etag)
        fuente.respuesta = Resultado.Fallo(ErrorDeOperacion("offline", "Sin conexión"))
        assertTrue(assertIs<Resultado.Exito<LecturaObjetos>>(repo.sincronizar(ahora, true)).valor.desdeCache)
    }

    @Test fun firmaKidYVersion() = conRepo { repo, fuente, _ ->
        assertIs<Resultado.Exito<*>>(repo.sincronizar(ahora, true))
        listOf(firmada(json(2), false), firmada(json(2, "otra")), firmada(json())).forEach {
            fuente.respuesta = Resultado.Exito(it)
            val resultado = assertIs<Resultado.Exito<LecturaObjetos>>(repo.sincronizar(ahora, true)).valor
            assertTrue(resultado.desdeCache); assertEquals(1L, resultado.catalogo.version)
        }
    }

    @Test fun imagenInvalidaNoPublica() = conRepo { repo, fuente, _ ->
        fuente.imagen = webp.copyOf().also { it[it.lastIndex] = 1 }
        assertIs<Resultado.Fallo>(repo.sincronizar(ahora, true)); assertNull(repo.leerSoloCache(ahora))
    }

    @Test fun cacheAlteradaOCaducadaNoSeLee() = conRepo { repo, _, carpeta ->
        assertIs<Resultado.Exito<*>>(repo.sincronizar(ahora, true))
        assertNull(repo.leerSoloCache(ahora + 86400))
        val archivo = File(carpeta, "objetos-v1.cache")
        val bytes = archivo.readBytes(); bytes[bytes.lastIndex] = 1; archivo.writeBytes(bytes)
        assertNull(repo.leerSoloCache(ahora))
        assertIs<Resultado.Exito<*>>(repo.sincronizar(ahora, true))
        assertNotNull(repo.leerSoloCache(ahora))
    }
}
