package com.campusdigital.core.data.horario

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.interfaces.EdECPublicKey
import java.security.spec.NamedParameterSpec
import java.util.Base64

class SincronizadorDeHorarioTest {
    private val periodo = PeriodoAcademico(2026, MesAcademico.AGOSTO, 2026, MesAcademico.DICIEMBRE)

    @Test
    fun `acepta paquete firmado y rechaza paquete adulterado o degradado`(
        @TempDir carpeta: File,
    ) = runTest {
        val par = generarEd25519()
        val claves = ClavesPublicasFeed.desdeClavesCrudas(mapOf("k1" to par.publica))
        val tablaV2 = tablaJson("SALA 2")
        val maniV2 = manifiestoJson(version = 2L, shaTabla = CacheArchivosFeed.sha256Hex(tablaV2))
        val firmaV2 = firmar(maniV2, par.privada)

        var respuesta: RespuestaRemotaFeed = RespuestaRemotaFeed.Contenido(maniV2, firmaV2, "\"v2\"")
        var tablaActual = tablaV2
        val fuente =
            FuenteFakeHorario(
                alConsultar = { _, _, _ -> Resultado.Exito(respuesta) },
                alDescargar = { _, _ -> Resultado.Exito(tablaActual) },
            )
        val sinc =
            SincronizadorDeHorario(
                fuente = fuente,
                cache = CacheArchivosHorario(carpeta),
                claves = claves,
                origenes = listOf(OrigenDeHorario("https://campusdigital.example/v1")),
                leerRespaldoApk = { Resultado.Exito(emptyList()) },
            )

        val ok = sinc.sincronizar(periodo)
        assertTrue(ok is Resultado.Exito)
        val paqueteOk = (ok as Resultado.Exito).valor
        assertEquals("SALA 2", paqueteOk.bloques.first().aula)

        // Tabla adulterada respecto al SHA-256 firmado en manifiesto.json
        tablaActual = tablaJson("SALA FALSA")
        val tablaAlterada = sinc.sincronizar(periodo)
        assertTrue(tablaAlterada is Resultado.Fallo)
        assertEquals("horario_hash_invalido", (tablaAlterada as Resultado.Fallo).error.codigo)

        // Manifiesto con firma inválida (clave ajena)
        val parAjeno = generarEd25519()
        respuesta = RespuestaRemotaFeed.Contenido(maniV2, firmar(maniV2, parAjeno.privada), "\"mal\"")
        tablaActual = tablaV2
        val firmaMala = sinc.sincronizar(periodo)
        assertTrue(firmaMala is Resultado.Fallo)
        assertEquals("horario_firma_invalida", (firmaMala as Resultado.Fallo).error.codigo)

        // Intento de rollback a versión 1 aun con firma válida
        val maniV1 = manifiestoJson(version = 1L, shaTabla = CacheArchivosFeed.sha256Hex(tablaV2))
        respuesta = RespuestaRemotaFeed.Contenido(maniV1, firmar(maniV1, par.privada), "\"v1\"")
        val rollback = sinc.sincronizar(periodo)
        assertTrue(rollback is Resultado.Fallo)
        assertEquals("horario_version_obsoleta", (rollback as Resultado.Fallo).error.codigo)

        // La misma versión no puede cambiar de tabla incluso con firma válida.
        val tablaConflictiva = tablaJson("SALA NUEVA")
        val manifiestoConflictivo = manifiestoJson(2L,CacheArchivosFeed.sha256Hex(tablaConflictiva))
        respuesta = RespuestaRemotaFeed.Contenido(manifiestoConflictivo,firmar(manifiestoConflictivo,par.privada),null)
        tablaActual = tablaConflictiva
        val conflicto = sinc.sincronizar(periodo)
        assertTrue(conflicto is Resultado.Fallo)
        assertEquals("horario_version_conflictiva",(conflicto as Resultado.Fallo).error.codigo)
        // Recrear el almacén simula cerrar y volver a abrir el repositorio.
        val reabierto = CacheArchivosHorario(carpeta).leerUltimoValido(periodo,claves)
        assertEquals(2L,reabierto?.paquete?.version)
        assertEquals("SALA 2",reabierto?.paquete?.bloques?.first()?.aula)
        // La caché intacta sigue entregando la versión 2 válida
        val desdeCache = sinc.obtenerConRespaldo(periodo, intentarRed = false)
        val bloquesCache = (desdeCache as Resultado.Exito).valor
        assertEquals("SALA 2", bloquesCache.first().aula)
        File(carpeta, "${periodo.clave}/horario.activo").writeText("dañado")
        val respaldo = CacheArchivosHorario(carpeta).leerUltimoValido(periodo, claves)
        assertTrue(respaldo?.recuperado == true)
        assertEquals(2L,respaldo?.paquete?.version)
        assertEquals(null,respaldo?.etag)
        File(carpeta, "${periodo.clave}/horario.respaldo").writeText("dañado")
        assertEquals(null,CacheArchivosHorario(carpeta).leerUltimoValido(periodo, claves))
    }

    @Test
    fun `usa respaldo del apk si no hay red ni cache previa`(
        @TempDir carpeta: File,
    ) = runTest {
        val par = generarEd25519()
        val bloqueRespaldo =
            BloqueHorario(
                periodo = periodo,
                codigo = "402181M",
                grupo = "01",
                asignatura = "Psicología",
                dia = DiaDeHorario.MARTES,
                inicio = 7,
                fin = 9,
                edificio = "E23",
                aula = "RESPALDO",
                tipo = TipoDeBloqueHorario.AULA,
            )
        val sinc =
            SincronizadorDeHorario(
                fuente =
                    FuenteFakeHorario(
                        alConsultar = { _, _, _ -> Resultado.Fallo(ErrorDeOperacion("offline", "Sin red")) },
                        alDescargar = { _, _ -> Resultado.Fallo(ErrorDeOperacion("offline", "Sin red")) },
                    ),
                cache = CacheArchivosHorario(carpeta),
                claves = ClavesPublicasFeed.desdeClavesCrudas(mapOf("k1" to par.publica)),
                origenes = listOf(OrigenDeHorario("https://campusdigital.example/v1")),
                leerRespaldoApk = { Resultado.Exito(listOf(bloqueRespaldo)) },
            )

        val resultado = sinc.obtenerConRespaldo(periodo, intentarRed = true)
        assertTrue(resultado is Resultado.Exito)
        val bloquesRespaldo = (resultado as Resultado.Exito).valor
        assertEquals("RESPALDO", bloquesRespaldo.first().aula)
    }

    @Test
    fun origenDeshabilitadoNuncaConsultaInternet(@TempDir carpeta: File) = runTest {
        val sinc=SincronizadorDeHorario(
            FuenteFakeHorario({ _,_,_ -> error("No debe consultar") }, { _,_ -> error("No debe descargar") }),
            CacheArchivosHorario(carpeta),null,emptyList(),{ Resultado.Exito(emptyList()) },
        )
        assertTrue(!sinc.actualizacionDisponible)
        assertTrue(sinc.obtenerConRespaldo(periodo) is Resultado.Exito)
        assertTrue(sinc.sincronizar(periodo) is Resultado.Fallo)
    }

    private fun tablaJson(aula: String): ByteArray =
        """
        [
          {
            "codigo": "402181M",
            "grupo": "01",
            "asignatura": "Psicología",
            "dia": "MARTES",
            "inicio": 7,
            "fin": 9,
            "edificio": "E23",
            "aula": "$aula",
            "tipo": "AULA"
          }
        ]
        """.trimIndent().toByteArray()

    private fun manifiestoJson(
        version: Long,
        shaTabla: String,
    ): ByteArray =
        """
        {
          "esquema": 1,
          "version": $version,
          "periodo": "II-2026",
          "anioInicio": 2026,
          "mesInicio": 8,
          "anioFin": 2026,
          "mesFin": 12,
          "tabla": "bloques.json",
          "sha256": "$shaTabla"
        }
        """.trimIndent().toByteArray()

    private class ParEd25519(
        val privada: java.security.PrivateKey,
        val publica: ByteArray,
    )

    private fun generarEd25519(): ParEd25519 {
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
        return ParEd25519(kp.private, cruda)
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

private class FuenteFakeHorario(
    private val alConsultar: suspend (String, String, String?) -> Resultado<RespuestaRemotaFeed>,
    private val alDescargar: suspend (String, Int) -> Resultado<ByteArray>,
) : FuenteRemotaFeed {
    override suspend fun consultarFeed(
        urlJson: String,
        urlFirma: String,
        etagActual: String?,
    ): Resultado<RespuestaRemotaFeed> = alConsultar(urlJson, urlFirma, etagActual)

    override suspend fun descargarImagen(
        urlImagen: String,
        maximoBytes: Int,
    ): Resultado<ByteArray> = alDescargar(urlImagen, maximoBytes)
}
