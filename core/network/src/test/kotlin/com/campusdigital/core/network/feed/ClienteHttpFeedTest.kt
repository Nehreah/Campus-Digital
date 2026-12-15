package com.campusdigital.core.network.feed

import com.campusdigital.core.common.resultado.Resultado
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ClienteHttpFeedTest {
    @Test
    fun `rechaza direcciones vacias sin abrir conexion`() =
        runTest {
            val cliente = ClienteHttpFeed()
            assertEquals("url_invalida", assertIs<Resultado.Fallo>(cliente.consultarFeed("", "")).error.codigo)
            assertEquals("url_invalida", assertIs<Resultado.Fallo>(cliente.descargarImagen("   ", 512)).error.codigo)
        }

    @Test
    fun `en produccion rechaza URLs sin https`() =
        runTest {
            val cliente = ClienteHttpFeed()
            val res = cliente.consultarFeed("http://ejemplo.com/feed.json", "http://ejemplo.com/feed.json.sig")
            assertEquals("url_solo_https", assertIs<Resultado.Fallo>(res).error.codigo)
        }

    @Test
    fun `soporta ETag 304, descarga contenido y rechaza cargas sobredimensionadas`() =
        runTest {
            val servidor = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            try {
                val jsonBytes = "{\"schema\":1}".encodeToByteArray()
                val sigBytes = "ZmlybWE=".encodeToByteArray()
                servidor.createContext("/feed.json") { ex ->
                    val ifNoneMatch = ex.requestHeaders.getFirst("If-None-Match")
                    if (ifNoneMatch == "\"v1\"") {
                        ex.sendResponseHeaders(304, -1)
                    } else {
                        ex.responseHeaders.add("ETag", "\"v1\"")
                        ex.sendResponseHeaders(200, jsonBytes.size.toLong())
                        ex.responseBody.use { it.write(jsonBytes) }
                    }
                }
                servidor.createContext("/feed.json.sig") { ex ->
                    ex.sendResponseHeaders(200, sigBytes.size.toLong())
                    ex.responseBody.use { it.write(sigBytes) }
                }
                servidor.createContext("/gigante.webp") { ex ->
                    val grande = ByteArray(2048) { 7 }
                    ex.sendResponseHeaders(200, grande.size.toLong())
                    ex.responseBody.use { it.write(grande) }
                }
                servidor.start()

                val base = "http://127.0.0.1:${servidor.address.port}"
                val cliente = ClienteHttpFeed(soloHttps = false)

                val primero =
                    assertIs<Resultado.Exito<RespuestaRemotaFeed>>(
                        cliente.consultarFeed("$base/feed.json", "$base/feed.json.sig"),
                    ).valor
                val contenido = assertIs<RespuestaRemotaFeed.Contenido>(primero)
                assertContentEquals(jsonBytes, contenido.bytesJson)
                assertEquals("\"v1\"", contenido.etag)

                val segundo =
                    assertIs<Resultado.Exito<RespuestaRemotaFeed>>(
                        cliente.consultarFeed("$base/feed.json", "$base/feed.json.sig", etagActual = "\"v1\""),
                    ).valor
                assertIs<RespuestaRemotaFeed.SinCambios>(segundo)

                val imgFallo =
                    assertIs<Resultado.Fallo>(cliente.descargarImagen("$base/gigante.webp", maximoBytes = 512))
                assertEquals("red_respuesta_demasiado_grande", imgFallo.error.codigo)
            } finally {
                servidor.stop(0)
            }
        }
}
