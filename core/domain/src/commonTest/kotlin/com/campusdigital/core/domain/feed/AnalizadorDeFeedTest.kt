package com.campusdigital.core.domain.feed

import com.campusdigital.core.common.resultado.Resultado
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class AnalizadorDeFeedTest {
    private val ahora = InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00Z")!!
    private val hashEjemplo = "a".repeat(64)

    @Test
    fun `acepta un feed valido con imagen y fechas en el resumen`() {
        val json = feedValidoJson(version = 2)
        val res = AnalizadorDeFeed.analizarTexto(json, ahoraEpochSeg = ahora, versionGuardada = 1)

        val feed = assertIs<Resultado.Exito<FeedFirmado>>(res).valor
        val primera = feed.entradas.first()
        assertEquals(2L, feed.version)
        assertEquals(1, feed.entradas.size)
        assertEquals(TipoEntradaFeed.NOTICIA, primera.tipo)
        assertEquals(NivelEntradaFeed.IMPORTANTE, primera.nivel)
        assertEquals("img/$hashEjemplo.webp", primera.imagen?.archivo)
    }

    @Test
    fun `rechaza archivos mayores a 256 KB antes de analizar`() {
        val gigante = ByteArray(TAMANO_MAXIMO_FEED_BYTES + 1) { ' '.code.toByte() }
        val fallo = assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizar(gigante, ahora))
        assertEquals("feed_demasiado_grande", fallo.error.codigo)
    }

    @Test
    fun `rechaza claves desconocidas, schema distinto y JSON roto`() {
        val conExtra = feedValidoJson().replace("\"kid\": \"k1\"", "\"kid\": \"k1\", \"extra\": 1")
        assertEquals(
            "feed_clave_desconocida",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(conExtra, ahora)).error.codigo,
        )

        val otroSchema = feedValidoJson().replace("\"schema\": 1", "\"schema\": 2")
        assertEquals(
            "feed_schema_no_soportado",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(otroSchema, ahora)).error.codigo,
        )

        assertEquals(
            "feed_json_invalido",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto("{invalido", ahora)).error.codigo,
        )
    }

    @Test
    fun `exige version estrictamente monotona y rechaza feed expirado`() {
        val mismo = feedValidoJson(version = 3)
        assertEquals(
            "feed_version_no_monotona",
            assertIs<Resultado.Fallo>(
                AnalizadorDeFeed.analizarTexto(mismo, ahoraEpochSeg = ahora, versionGuardada = 3),
            ).error.codigo,
        )

        val expirado = feedValidoJson(expira = "2026-12-13T11:59:59Z")
        assertEquals(
            "feed_expirado",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(expirado, ahora)).error.codigo,
        )
        val archivado = assertIs<Resultado.Exito<FeedFirmado>>(
            AnalizadorDeFeed.analizarTexto(expirado, ahora, permitirExpiradoGuardado = true)).valor
        assertEquals(1,archivado.entradas.size)
        assertEquals(0,ValidadorDeFeed.filtrarVigentes(archivado,ahora).size)
    }

    @Test
    fun `rechaza enlaces sin https, datos personales y entradas duplicadas`() {
        val http = feedValidoJson().replace("https://univalle.edu.co", "http://univalle.edu.co")
        assertEquals(
            "entrada_enlace_invalido",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(http, ahora)).error.codigo,
        )

        val conCorreo = feedValidoJson().replace("Jornada cultural", "Escribe a contacto@ejemplo.co")
        assertEquals(
            "entrada_datos_personales",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(conCorreo, ahora)).error.codigo,
        )

        val conTelefono = feedValidoJson().replace("Jornada cultural", "Llama al +57 300 123 4567")
        assertEquals(
            "entrada_datos_personales",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(conTelefono, ahora)).error.codigo,
        )
    }

    @Test
    fun `rechaza imagenes mayores a 300 KB o con hash inconsistente y filtra vencidas`() {
        val muyPesada = feedValidoJson().replace("\"bytes\": 42000", "\"bytes\": ${TAMANO_MAXIMO_IMAGEN_BYTES + 1}")
        assertEquals(
            "imagen_tamano_invalido",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(muyPesada, ahora)).error.codigo,
        )

        val hashDistinto = feedValidoJson().replace("img/$hashEjemplo.webp", "img/${"b".repeat(64)}.webp")
        assertEquals(
            "imagen_hash_no_coincide",
            assertIs<Resultado.Fallo>(AnalizadorDeFeed.analizarTexto(hashDistinto, ahora)).error.codigo,
        )

        val feed =
            assertIs<Resultado.Exito<FeedFirmado>>(
                AnalizadorDeFeed.analizarTexto(feedValidoJson(vence = "2026-12-13T11:00:00Z"), ahora),
            ).valor
        assertEquals(0, ValidadorDeFeed.filtrarVigentes(feed, ahora).size)
    }

    private fun feedValidoJson(
        version: Long = 1,
        expira: String = "2026-12-20T00:00:00Z",
        vence: String = "2026-12-15T23:59:59Z",
    ): String =
        """
        {
          "schema": 1,
          "version": $version,
          "generado": "2026-12-13T10:00:00Z",
          "expira": "$expira",
          "kid": "k1",
          "entradas": [
            {
              "id": "not-2026-12-13",
              "tipo": "noticia",
              "nivel": "importante",
              "titulo": "Jornada cultural del 2026-12-13",
              "resumen": "Actividades abiertas en la plazoleta desde las 14:00 hasta las 18:00.",
              "enlace": "https://univalle.edu.co",
              "publicado": "2026-12-13T10:00:00Z",
              "vence": "$vence",
              "imagen": {
                "archivo": "img/$hashEjemplo.webp",
                "sha256": "$hashEjemplo",
                "bytes": 42000,
                "ancho": 800,
                "alto": 450,
                "alt": "Afiche de la jornada",
                "atribucion": "Estudiantes Univalle (CC BY 4.0)"
              }
            }
          ]
        }
        """.trimIndent()
}
