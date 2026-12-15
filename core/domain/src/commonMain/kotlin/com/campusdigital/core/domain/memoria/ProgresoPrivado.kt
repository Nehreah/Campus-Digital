package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.IdMemoria

/** Solo identificadores estables y métricas mínimas; nunca respuestas libres ni telemetría. */
enum class TipoContenidoMemoria { ACONTECIMIENTO, LECTURA }
data class ClaveContenidoMemoria(val id: IdMemoria, val tipo: TipoContenidoMemoria)
fun validarInstanteMemoria(instante: Long) { require(instante in 0L..253402300799999L) }
data class ExploracionMemoria(val contenido: ClaveContenidoMemoria, val primera: Long, val ultima: Long) {
    init { validarInstanteMemoria(primera); validarInstanteMemoria(ultima); require(primera <= ultima) }
}
data class MarcadorMemoria(val contenido: ClaveContenidoMemoria, val creado: Long) {
    init { validarInstanteMemoria(creado) }
}
data class IntentoMemoria(val id: IdMemoria, val actividad: IdMemoria, val realizado: Long, val aciertos: Int, val total: Int) {
    init { validarInstanteMemoria(realizado); require(total in 1..1000 && aciertos in 0..total) }
}
data class SelloMemoria(val id: IdMemoria, val obtenido: Long) {
    init { validarInstanteMemoria(obtenido) }
}
data class ProgresoMemoria(
    val exploraciones: List<ExploracionMemoria> = emptyList(),
    val marcadores: List<MarcadorMemoria> = emptyList(),
    val intentos: List<IntentoMemoria> = emptyList(),
    val sellos: List<SelloMemoria> = emptyList(),
)
interface RepositorioProgresoMemoria {
    suspend fun obtener(): ProgresoMemoria
    suspend fun explorar(contenido: ClaveContenidoMemoria, instante: Long)
    suspend fun marcar(contenido: ClaveContenidoMemoria, activo: Boolean, instante: Long)
    /** Repetir el mismo ID es idempotente; una carga diferente con el mismo ID se rechaza. */
    suspend fun registrar(intento: IntentoMemoria)
    suspend fun otorgar(sello: SelloMemoria)
    suspend fun borrar()
}
