package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.ordenCronologicoMemoria
import com.campusdigital.core.model.memoria.*

/** Décadas de calendario; 0 representa únicamente los años 1–9, no un año histórico. */
sealed interface PeriodoCronologia {
    data object Todos : PeriodoCronologia
    data object SinFecha : PeriodoCronologia
    data class Decada(val inicio: Int) : PeriodoCronologia {
        init { require(inicio in 0..9990 && inicio % 10 == 0) }
    }
}

data class FiltrosCronologia(
    val territorio: TerritorioMemoria? = null,
    val periodo: PeriodoCronologia = PeriodoCronologia.Todos,
    val tema: IdMemoria? = null,
)

fun etiquetaPeriodoCronologia(periodo: PeriodoCronologia): String = when (periodo) {
    PeriodoCronologia.Todos -> "Todas las fechas"
    PeriodoCronologia.SinFecha -> "Sin fecha determinada"
    is PeriodoCronologia.Decada -> "${maxOf(1, periodo.inicio)}–${periodo.inicio + 9}"
}

private fun AcontecimientoMemoria.coincide(periodo: PeriodoCronologia): Boolean = when (periodo) {
    PeriodoCronologia.Todos -> true
    PeriodoCronologia.SinFecha -> fecha.inicio == null
    is PeriodoCronologia.Decada -> fecha.inicio?.let { inicio ->
        inicio.anio <= periodo.inicio + 9 && (fecha.fin ?: inicio).anio >= maxOf(1, periodo.inicio)
    } ?: false
}

private fun CatalogoMemoria.eventosPublicos() = acontecimientos.filter { it.revision.estado == EstadoEditorial.APROBADO }

/** Solo temas públicos vinculados a acontecimientos y afirmaciones públicas coherentes. */
private fun CatalogoMemoria.temasPorEvento(): Map<IdMemoria, Set<IdMemoria>> {
    val eventos = eventosPublicos().map { it.id }.toSet()
    val temas = conceptos.filter { it.revision.estado == EstadoEditorial.APROBADO }.map { it.id }.toSet()
    val afirmacionesPublicas = afirmaciones.filter { it.revision.estado == EstadoEditorial.APROBADO }.associateBy { it.id }
    return vinculosConceptos.asSequence().filter {
        it.revision.estado == EstadoEditorial.APROBADO && it.acontecimientoId in eventos && it.conceptoId in temas &&
            afirmacionesPublicas[it.afirmacionId]?.acontecimientoId == it.acontecimientoId
    }.groupBy { it.acontecimientoId }.mapValues { (_, vinculos) -> vinculos.map { it.conceptoId }.toSet() }
}

fun CatalogoMemoria.periodosCronologia(): List<PeriodoCronologia> {
    val eventos = eventosPublicos()
    val decadas = eventos.flatMap { e ->
        e.fecha.inicio?.let { i -> (i.anio / 10..(e.fecha.fin ?: i).anio / 10).map { PeriodoCronologia.Decada(it * 10) } }.orEmpty()
    }.distinct().sortedBy { it.inicio }
    return listOf(PeriodoCronologia.Todos) + decadas + if (eventos.any { it.fecha.inicio == null }) listOf(PeriodoCronologia.SinFecha) else emptyList()
}

fun CatalogoMemoria.temasCronologia(): List<ConceptoMemoria> {
    val ids = temasPorEvento().values.flatten().toSet()
    return conceptos.filter { it.id in ids }.sortedWith(compareBy<ConceptoMemoria> { it.titulo.lowercase() }.thenBy { it.id.valor })
}

fun CatalogoMemoria.cronologia(filtros: FiltrosCronologia = FiltrosCronologia()): List<AcontecimientoMemoria> {
    val temas = if (filtros.tema != null) temasPorEvento() else emptyMap()
    return eventosPublicos().filter { e ->
        (filtros.territorio == null || e.territorio == filtros.territorio) && e.coincide(filtros.periodo) &&
            (filtros.tema == null || filtros.tema in temas[e.id].orEmpty())
    }.sortedWith(ordenCronologicoMemoria)
}

/** La etiqueta editorial siempre se muestra literalmente; la precisión se indica por separado. */
fun descripcionPrecisionCronologia(fecha: FechaHistorica): String {
    val precision = when (fecha.precision) {
        PrecisionFecha.ANIO -> "Precisión: año"
        PrecisionFecha.MES -> "Precisión: mes"
        PrecisionFecha.DIA -> "Precisión: día"
        PrecisionFecha.INTERVALO -> "Intervalo histórico"
        PrecisionFecha.DESCONOCIDA -> "Fecha sin determinar"
    }
    return if (fecha.aproximada) "$precision · Fecha aproximada" else precision
}
