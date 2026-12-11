package com.campusdigital.platform.notifications

import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioPendiente
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HorasDeRecordatorioTest {
    private val recordatorio =
        RecordatorioPendiente("tarea-1", "2026-12-11T02:00", RecordatorioDeTarea.UN_DIA_ANTES, null, "II-2026")

    @Test
    fun `interpreta los avisos relativos en Bogota aunque crucen la medianoche`() {
        val entrega = milisegundos("2026-12-11T07:00:00Z")
        assertEquals(
            HorasDeRecordatorio(milisegundos("2026-12-10T07:00:00Z"), entrega),
            calcularHoras(recordatorio),
        )
        assertEquals(
            HorasDeRecordatorio(milisegundos("2026-12-11T04:00:00Z"), entrega),
            calcularHoras(recordatorio.copy(antelacion = RecordatorioDeTarea.TRES_HORAS_ANTES)),
        )
    }

    @Test
    fun `un aviso personalizado necesita una fecha valida anterior a la entrega`() {
        val personalizado = recordatorio.copy(antelacion = RecordatorioDeTarea.PERSONALIZADO)
        assertNull(calcularHoras(personalizado))
        assertNull(calcularHoras(personalizado.copy(fechaPersonalizada = "2026-11-31T00:00")))
        assertNull(calcularHoras(personalizado.copy(fechaPersonalizada = recordatorio.entrega)))
        assertEquals(
            HorasDeRecordatorio(milisegundos("2026-12-11T05:00:00Z"), milisegundos("2026-12-11T07:00:00Z")),
            calcularHoras(personalizado.copy(fechaPersonalizada = "2026-12-11T00:00")),
        )
    }

    @Test
    fun `ninguno no produce una alarma`() {
        assertNull(calcularHoras(recordatorio.copy(antelacion = RecordatorioDeTarea.NINGUNO)))
    }

    private fun milisegundos(texto: String): Long = Instant.parse(texto).toEpochMilli()
}
