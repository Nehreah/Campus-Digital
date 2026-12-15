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
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
    private val claves: ClavesPublicasFeed?,
    private val origenes: List<OrigenDeHorario>,
    private val leerRespaldoApk: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    private val leerPaqueteApk: (suspend (PeriodoAcademico) -> Resultado<PaqueteDeHorario>)? = null,
) {
    val actualizacionDisponible: Boolean get() = claves != null && origenes.isNotEmpty()
    private val mutex = Mutex()

    suspend fun sincronizar(periodo: PeriodoAcademico): Resultado<PaqueteDeHorario> =
        withContext(Dispatchers.IO) { mutex.withLock { sincronizarInterno(periodo) } }

    private suspend fun sincronizarInterno(periodo: PeriodoAcademico): Resultado<PaqueteDeHorario> {
        val clavesLocales = claves
        if (clavesLocales == null || origenes.isEmpty()) return Resultado.Fallo(errorHorario("horario_sin_origen", "La actualización remota de horarios todavía no está configurada."))
        val previo = cache.leerUltimoValido(periodo, clavesLocales)
        val baseApk = leerPaqueteApk?.invoke(periodo)?.let { (it as? Resultado.Exito)?.valor }
        val previoVigente = previo?.takeIf { baseApk == null || it.paquete.version > baseApk.version || (it.paquete.version == baseApk.version && it.paquete.sha256 == baseApk.sha256) }
        var ultimoError: ErrorDeOperacion? = null
        for (origen in origenes) {
            val consulta =
                fuente.consultarFeed(
                    origen.urlManifiesto(periodo),
                    origen.urlFirma(periodo),
                    previoVigente?.takeIf { it.origen == origen.urlBase }?.etag,
                )
            when (consulta) {
                is Resultado.Fallo -> ultimoError = consulta.error
                is Resultado.Exito -> {
                    val res = procesarRespuesta(periodo, origen, consulta.valor, previoVigente, baseApk)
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
        return withContext(Dispatchers.IO) {
            val local = claves?.let { cache.leerUltimoValido(periodo,it) }
            val base = leerPaqueteApk?.invoke(periodo)?.let { (it as? Resultado.Exito)?.valor }
            if (local != null && (base == null || local.paquete.version > base.version ||
                    (local.paquete.version == base.version && local.paquete.sha256 == base.sha256))) Resultado.Exito(local.paquete.bloques)
            else if (base != null) Resultado.Exito(base.bloques) else leerRespaldoApk(periodo)
        }
    }

    suspend fun descripcionLocal(periodo: PeriodoAcademico): String? = withContext(Dispatchers.IO) {
        val local = claves?.let { cache.leerUltimoValido(periodo,it) }
        val base = leerPaqueteApk?.invoke(periodo)?.let { (it as? Resultado.Exito)?.valor }
        if (local != null && (base == null || local.paquete.version > base.version ||
                (local.paquete.version == base.version && local.paquete.sha256 == base.sha256))) {
            if (local.recuperado) "Copia de respaldo recuperada · versión ${local.paquete.version}. Comprueba si hay una actualización."
            else "Horario guardado · versión ${local.paquete.version}"
        } else base?.let { "Horario incluido en la aplicación · versión ${it.version}" }
    }

    suspend fun estadoLocal(periodo: PeriodoAcademico): EstadoCacheHorario? =
        withContext(Dispatchers.IO) { claves?.let { cache.leerUltimoValido(periodo,it) } }

    private suspend fun procesarRespuesta(
        periodo: PeriodoAcademico,
        origen: OrigenDeHorario,
        respuesta: RespuestaRemotaFeed,
        previo: EstadoCacheHorario?,
        baseApk: PaqueteDeHorario?,
    ): Resultado<PaqueteDeHorario> =
        when (respuesta) {
            is RespuestaRemotaFeed.SinCambios ->
                if (previo != null && previo.origen == origen.urlBase && previo.etag != null) {
                    Resultado.Exito(previo.paquete)
                } else {
                    Resultado.Fallo(errorHorario("horario_sin_cache", "Respuesta 304 sin paquete previo."))
                }
            is RespuestaRemotaFeed.Contenido -> descargarYValidar(periodo, origen, respuesta, previo, baseApk)
        }

    private suspend fun descargarYValidar(
        periodo: PeriodoAcademico,
        origen: OrigenDeHorario,
        contenido: RespuestaRemotaFeed.Contenido,
        previo: EstadoCacheHorario?,
        baseApk: PaqueteDeHorario?,
    ): Resultado<PaqueteDeHorario> {
        val firmaError = verificarFirmaManifiesto(contenido.bytesJson, contenido.firmaBase64)
        if (firmaError != null) return firmaError
        val descargaTabla = fuente.descargarArchivo(origen.urlTabla(periodo), TAMANO_MAXIMO_TABLA_BYTES)
        return when (descargaTabla) {
            is Resultado.Fallo -> descargaTabla
            is Resultado.Exito -> validarYGuardarPaquete(periodo, contenido, descargaTabla.valor, previo, origen.urlBase, baseApk)
        }
    }

    private fun verificarFirmaManifiesto(
        bytesManifiesto: ByteArray,
        firmaBase64: String,
    ): Resultado.Fallo? {
        val dec = DecodificadorFirmaBase64.decodificar(firmaBase64)
        if (dec is Resultado.Fallo) return dec
        val firma = (dec as Resultado.Exito).valor
        return if (claves?.verificarSobreBytes(bytesManifiesto, firma) == null) {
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
        origen: String,
        baseApk: PaqueteDeHorario?,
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
                baseApk != null && (paquete.version < baseApk.version ||
                    (paquete.version == baseApk.version && paquete.sha256 != baseApk.sha256)) ->
                    errorHorario("horario_version_apk", "El paquete no supera o no coincide con la versión incluida.")
                previo != null && paquete.version < previo.paquete.version ->
                    errorHorario("horario_version_obsoleta", "No se admite retroceder de versión.")
                previo != null && paquete.version == previo.paquete.version && paquete.sha256 != previo.paquete.sha256 ->
                    errorHorario("horario_version_conflictiva", "La misma versión contiene bloques distintos.")
                else -> null
            }
        if (errorRegla != null) return Resultado.Fallo(errorRegla)
        try {
            cache.guardarValido(periodo, contenido.bytesJson, contenido.firmaBase64, bytesTabla, contenido.etag, origen)
        } catch (_: IOException) {
            return Resultado.Fallo(errorHorario("horario_almacenamiento", "No se pudo instalar; se conserva la versión anterior."))
        } catch (_: SecurityException) {
            return Resultado.Fallo(errorHorario("horario_almacenamiento", "No se pudo instalar; se conserva la versión anterior."))
        } catch (_: IllegalArgumentException) {
            return Resultado.Fallo(errorHorario("horario_metadatos_invalidos", "Metadatos del paquete demasiado grandes."))
        }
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
