package com.campusdigital.core.data.horario

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.core.domain.academico.horario.PaqueteDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.network.feed.DecodificadorFirmaBase64
import com.campusdigital.core.network.feed.FuenteRemotaFeed
import com.campusdigital.core.network.feed.RespuestaRemotaFeed

/** Origen HTTPS que aloja los paquetes firmados de horario por periodo. */
data class OrigenDeHorario(
    val urlBase: String,
) {
    fun urlManifiesto(periodo: PeriodoAcademico): String =
        "${urlBase.trimEnd('/')}/horarios/${periodo.clave}/manifiesto.json"

    fun urlFirma(periodo: PeriodoAcademico): String =
        "${urlBase.trimEnd('/')}/horarios/${periodo.clave}/manifiesto.json.sig"

    fun urlTabla(periodo: PeriodoAcademico): String = "${urlBase.trimEnd('/')}/horarios/${periodo.clave}/bloques.json"
}

/**
 * Sincroniza paquetes de horario firmados con Ed25519 y SHA-256 sobre
 * `bloques.json`, conservando caché local válida y copia de respaldo del APK
 * (plan 9.7).
 */
class SincronizadorDeHorario(
    private val fuente: FuenteRemotaFeed,
    private val cache: CacheHorarioFirmado,
    private val claves: ClavesPublicasFeed,
    private val origenes: List<OrigenDeHorario>,
    private val leerRespaldoApk: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
) {
    init {
        require(origenes.isNotEmpty()) { "Debe configurarse al menos un origen para los horarios." }
    }

    suspend fun sincronizar(periodo: PeriodoAcademico): Resultado<PaqueteDeHorario> {
        val previo = cache.leerUltimoValido(periodo, claves)
        var ultimoError: ErrorDeOperacion? = null
        for (origen in origenes) {
            val consulta =
                fuente.consultarFeed(
                    origen.urlManifiesto(periodo),
                    origen.urlFirma(periodo),
                    previo?.etag,
                )
            when (consulta) {
                is Resultado.Fallo -> ultimoError = consulta.error
                is Resultado.Exito -> {
                    val res = procesarRespuesta(periodo, origen, consulta.valor, previo)
                    if (res is Resultado.Exito) return res
                    ultimoError = (res as Resultado.Fallo).error
                }
            }
        }
        return Resultado.Fallo(ultimoError ?: errorHorario("horario_sin_origen", "No se pudo actualizar el horario."))
    }

    /**
     * Obtiene los bloques del periodo desde la caché firmada local o la copia
     * incluida en el APK; opcionalmente intenta refrescar antes desde la red.
     */
    suspend fun obtenerConRespaldo(
        periodo: PeriodoAcademico,
        intentarRed: Boolean = false,
    ): Resultado<List<BloqueHorario>> {
        if (intentarRed) {
            val remoto = sincronizar(periodo)
            if (remoto is Resultado.Exito) return Resultado.Exito(remoto.valor.bloques)
        }
        cache.leerUltimoValido(periodo, claves)?.let { return Resultado.Exito(it.paquete.bloques) }
        return leerRespaldoApk(periodo)
    }

    private suspend fun procesarRespuesta(
        periodo: PeriodoAcademico,
        origen: OrigenDeHorario,
        respuesta: RespuestaRemotaFeed,
        previo: EstadoCacheHorario?,
    ): Resultado<PaqueteDeHorario> =
        when (respuesta) {
            is RespuestaRemotaFeed.SinCambios ->
                if (previo != null) {
                    Resultado.Exito(previo.paquete)
                } else {
                    Resultado.Fallo(errorHorario("horario_sin_cache", "Respuesta 304 sin paquete previo."))
                }
            is RespuestaRemotaFeed.Contenido -> descargarYValidar(periodo, origen, respuesta, previo)
        }

    private suspend fun descargarYValidar(
        periodo: PeriodoAcademico,
        origen: OrigenDeHorario,
        contenido: RespuestaRemotaFeed.Contenido,
        previo: EstadoCacheHorario?,
    ): Resultado<PaqueteDeHorario> {
        val firmaError = verificarFirmaManifiesto(contenido.bytesJson, contenido.firmaBase64)
        if (firmaError != null) return firmaError
        val descargaTabla = fuente.descargarArchivo(origen.urlTabla(periodo), TAMANO_MAXIMO_TABLA_BYTES)
        return when (descargaTabla) {
            is Resultado.Fallo -> descargaTabla
            is Resultado.Exito -> validarYGuardarPaquete(periodo, contenido, descargaTabla.valor, previo)
        }
    }

    private fun verificarFirmaManifiesto(
        bytesManifiesto: ByteArray,
        firmaBase64: String,
    ): Resultado.Fallo? {
        val dec = DecodificadorFirmaBase64.decodificar(firmaBase64)
        if (dec is Resultado.Fallo) return dec
        val firma = (dec as Resultado.Exito).valor
        return if (claves.verificarSobreBytes(bytesManifiesto, firma) == null) {
            Resultado.Fallo(errorHorario("horario_firma_invalida", "La firma del paquete de horario es inválida."))
        } else {
            null
        }
    }

    private fun validarYGuardarPaquete(
        periodo: PeriodoAcademico,
        contenido: RespuestaRemotaFeed.Contenido,
        bytesTabla: ByteArray,
        previo: EstadoCacheHorario?,
    ): Resultado<PaqueteDeHorario> {
        val lectura =
            LectorDePaqueteHorario.leer(
                contenido.bytesJson.decodeToString(),
                bytesTabla.decodeToString(),
            )
        if (lectura is Resultado.Fallo) return lectura
        val paquete = (lectura as Resultado.Exito).valor
        val shaDeclarado = paquete.sha256
        val errorRegla =
            when {
                paquete.periodo != periodo ->
                    errorHorario("horario_otro_periodo", "El paquete pertenece a otro periodo.")
                shaDeclarado == null || CacheArchivosFeed.sha256Hex(bytesTabla) != shaDeclarado ->
                    errorHorario("horario_hash_invalido", "La tabla bloques.json fue alterada.")
                previo != null && paquete.version < previo.paquete.version ->
                    errorHorario("horario_version_obsoleta", "No se admite retroceder de versión.")
                else -> null
            }
        if (errorRegla != null) return Resultado.Fallo(errorRegla)
        cache.guardarValido(periodo, contenido.bytesJson, contenido.firmaBase64, bytesTabla, contenido.etag)
        return Resultado.Exito(paquete)
    }

    private fun errorHorario(
        codigo: String,
        mensaje: String,
    ): ErrorDeOperacion = ErrorDeOperacion(codigo = codigo, mensaje = mensaje)

    companion object {
        const val TAMANO_MAXIMO_TABLA_BYTES = 2 * 1024 * 1024
    }
}
