package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.IdMemoria

/** Las piezas disponibles se resuelven contra el catálogo autorizado y capítulos públicos. */
data class PiezaArchivoVivo(val clave: ClaveContenidoMemoria, val titulo: String, val contexto: String)
data class PiezaColeccionada(val pieza: PiezaArchivoVivo, val hallazgo: Boolean, val favorita: Boolean)
enum class CriterioSelloArchivo(val id: IdMemoria, val titulo: String, val descripcion: String) {
    ARCHIVO(IdMemoria("sello_archivo_primer_hallazgo"), "Primer hallazgo", "Marcar voluntariamente un acontecimiento autorizado como explorado."),
    LECTURA(IdMemoria("sello_archivo_primera_lectura"), "Lectura crítica", "Marcar voluntariamente un capítulo como leído."),
    CRUCE(IdMemoria("sello_archivo_cruce"), "Memoria y lectura", "Registrar un acontecimiento y un capítulo de lectura."),
}
data class EstadoSelloArchivo(val criterio: CriterioSelloArchivo, val obtenido: Boolean, val elegible: Boolean)
data class ArchivoVivo(val piezas: List<PiezaColeccionada>, val sellos: List<EstadoSelloArchivo>)

/** No crea registros ni desbloquea contenido. Las referencias retiradas nunca se resuelven. */
fun construirArchivoVivo(disponibles: List<PiezaArchivoVivo>, progreso: ProgresoMemoria): ArchivoVivo {
    val explorados = progreso.exploraciones.map { it.contenido }.toSet()
    val favoritos = progreso.marcadores.map { it.contenido }.toSet()
    val piezas = disponibles.groupBy { it.clave }.values.mapNotNull { grupo ->
        grupo.distinct().singleOrNull()?.takeIf { it.titulo.isNotBlank() }
    }.mapNotNull { pieza ->
        val hallazgo = pieza.clave in explorados
        val favorita = pieza.clave in favoritos
        if (hallazgo || favorita) PiezaColeccionada(pieza, hallazgo, favorita) else null
    }.sortedWith(compareBy<PiezaColeccionada> { it.pieza.clave.tipo.name }.thenBy { it.pieza.titulo.lowercase() }.thenBy { it.pieza.clave.id.valor })
    val tipos = piezas.filter { it.hallazgo }.map { it.pieza.clave.tipo }.toSet()
    val evento = TipoContenidoMemoria.ACONTECIMIENTO in tipos
    val lectura = TipoContenidoMemoria.LECTURA in tipos
    val sellos = CriterioSelloArchivo.entries.map { criterio ->
        val obtenido = progreso.sellos.any { it.id == criterio.id }
        val cumple = when (criterio) {
            CriterioSelloArchivo.ARCHIVO -> evento
            CriterioSelloArchivo.LECTURA -> lectura
            CriterioSelloArchivo.CRUCE -> evento && lectura
        }
        EstadoSelloArchivo(criterio, obtenido, cumple && !obtenido)
    }
    return ArchivoVivo(piezas, sellos)
}

/** Revalida el progreso actual antes de solicitar el sello; la escritura SQL es idempotente. */
suspend fun reclamarSelloArchivo(repositorio: RepositorioProgresoMemoria, disponibles: List<PiezaArchivoVivo>, id: IdMemoria, instante: Long): Boolean {
    validarInstanteMemoria(instante)
    val estado = construirArchivoVivo(disponibles, repositorio.obtener()).sellos.singleOrNull { it.criterio.id == id }
    if (estado?.elegible != true) return false
    repositorio.otorgar(SelloMemoria(id, instante))
    return true
}
