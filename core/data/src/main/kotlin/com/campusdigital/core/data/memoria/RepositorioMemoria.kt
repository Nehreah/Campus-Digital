package com.campusdigital.core.data.memoria

import com.campusdigital.core.domain.memoria.ValidadorCatalogoMemoria
import com.campusdigital.core.domain.memoria.ordenCronologicoMemoria
import com.campusdigital.core.model.memoria.*
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface EstadoCatalogoMemoria {
    data object Cargando : EstadoCatalogoMemoria
    data class Disponible(val catalogo: CatalogoMemoria, val desdeCache: Boolean, val aviso: String? = null) : EstadoCatalogoMemoria
    data class Error(val mensaje: String) : EstadoCatalogoMemoria
}

interface AlmacenCatalogoMemoria {
    fun catalogoTemporal(): CatalogoMemoria? = null
    fun excluidosTemporales(): Set<String> = emptySet()
    fun leerEmpaquetado(): ByteArray
    fun leerCache(): ByteArray?
    fun guardarCache(bytes: ByteArray)
}

/** No hay red ni importación externa; las únicas entradas son el asset y la caché privada. */
class RepositorioMemoria(
    private val almacen: AlmacenCatalogoMemoria,
    private val decodificar: (ByteArray) -> CatalogoMemoria = DecodificadorMemoria::leer,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    private data class Version(val bytes: ByteArray, val catalogo: CatalogoMemoria)
    private val mutex = Mutex()
    private val mutable = MutableStateFlow<EstadoCatalogoMemoria>(EstadoCatalogoMemoria.Cargando)
    val estado: StateFlow<EstadoCatalogoMemoria> = mutable.asStateFlow()

    suspend fun cargar() = withContext(io) {
        mutex.withLock {
            val temporal = intentar { almacen.catalogoTemporal() }
            if (temporal != null) {
                val ocultos = almacen.excluidosTemporales()
                val ids = temporal.acontecimientos.filterNot { it.id.valor in ocultos }.map { it.id }.toSet()
                val hechos = temporal.afirmaciones.filter { it.acontecimientoId in ids }
                val hechosIds = hechos.map { it.id }.toSet()
                val evidencias = temporal.evidencias.filter { it.afirmacionId in hechosIds }
                val vinculos = temporal.vinculosConceptos.filter { it.acontecimientoId in ids && it.afirmacionId in hechosIds }
                val conceptos = temporal.conceptos.filter { c -> vinculos.any { it.conceptoId == c.id } }
                val fuentes = evidencias.map { it.fuenteId }.toSet() + conceptos.map { it.fuenteId }
                val filtrado = temporal.copy(acontecimientos = temporal.acontecimientos.filter { it.id in ids },
                    afirmaciones = hechos, evidencias = evidencias, fuentes = temporal.fuentes.filter { it.id in fuentes },
                    conceptos = conceptos, vinculosConceptos = vinculos, alias = temporal.alias.filter { it.destino in ids },
                    medios = emptyList(), lugares = emptyList(), vinculosLugares = emptyList(), relaciones = emptyList())
                mutable.value = EstadoCatalogoMemoria.Disponible(filtrado, false,
                    "Versión temporal de revisión editorial; no es una publicación definitiva.")
                return@withLock
            }
            val anterior = mutable.value as? EstadoCatalogoMemoria.Disponible
            val cache = leer(almacen::leerCache)
            val asset = leer(almacen::leerEmpaquetado)
            val resultado = when {
                asset != null && (cache == null || asset.catalogo.revisionContenido >= cache.catalogo.revisionContenido) -> {
                    val conflicto = cache != null && cache.catalogo.revisionContenido == asset.catalogo.revisionContenido && !cache.bytes.contentEquals(asset.bytes)
                    val guardado = intentar { almacen.guardarCache(asset.bytes); true } == true
                    EstadoCatalogoMemoria.Disponible(asset.catalogo, false, when {
                        conflicto -> "La versión empaquetada sustituyó una copia local inconsistente."
                        !guardado -> "No se pudo guardar la copia local."
                        else -> null
                    })
                }
                cache != null -> EstadoCatalogoMemoria.Disponible(cache.catalogo, true,
                    if (asset == null) "Se recuperó el último catálogo válido." else "Se conservó una versión local más reciente.")
                anterior != null -> anterior.copy(aviso = "Se conservó el catálogo válido en memoria.")
                else -> EstadoCatalogoMemoria.Error("No hay un catálogo de Memoria válido disponible.")
            }
            mutable.value = resultado
        }
    }
    private fun leer(origen: () -> ByteArray?): Version? = intentar {
        val bytes = origen() ?: return@intentar null
        require(bytes.size in 1..DecodificadorMemoria.MAX_BYTES)
        val c = decodificar(bytes)
        require(ValidadorCatalogoMemoria.validar(c, paraPublicacion = true).isEmpty())
        Version(bytes, c)
    }
    private inline fun <T> intentar(bloque: () -> T): T? = try { bloque() }
    catch (e: CancellationException) { throw e }
    catch (_: Exception) { null }
}

data class FiltroMemoria(val texto: String = "", val territorio: TerritorioMemoria? = null,
    val desde: Int? = null, val hasta: Int? = null, val concepto: IdMemoria? = null) {
    init {
        require(desde == null || desde in 1..9999)
        require(hasta == null || hasta in 1..9999)
        require(desde == null || hasta == null || desde <= hasta)
    }
}

internal fun normalizarMemoria(texto: String): String = Normalizer.normalize(texto.lowercase(Locale.ROOT), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").replace(Regex("[^\\p{L}\\p{N}]+"), " ").trim()

/** Todos los términos deben aparecer. El año desconocido no se inventa; el intervalo se solapa. */
fun CatalogoMemoria.buscar(filtro: FiltroMemoria = FiltroMemoria()): List<AcontecimientoMemoria> {
    val terminos = normalizarMemoria(filtro.texto.take(256)).split(' ').filter { it.isNotEmpty() }
    val hechos = afirmaciones.filter { it.revision.estado == EstadoEditorial.APROBADO }.groupBy { it.acontecimientoId }
    val temas = vinculosConceptos.filter { it.revision.estado == EstadoEditorial.APROBADO }.groupBy { it.acontecimientoId }
    val conceptosPublicos = conceptos.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    return acontecimientos.asSequence().filter { e ->
        e.revision.estado == EstadoEditorial.APROBADO && (filtro.territorio == null || e.territorio == filtro.territorio) &&
            (filtro.concepto == null || (filtro.concepto in conceptosPublicos && temas[e.id].orEmpty().any { it.conceptoId == filtro.concepto })) &&
            ((filtro.desde == null && filtro.hasta == null) || (e.fecha.inicio != null &&
                (filtro.hasta == null || e.fecha.inicio!!.anio <= filtro.hasta) &&
                (filtro.desde == null || (e.fecha.fin ?: e.fecha.inicio)!!.anio >= filtro.desde))) &&
            normalizarMemoria(listOf(e.titulo, e.pais.orEmpty(), e.fecha.etiqueta, hechos[e.id].orEmpty().joinToString(" ") { it.texto },
                temas[e.id].orEmpty().mapNotNull { conceptosPublicos[it.conceptoId]?.titulo }.joinToString(" ")).joinToString(" "))
                .let { texto -> terminos.all { it in texto } }
    }.sortedWith(ordenCronologicoMemoria).toList()
}
