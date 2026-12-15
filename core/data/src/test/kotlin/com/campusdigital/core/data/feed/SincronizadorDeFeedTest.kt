package com.campusdigital.core.data.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.feed.InstanteUtcIso
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPublicKey
import java.security.spec.NamedParameterSpec
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SincronizadorDeFeedTest {
    private val ahora = InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00Z")!!
    private val k1 = generarPar()
    private val k2 = generarPar()
    private val claves =
        ClavesPublicasFeed.desdeClavesCrudas(
            mapOf(
                "k1" to publicaCruda(k1),
                "k2" to publicaCruda(k2),
            ),
        )

    @Test
    fun `firma invalida descarta todo el feed nuevo y conserva el anterior`(
        @TempDir carpeta: File,
    ) = runTest {
        val fuente = FuenteFalsa()
        val cache = CacheArchivosFeed(carpeta)
        val sync =
            SincronizadorDeFeed(
                fuente = fuente,
                cache = cache,
                claves = claves,
                origenes = listOf(OrigenDeFeed("https://ejemplo.org/feed")),
            )

        val v1Json = feedJson(version = 1, kid = "k1", id = "e1").encodeToByteArray()
        fuente.respuestaFeed = { _, etag ->
            assertEquals(null, etag)
            Resultado.Exito(RespuestaRemotaFeed.Contenido(v1Json, firmarBase64(v1Json, k1), "\"v1\""))
        }

        val primero = assertIs<Resultado.Exito<ResultadoSincronizacionFeed>>(sync.sincronizar(ahora)).valor
        assertEquals(1L, primero.feed.version)
        assertEquals(listOf("e1"), primero.nuevasEntradas.map { it.id })
        assertFalse(primero.desdeCache)

        // Llega v2 con firma falsa: debe descartarse y conservar v1 en caché.
        val v2Json = feedJson(version = 2, kid = "k1", id = "e2").encodeToByteArray()
        val firmaFalsa = Base64.getEncoder().encodeToString(ByteArray(64))
        fuente.respuestaFeed = { _, etag ->
            assertEquals("\"v1\"", etag)
            Resultado.Exito(RespuestaRemotaFeed.Contenido(v2Json, firmaFalsa, "\"v2\""))
        }
        val fallo = assertIs<Resultado.Fallo>(sync.sincronizar(ahora))
        assertEquals("firma_feed_invalida", fallo.error.codigo)

        val enCache = sync.leerSoloCache(ahora)
        assertEquals(1L, enCache?.feed?.version)
        assertEquals(listOf("e1"), enCache?.feed?.entradas?.map { it.id })
    }

    @Test
    fun `soporta 304 sin cambios, rotacion a clave respaldo, espejos y SHA-256 de imagen`(
        @TempDir carpeta: File,
    ) = runTest {
        val fuente = FuenteFalsa()
        val cache = CacheArchivosFeed(carpeta)
        val sync =
            SincronizadorDeFeed(
                fuente = fuente,
                cache = cache,
                claves = claves,
                origenes =
                    listOf(
                        OrigenDeFeed("https://primario.example/feed"),
                        OrigenDeFeed("https://espejo.example/feed"),
                    ),
            )

        val v1 = feedJson(version = 1, kid = "k1", id = "e1").encodeToByteArray()
        fuente.respuestaFeed = { url, _ ->
            if (url.startsWith("https://primario.example")) {
                Resultado.Fallo(ErrorDeOperacion("red_io_fallida", "Caído"))
            } else {
                Resultado.Exito(RespuestaRemotaFeed.Contenido(v1, firmarBase64(v1, k1), "\"e1\""))
            }
        }
        val resV1 = assertIs<Resultado.Exito<ResultadoSincronizacionFeed>>(sync.sincronizar(ahora)).valor
        assertEquals(1L, resV1.feed.version)

        fuente.respuestaFeed = { _, _ -> Resultado.Exito(RespuestaRemotaFeed.SinCambios) }
        val sinCambios = assertIs<Resultado.Exito<ResultadoSincronizacionFeed>>(sync.sincronizar(ahora)).valor
        assertTrue(sinCambios.desdeCache)
        assertTrue(sinCambios.nuevasEntradas.isEmpty())

        // Rotación a clave de respaldo k2 y rechazo de repetición de versión.
        val v2 = feedJson(version = 2, kid = "k2", id = "e2").encodeToByteArray()
        fuente.respuestaFeed = { _, _ ->
            Resultado.Exito(RespuestaRemotaFeed.Contenido(v2, firmarBase64(v2, k2), "\"e2\""))
        }
        val rotado = assertIs<Resultado.Exito<ResultadoSincronizacionFeed>>(sync.sincronizar(ahora)).valor
        assertEquals(2L, rotado.feed.version)
        assertEquals(listOf("e2"), rotado.nuevasEntradas.map { it.id })

        val imgBytes = "webp-falso".encodeToByteArray()
        val imgHash = CacheArchivosFeed.sha256Hex(imgBytes)
        val imgMeta = ImagenFeed("img/$imgHash.webp", imgHash, imgBytes.size, 100, 100, "Alt", "Autor")
        assertEquals(
            "imagen_solo_wifi",
            assertIs<Resultado.Fallo>(sync.obtenerImagen(imgMeta, permitirDescarga = false)).error.codigo,
        )

        fuente.respuestaImagen = { Resultado.Exito("adulterada".encodeToByteArray()) }
        assertEquals(
            "imagen_hash_invalido",
            assertIs<Resultado.Fallo>(sync.obtenerImagen(imgMeta, permitirDescarga = true)).error.codigo,
        )

        fuente.respuestaImagen = { Resultado.Exito(imgBytes) }
        val descargada =
            assertIs<Resultado.Exito<ByteArray>>(sync.obtenerImagen(imgMeta, permitirDescarga = true)).valor
        assertContentEquals(imgBytes, descargada)
    }

    @Test
    fun `archivo conserva feed expirado y suelo de version sin avisos vigentes`(@TempDir carpeta: File) = runTest {
        val fuente = FuenteFalsa()
        val cache = CacheArchivosFeed(carpeta)
        val origen = OrigenDeFeed("https://ejemplo.org")
        val sync = SincronizadorDeFeed(fuente,cache,claves,listOf(origen))
        val viejo = feedJson(5,"k1","e5").replace("\"kid\": \"k1\"", "\"expira\": \"2026-12-13T11:00:00Z\", \"kid\": \"k1\"").encodeToByteArray()
        cache.guardarValido(viejo,firmarBase64(viejo,k1),"\"v5\"",origen.urlBase)
        val archivado = sync.leerSoloCache(ahora)!!
        assertEquals(5L,archivado.feed.version)
        assertTrue(archivado.vigentes.isEmpty())
        fuente.respuestaFeed = { _, etag ->
            assertEquals(null,etag)
            val v4=feedJson(4,"k1","e4").encodeToByteArray()
            Resultado.Exito(RespuestaRemotaFeed.Contenido(v4,firmarBase64(v4,k1),null))
        }
        assertEquals("feed_version_no_monotona",assertIs<Resultado.Fallo>(sync.sincronizar(ahora)).error.codigo)
        val offline = SincronizadorDeFeed(fuente,cache,claves,emptyList())
        assertFalse(offline.actualizacionDisponible)
        assertEquals(5L,offline.leerSoloCache(ahora)?.feed?.version)
    }

    private fun generarPar(): KeyPair =
        KeyPairGenerator.getInstance("Ed25519").apply { initialize(NamedParameterSpec.ED25519) }.generateKeyPair()

    private fun firmarBase64(
        bytes: ByteArray,
        par: KeyPair,
    ): String {
        val sig =
            Signature.getInstance("Ed25519").run {
                initSign(par.private)
                update(bytes)
                sign()
            }
        return Base64.getEncoder().encodeToString(sig)
    }

    private fun publicaCruda(par: KeyPair): ByteArray {
        val pub = par.public as EdECPublicKey
        val out = ByteArray(32)
        val y = pub.point.y.toByteArray()
        val desde = if (y.size > 32) y.size - 32 else 0
        var idx = 0
        for (i in y.lastIndex downTo desde) out[idx++] = y[i]
        if (pub.point.isXOdd) out[31] = (out[31].toInt() or 0x80).toByte()
        return out
    }

    private fun feedJson(
        version: Long,
        kid: String,
        id: String,
    ): String =
        """
        {
          "schema": 1,
          "version": $version,
          "generado": "2026-12-13T10:00:00Z",
          "kid": "$kid",
          "entradas": [
            {
              "id": "$id",
              "tipo": "noticia",
              "nivel": "informativo",
              "titulo": "Título $id",
              "resumen": "Resumen válido para $id.",
              "publicado": "2026-12-13T10:00:00Z"
            }
          ]
        }
        """.trimIndent()
}

private class FuenteFalsa : FuenteRemotaFeed {
    var respuestaFeed: (String, String?) -> Resultado<RespuestaRemotaFeed> = { _, _ ->
        Resultado.Fallo(ErrorDeOperacion("no_configurado", "Sin respuesta"))
    }
    var respuestaImagen: (String) -> Resultado<ByteArray> = {
        Resultado.Fallo(ErrorDeOperacion("no_configurado", "Sin imagen"))
    }

    override suspend fun consultarFeed(
        urlJson: String,
        urlFirma: String,
        etagActual: String?,
    ): Resultado<RespuestaRemotaFeed> = respuestaFeed(urlJson, etagActual)

    override suspend fun descargarImagen(
        urlImagen: String,
        maximoBytes: Int,
    ): Resultado<ByteArray> = respuestaImagen(urlImagen)
}
