package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.feed.InstanteUtcIso
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ComandosFeedctlTest {
    private val ahora = InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00Z")!!

    @Test
    fun `valida, incrementa version, firma y verifica un feed real`(
        @TempDir carpeta: Path,
    ) {
        val privada = carpeta.resolve("claves/privada.key")
        val publica = carpeta.resolve("claves/publica.pub")
        assertIs<Resultado.Exito<ParClavesEd25519>>(ComandosFeedctl.generarClaves(privada, publica))

        val feedJson = carpeta.resolve("feed.json")
        feedJson.writeText(feedDePrueba(version = 1))
        val sig = carpeta.resolve("feed.json.sig")

        assertIs<Resultado.Exito<*>>(ComandosFeedctl.validar(feedJson, ahoraEpochSeg = ahora))
        val nueva =
            assertIs<Resultado.Exito<Long>>(
                ComandosFeedctl.incrementarVersion(feedJson, "2026-12-13T12:00:00Z"),
            ).valor
        assertEquals(2L, nueva)

        assertIs<Resultado.Exito<String>>(
            ComandosFeedctl.firmar(feedJson, privada, sig, publica, versionAnterior = 1, ahoraEpochSeg = ahora),
        )
        assertIs<Resultado.Exito<*>>(ComandosFeedctl.verificar(feedJson, sig, publica, ahora))

        feedJson.writeText(feedJson.readText().replace("Aviso", "Alterado"))
        assertEquals(
            "firma_invalida",
            assertIs<Resultado.Fallo>(ComandosFeedctl.verificar(feedJson, sig, publica, ahora)).error.codigo,
        )
    }

    @Test
    fun `impide firmar un feed que viole la regla de no datos personales`(
        @TempDir carpeta: Path,
    ) {
        val privada = carpeta.resolve("privada.key")
        val publica = carpeta.resolve("publica.pub")
        ComandosFeedctl.generarClaves(privada, publica)

        val feedJson = carpeta.resolve("feed.json")
        feedJson.writeText(feedDePrueba(version = 1).replace("Aviso", "Enviar a persona@correo.co"))

        val fallo =
            assertIs<Resultado.Fallo>(
                ComandosFeedctl.firmar(feedJson, privada, carpeta.resolve("feed.json.sig"), publica, null, ahora),
            )
        assertEquals("entrada_datos_personales", fallo.error.codigo)
    }

    private fun feedDePrueba(version: Long): String =
        """
        {
          "schema": 1,
          "version": $version,
          "generado": "2026-12-13T10:00:00Z",
          "expira": "2026-12-20T00:00:00Z",
          "kid": "k1",
          "entradas": [
            {
              "id": "aviso-1",
              "tipo": "alerta",
              "nivel": "critico",
              "titulo": "Aviso académico",
              "resumen": "Revisión de horarios abierta hasta el viernes.",
              "publicado": "2026-12-13T10:00:00Z"
            }
          ]
        }
        """.trimIndent()
}
