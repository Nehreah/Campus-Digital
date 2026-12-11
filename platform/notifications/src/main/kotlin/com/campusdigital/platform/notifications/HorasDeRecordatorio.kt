package com.campusdigital.platform.notifications

import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioPendiente
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

/** Instantes de aviso y entrega en milisegundos Unix, interpretados en America/Bogota. */
internal data class HorasDeRecordatorio(
    val aviso: Long,
    val entrega: Long,
)

internal fun calcularHoras(recordatorio: RecordatorioPendiente): HorasDeRecordatorio? {
    val entrega = leerFecha(recordatorio.entrega) ?: return null
    val aviso =
        when (recordatorio.antelacion) {
            RecordatorioDeTarea.NINGUNO -> null
            RecordatorioDeTarea.TRES_HORAS_ANTES -> entrega.minusHours(3)
            RecordatorioDeTarea.UN_DIA_ANTES -> entrega.minusDays(1)
            RecordatorioDeTarea.PERSONALIZADO -> recordatorio.fechaPersonalizada?.let(::leerFecha)
        }
    return aviso?.takeIf { it < entrega }?.let { HorasDeRecordatorio(milisegundos(it), milisegundos(entrega)) }
}

private val zonaDeTareas = ZoneId.of("America/Bogota")

private fun milisegundos(fecha: LocalDateTime): Long = fecha.atZone(zonaDeTareas).toInstant().toEpochMilli()

private fun leerFecha(texto: String): LocalDateTime? =
    try {
        LocalDateTime.parse(texto)
    } catch (_: DateTimeParseException) {
        null
    }
