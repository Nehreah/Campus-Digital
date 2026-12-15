package com.campusdigital.platform.updates.foss

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.actualizaciones.AnalizadorDeVersionFirmada
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.domain.actualizaciones.GestorActualizacionesApp
import com.campusdigital.core.domain.actualizaciones.ReglaRecordatorioActualizacion
import com.campusdigital.core.domain.actualizaciones.VersionPublicada
import com.campusdigital.core.domain.actualizaciones.VersionSemantica
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed

/** Origen HTTPS que aloja `version.json` y `version.json.sig` del sabor `foss`. */
data class OrigenVersionFoss(
    val urlBase: String,
) {
    val urlJson: String get() = "${urlBase.trimEnd('/')}/version.json"
    val urlFirma: String get() = "${urlBase.trimEnd('/')}/version.json.sig"
}

/**
 * Comprueba actualizaciones en sabor `foss` mediante `version.json` firmado con
 * Ed25519 (plan 8.11 y 10.1). Nunca descarga ni instala APKs por sí misma.
 */
class ActualizadorFoss(
    private val versionActualNombre: String,
    private val versionActualCodigo: Int,
    private val fuente: FuenteRemotaFeed,
    private val claves: ClavesPublicasFeed,
    private val origenes: List<OrigenVersionFoss>,
    private val recordatorioRepo: RepositorioRecordatorioActualizacion,
) : GestorActualizacionesApp {
    init {
        require(origenes.isNotEmpty()) { "Debe configurarse al menos un origen para version.json." }
    }

    override suspend fun comprobar(ahoraEpochMs: Long): EstadoActualizacion {
        val ahoraSeg = ahoraEpochMs / 1_000L
        for (origen in origenes) {
            val consulta = fuente.consultarFeed(origen.urlJson, origen.urlFirma, etagActual = null)
            if (consulta is Resultado.Exito) {
                val publicada = verificarYAnalizar(consulta.valor, ahoraSeg)
                if (publicada != null) {
                    return evaluarPublicada(publicada, ahoraEpochMs)
                }
            }
        }
        return EstadoActualizacion.AlDia
    }

    override suspend fun recordarMasTarde(
        versionCodigo: Int,
        ahoraEpochMs: Long,
    ) {
        recordatorioRepo.guardar(ReglaRecordatorioActualizacion.posponer(versionCodigo, ahoraEpochMs))
    }

    private fun verificarYAnalizar(
        respuesta: RespuestaRemotaFeed,
        ahoraSeg: Long,
    ): VersionPublicada? {
        val contenido = respuesta as? RespuestaRemotaFeed.Contenido ?: return null
        val firma = (DecodificadorFirmaBase64.decodificar(contenido.firmaBase64) as? Resultado.Exito)?.valor
        val kid = if (firma != null) claves.verificarSobreBytes(contenido.bytesJson, firma) else null
        val publicada =
            if (kid != null) {
                (AnalizadorDeVersionFirmada.analizar(contenido.bytesJson, ahoraSeg) as? Resultado.Exito)?.valor
            } else {
                null
            }
        return publicada?.takeIf { it.kid == kid }
    }

    private fun evaluarPublicada(
        publicada: VersionPublicada,
        ahoraEpochMs: Long,
    ): EstadoActualizacion {
        val hayNueva =
            VersionSemantica.hayActualizacion(
                actualNombre = versionActualNombre,
                actualCodigo = versionActualCodigo,
                remotaNombre = publicada.versionName,
                remotoCodigo = publicada.versionCode,
            )
        if (!hayNueva) return EstadoActualizacion.AlDia
        val mostrar =
            ReglaRecordatorioActualizacion.debeMostrarAviso(
                versionCodigoDisponible = publicada.versionCode,
                critica = publicada.critica,
                recordatorio = recordatorioRepo.leer(),
                ahoraEpochMs = ahoraEpochMs,
            )
        return if (mostrar) {
            EstadoActualizacion.Disponible(
                versionCodigo = publicada.versionCode,
                versionNombre = publicada.versionName,
                notas = publicada.notas,
                urlDescarga = publicada.urlDescarga,
                sha256Apk = publicada.sha256Apk,
                critica = publicada.critica,
            )
        } else {
            EstadoActualizacion.AlDia
        }
    }
}
