package com.campusdigital.core.data.feed

import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPublicKey
import java.security.spec.NamedParameterSpec
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CacheArchivosFeedTest {
    private val ahora = 1_797_163_200L

    @Test
    fun `guarda, revalida, recupera y descarta si ambas copias fueron alteradas`(
        @TempDir carpeta: File,
    ) {
        val gen = KeyPairGenerator.getInstance("Ed25519").apply { initialize(NamedParameterSpec.ED25519) }
        val par = gen.generateKeyPair()
        val claves = ClavesPublicasFeed.desdeClavesCrudas(mapOf("k1" to clavePublicaCruda(par.public as EdECPublicKey)))
        val cache = CacheArchivosFeed(carpeta)

        val json =
            """
            {
              "schema": 1,
              "version": 1,
              "generado": "2026-12-13T10:00:00Z",
              "kid": "k1",
              "entradas": []
            }
            """.trimIndent().encodeToByteArray()
        val firma = Base64.getEncoder().encodeToString(firmar(json, par.private))

        cache.guardarValido(json, firma, "\"e1\"")
        val leido = cache.leerUltimoValido(claves, ahora)
        assertNotNull(leido)
        assertEquals("\"e1\"", leido.etag)
        assertEquals(1L, leido.feed.version)

        File(carpeta, "feed.activo").writeText("{}")
        val recuperado = assertNotNull(CacheArchivosFeed(carpeta).leerUltimoValido(claves, ahora))
        assertTrue(recuperado.recuperado)
        assertEquals(1L, recuperado.feed.version)
        assertNull(recuperado.etag)
        File(carpeta, "feed.respaldo").writeText("{}")
        assertNull(cache.leerUltimoValido(claves, ahora))
    }

    @Test
    fun `solo guarda imagenes cuyo SHA-256 coincida`(
        @TempDir carpeta: File,
    ) {
        val cache = CacheArchivosFeed(carpeta)
        val bytes = byteArrayOf(1, 2, 3, 4)
        val hash = CacheArchivosFeed.sha256Hex(bytes)

        assertFalse(cache.guardarImagenVerificada("0".repeat(64), bytes))
        assertTrue(cache.guardarImagenVerificada(hash, bytes))
        assertContentEquals(bytes, cache.imagenEnCache(hash))
    }

    private fun firmar(
        datos: ByteArray,
        privada: java.security.PrivateKey,
    ): ByteArray =
        Signature.getInstance("Ed25519").run {
            initSign(privada)
            update(datos)
            sign()
        }

    private fun clavePublicaCruda(pub: EdECPublicKey): ByteArray {
        val out = ByteArray(32)
        val y = pub.point.y.toByteArray()
        val desde = if (y.size > 32) y.size - 32 else 0
        var idx = 0
        for (i in y.lastIndex downTo desde) out[idx++] = y[i]
        if (pub.point.isXOdd) out[31] = (out[31].toInt() or 0x80).toByte()
        return out
    }
}
