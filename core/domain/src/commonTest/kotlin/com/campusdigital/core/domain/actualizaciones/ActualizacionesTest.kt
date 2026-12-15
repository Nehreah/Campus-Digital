package com.campusdigital.core.domain.actualizaciones

import com.campusdigital.core.common.resultado.Resultado
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ActualizacionesTest {
    private val ahoraSeg = 1_770_000_000L

    @Test
    fun `compara versiones semanticas y codigos correctamente`() {
        assertTrue(VersionSemantica.hayActualizacion("0.1.0", 1, "0.2.0", 2))
        assertTrue(VersionSemantica.hayActualizacion("0.1.0", 1, "v0.1.1", 1))
        assertFalse(VersionSemantica.hayActualizacion("0.2.0", 2, "0.2.0", 2))
        assertFalse(VersionSemantica.hayActualizacion("0.2.0", 3, "0.1.9", 2))
        assertNull(VersionSemantica.analizar("no-es-semver"))
    }

    @Test
    fun `analiza version json firmado y rechaza entradas inseguras o vencidas`() {
        val valida = versionJson().encodeToByteArray()
        val ok = assertIs<Resultado.Exito<VersionPublicada>>(AnalizadorDeVersionFirmada.analizar(valida, ahoraSeg))
        assertEquals(2, ok.valor.versionCode)
        assertEquals("0.2.0", ok.valor.versionName)

        val insegura = versionJson(url = "http://campus.example/app.apk").encodeToByteArray()
        assertIs<Resultado.Fallo>(AnalizadorDeVersionFirmada.analizar(insegura, ahoraSeg))

        val vencida = versionJson(expira = "2020-01-01T00:00:00Z").encodeToByteArray()
        assertIs<Resultado.Fallo>(AnalizadorDeVersionFirmada.analizar(vencida, ahoraSeg))

        val hashMalo = versionJson(sha = "xyz").encodeToByteArray()
        assertIs<Resultado.Fallo>(AnalizadorDeVersionFirmada.analizar(hashMalo, ahoraSeg))
    }

    @Test
    fun `respeta recordar mas tarde salvo version superior o critica`() {
        val t0 = 1_000_000L
        val recordatorio = ReglaRecordatorioActualizacion.posponer(versionCodigo = 2, ahoraEpochMs = t0)

        assertFalse(
            ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = 2,
                critica = false,
                recordatorio = recordatorio,
                ahoraEpochMs = t0 + 60_000L,
            ),
        )
        assertTrue(
            ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = 2,
                critica = true,
                recordatorio = recordatorio,
                ahoraEpochMs = t0 + 60_000L,
            ),
        )
        assertTrue(
            ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = 3,
                critica = false,
                recordatorio = recordatorio,
                ahoraEpochMs = t0 + 60_000L,
            ),
        )
        assertTrue(
            ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = 2,
                critica = false,
                recordatorio = recordatorio,
                ahoraEpochMs = t0 + ReglaRecordatorioActualizacion.DURACION_POSPOSICION_MS,
            ),
        )
    }

    private fun versionJson(
        url: String = "https://github.com/campusdigital/app/releases/tag/v0.2.0",
        expira: String = "2027-01-01T00:00:00Z",
        sha: String = "a".repeat(64),
    ): String =
        """
        {
          "schema": 1,
          "versionCode": 2,
          "versionName": "0.2.0",
          "urlDescarga": "$url",
          "notas": "Horarios firmados y noticias",
          "sha256Apk": "$sha",
          "critica": false,
          "kid": "k1",
          "generado": "2026-01-01T00:00:00Z",
          "expira": "$expira"
        }
        """.trimIndent()
}
