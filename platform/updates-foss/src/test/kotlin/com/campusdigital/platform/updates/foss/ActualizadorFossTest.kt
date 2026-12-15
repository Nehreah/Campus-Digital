package com.campusdigital.platform.updates.foss

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.domain.actualizaciones.RecordatorioActualizacion
import com.campusdigital.core.domain.actualizaciones.ReglaRecordatorioActualizacion
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPublicKey
import java.security.spec.NamedParameterSpec
import java.util.Base64

class ActualizadorFossTest {
    private val ahoraMs = 1_770_000_000_000L

    @Test
    fun `detecta version firmada y respeta recordar mas tarde`() =
        runTest {
            val par = generarEd25519()
            val json = versionJson(versionCode = 2, versionName = "0.2.0")
            val firma = firmar(json, par.privada)
            val almacenamiento = AlmacenMemoria()
            val actualizador =
                ActualizadorFoss(
                    versionActualNombre = "0.1.0",
                    versionActualCodigo = 1,
                    fuente = FuenteFakeVersion(Resultado.Exito(RespuestaRemotaFeed.Contenido(json, firma, null))),
                    claves = ClavesPublicasFeed.desdeClavesCrudas(mapOf("k1" to par.publica)),
                    origenes = listOf(OrigenVersionFoss("https://campusdigital.example/v1")),
                    recordatorioRepo = almacenamiento,
                )

            val primera = actualizador.comprobar(ahoraMs)
            assertTrue(primera is EstadoActualizacion.Disponible)
            val disp = primera as EstadoActualizacion.Disponible
            assertEquals("0.2.0", disp.versionNombre)

            actualizador.recordarMasTarde(disp.versionCodigo, ahoraMs)
            assertEquals(EstadoActualizacion.AlDia, actualizador.comprobar(ahoraMs + 60_000L))

            val despuesDeSieteDias = ahoraMs + ReglaRecordatorioActualizacion.DURACION_POSPOSICION_MS
            assertTrue(actualizador.comprobar(despuesDeSieteDias) is EstadoActualizacion.Disponible)
        }

    @Test
    fun `rechaza version json con firma invalida o de otra clave`() =
        runTest {
            val parReal = generarEd25519()
            val parAjeno = generarEd25519()
            val json = versionJson(versionCode = 3, versionName = "0.3.0")
            val firmaFalsa = firmar(json, parAjeno.privada)
            val actualizador =
                ActualizadorFoss(
                    versionActualNombre = "0.1.0",
                    versionActualCodigo = 1,
                    fuente = FuenteFakeVersion(Resultado.Exito(RespuestaRemotaFeed.Contenido(json, firmaFalsa, null))),
                    claves = ClavesPublicasFeed.desdeClavesCrudas(mapOf("k1" to parReal.publica)),
                    origenes = listOf(OrigenVersionFoss("https://campusdigital.example/v1")),
                    recordatorioRepo = AlmacenMemoria(),
                )

            assertEquals(EstadoActualizacion.AlDia, actualizador.comprobar(ahoraMs))
        }

    private fun versionJson(
        versionCode: Int,
        versionName: String,
    ): ByteArray =
        """
        {
          "schema": 1,
          "versionCode": $versionCode,
          "versionName": "$versionName",
          "urlDescarga": "https://github.com/campusdigital/app/releases/tag/v$versionName",
          "notas": "Mejoras de estabilidad",
          "sha256Apk": "${"b".repeat(64)}",
          "critica": false,
          "kid": "k1",
          "generado": "2026-01-01T00:00:00Z",
          "expira": "2027-01-01T00:00:00Z"
        }
        """.trimIndent().toByteArray()

    private class ParEd(
        val privada: java.security.PrivateKey,
        val publica: ByteArray,
    )

    private fun generarEd25519(): ParEd {
        val gen = KeyPairGenerator.getInstance("Ed25519")
        gen.initialize(NamedParameterSpec.ED25519)
        val kp = gen.generateKeyPair()
        val pub = kp.public as EdECPublicKey
        val cruda = ByteArray(32)
        val y = pub.point.y.toByteArray()
        val desde = if (y.size > 32) y.size - 32 else 0
        var dest = 0
        for (i in y.lastIndex downTo desde) cruda[dest++] = y[i]
        if (pub.point.isXOdd) cruda[31] = (cruda[31].toInt() or 0x80).toByte()
        return ParEd(kp.private, cruda)
    }

    private fun firmar(
        datos: ByteArray,
        privada: java.security.PrivateKey,
    ): String {
        val sig = Signature.getInstance("Ed25519")
        sig.initSign(privada)
        sig.update(datos)
        return Base64.getEncoder().encodeToString(sig.sign())
    }
}

private class AlmacenMemoria : RepositorioRecordatorioActualizacion {
    private var actual = RecordatorioActualizacion()

    override fun leer(): RecordatorioActualizacion = actual

    override fun guardar(recordatorio: RecordatorioActualizacion) {
        actual = recordatorio
    }
}

private class FuenteFakeVersion(
    private val respuesta: Resultado<RespuestaRemotaFeed>,
) : FuenteRemotaFeed {
    override suspend fun consultarFeed(
        urlJson: String,
        urlFirma: String,
        etagActual: String?,
    ): Resultado<RespuestaRemotaFeed> = respuesta

    override suspend fun descargarImagen(
        urlImagen: String,
        maximoBytes: Int,
    ): Resultado<ByteArray> = Resultado.Fallo(ErrorDeOperacion("no_usado", "No usado"))
}
