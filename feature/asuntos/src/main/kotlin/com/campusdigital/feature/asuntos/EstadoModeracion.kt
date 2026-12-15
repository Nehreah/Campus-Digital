package com.campusdigital.feature.asuntos

/** Reloj monotónico inyectado por el consumidor; ninguna dependencia de Android. */
data class EstadoModeracion(
    val perfilMinutos: Int = 3,
    val pausaMs: Long = 180_000L,
    val venceEnMs: Long? = null,
    val turno: Int = 1,
    val cola: List<Int> = emptyList(),
    val proximoId: Int = 2,
) {
    fun restante(ahora: Long): Long =
        venceEnMs?.let { (it - ahora).coerceIn(0L, MAX_MS) } ?: pausaMs

    fun corriendo(ahora: Long): Boolean = venceEnMs != null && restante(ahora) > 0

    fun actualizar(ahora: Long): EstadoModeracion =
        if (venceEnMs != null && restante(ahora) == 0L) copy(pausaMs = 0, venceEnMs = null) else this

    fun iniciar(ahora: Long): EstadoModeracion {
        val estado = actualizar(ahora)
        if (estado.venceEnMs != null || estado.pausaMs == 0L) return estado
        return estado.copy(venceEnMs = ahora + estado.pausaMs)
    }

    fun pausar(ahora: Long): EstadoModeracion = copy(pausaMs = restante(ahora), venceEnMs = null)

    fun extender(ahora: Long): EstadoModeracion {
        val estado = actualizar(ahora)
        val nuevo = (estado.restante(ahora) + 30_000L).coerceAtMost(MAX_MS)
        return if (estado.venceEnMs != null) estado.copy(venceEnMs = ahora + nuevo)
        else estado.copy(pausaMs = nuevo)
    }

    fun elegirPerfil(minutos: Int, ahora: Long): EstadoModeracion {
        if (minutos !in PERFILES || corriendo(ahora)) return this
        return copy(perfilMinutos = minutos, pausaMs = minutos * 60_000L, venceEnMs = null)
    }

    fun reiniciar(): EstadoModeracion = copy(pausaMs = perfilMinutos * 60_000L, venceEnMs = null)

    fun agregar(): EstadoModeracion =
        if (cola.size >= MAX_COLA || proximoId == Int.MAX_VALUE) this
        else copy(cola = cola + proximoId, proximoId = proximoId + 1)

    fun quitar(id: Int): EstadoModeracion = copy(cola = cola.filterNot { it == id })

    /** Nunca avanza por agotamiento del reloj; la moderación confirma cada turno. */
    fun siguiente(): EstadoModeracion =
        if (cola.isEmpty()) this else reiniciar().copy(turno = cola.first(), cola = cola.drop(1))

    companion object {
        val PERFILES = listOf(1, 2, 3, 5)
        const val MAX_MS = 3_600_000L
        const val MAX_COLA = 100
    }
}

fun formatoModeracion(ms: Long): String {
    val segundos = (ms.coerceIn(0L, EstadoModeracion.MAX_MS) + 999L) / 1000L
    return "${(segundos / 60).toString().padStart(2, '0')}:${(segundos % 60).toString().padStart(2, '0')}"
}
