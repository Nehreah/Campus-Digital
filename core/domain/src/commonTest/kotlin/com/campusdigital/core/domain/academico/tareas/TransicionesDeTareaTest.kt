package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** Pruebas de las transiciones de estado (plan 6.6 y 8.5.3). */
class TransicionesDeTareaTest {
    @Test
    fun `iniciar deja la tarea en curso`() {
        val tarea = tarea()

        val resultado = assertIs<Resultado.Exito<Tarea>>(TransicionesDeTarea.iniciar(tarea))

        assertEquals(EstadoDeTarea.EN_CURSO, resultado.valor.estado)
        assertNull(resultado.valor.fechaEntregaReal)
    }

    @Test
    fun `marcar entregada guarda la fecha real`() {
        val tarea = tarea(estado = EstadoDeTarea.EN_CURSO)

        val resultado =
            assertIs<Resultado.Exito<Tarea>>(
                TransicionesDeTarea.marcarEntregada(tarea, "2026-12-14T18:30"),
            )

        assertEquals(EstadoDeTarea.ENTREGADA, resultado.valor.estado)
        assertEquals("2026-12-14T18:30", resultado.valor.fechaEntregaReal)
    }

    @Test
    fun `reabrir vuelve a pendiente y borra la fecha real`() {
        val entregada =
            tarea(
                estado = EstadoDeTarea.ENTREGADA,
                fechaEntregaReal = "2026-12-14T18:30",
            )

        val resultado = assertIs<Resultado.Exito<Tarea>>(TransicionesDeTarea.reabrir(entregada))

        assertEquals(EstadoDeTarea.PENDIENTE, resultado.valor.estado)
        assertNull(resultado.valor.fechaEntregaReal)
    }

    @Test
    fun `una tarea entregada no se puede iniciar sin revertir`() {
        val fallo =
            assertIs<Resultado.Fallo>(
                TransicionesDeTarea.iniciar(tarea(estado = EstadoDeTarea.ENTREGADA)),
            )

        assertEquals("tarea_entregada", fallo.error.codigo)
    }

    @Test
    fun `una fecha real invalida no se guarda`() {
        val fallo =
            assertIs<Resultado.Fallo>(
                TransicionesDeTarea.marcarEntregada(tarea(), "2026-12-14"),
            )

        assertEquals("fecha_real_invalida", fallo.error.codigo)
    }

    @Test
    fun `una tarea archivada es de solo lectura`() {
        val archivada = tarea(archivada = true)

        assertEquals(
            "tarea_archivada",
            assertIs<Resultado.Fallo>(TransicionesDeTarea.iniciar(archivada)).error.codigo,
        )
        assertEquals(
            "tarea_archivada",
            assertIs<Resultado.Fallo>(
                TransicionesDeTarea.marcarEntregada(archivada, "2026-12-14T18:30"),
            ).error.codigo,
        )
        assertEquals(
            "tarea_archivada",
            assertIs<Resultado.Fallo>(TransicionesDeTarea.reabrir(archivada)).error.codigo,
        )
    }

    private fun tarea(
        estado: EstadoDeTarea = EstadoDeTarea.PENDIENTE,
        fechaEntregaReal: String? = null,
        archivada: Boolean = false,
    ): Tarea =
        Tarea(
            id = "tarea-1",
            periodo = periodo,
            codigo = "402181M",
            grupo = "01",
            titulo = "Taller de prueba",
            fechaEntrega = "2026-12-15T23:59",
            estado = estado,
            fechaEntregaReal = fechaEntregaReal,
            archivada = archivada,
        )

    private companion object {
        val periodo =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
    }
}
