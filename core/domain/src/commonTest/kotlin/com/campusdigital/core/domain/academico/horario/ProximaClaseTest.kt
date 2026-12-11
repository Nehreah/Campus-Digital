package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.tiempo.MomentoLocal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Pruebas de la próxima clase de una tarjeta de tareas (plan 6.9). */
class ProximaClaseTest {
    @Test
    fun `elige la clase de hoy que aun no empieza`() {
        val proxima =
            ProximaClase.de(
                listOf(
                    bloque(DiaDeHorario.LUNES, 8, "402181M"),
                    bloque(DiaDeHorario.MIERCOLES, 9, "402182M"),
                    bloque(DiaDeHorario.MIERCOLES, 14, "402183M"),
                    bloque(DiaDeHorario.VIERNES, 7, "402184M"),
                ),
                ahora = miercoles(10, 30),
            )

        assertEquals("402183M", proxima?.codigo)
        assertEquals(DiaDeHorario.MIERCOLES, proxima?.dia)
    }

    @Test
    fun `una clase que empieza justo ahora sigue siendo la proxima`() {
        val proxima =
            ProximaClase.de(listOf(bloque(DiaDeHorario.MIERCOLES, 10, "402181M")), ahora = miercoles(10, 0))

        assertEquals("402181M", proxima?.codigo)
    }

    @Test
    fun `si la clase de hoy ya paso se elige la de la semana siguiente`() {
        val proxima =
            ProximaClase.de(
                listOf(
                    bloque(DiaDeHorario.MIERCOLES, 8, "402181M"),
                    bloque(DiaDeHorario.JUEVES, 7, "402182M"),
                ),
                ahora = miercoles(10, 30),
            )

        assertEquals("402182M", proxima?.codigo)
    }

    @Test
    fun `el domingo la proxima clase es el lunes`() {
        val proxima =
            ProximaClase.de(
                listOf(
                    bloque(DiaDeHorario.LUNES, 7, "402181M"),
                    bloque(DiaDeHorario.SABADO, 7, "402182M"),
                ),
                ahora = miercoles(12, 0).copy(indiceDia = 6, fechaHora = "2026-10-25T12:00"),
            )

        assertEquals("402181M", proxima?.codigo)
    }

    @Test
    fun `los bloques sin dia u hora no se eligen`() {
        assertNull(
            ProximaClase.de(
                listOf(
                    BloqueHorario(
                        periodo = PERIODO,
                        codigo = "990001C",
                        grupo = "01",
                        asignatura = "Trabajo de grado",
                        dia = null,
                        inicio = null,
                        fin = null,
                        edificio = null,
                        aula = null,
                        tipo = TipoDeBloqueHorario.SIN_HORARIO,
                    ),
                ),
                ahora = miercoles(10, 30),
            ),
        )
    }

    private fun miercoles(
        hora: Int,
        minuto: Int,
    ): MomentoLocal =
        MomentoLocal(
            fechaHora = "2026-10-21T${hora.toString().padStart(2, '0')}:${minuto.toString().padStart(2, '0')}",
            anio = 2026,
            mes = MesAcademico.OCTUBRE,
            indiceDia = 2,
            hora = hora,
            minuto = minuto,
        )

    private fun bloque(
        dia: DiaDeHorario,
        inicio: Int,
        codigo: String,
    ): BloqueHorario =
        BloqueHorario(
            periodo = PERIODO,
            codigo = codigo,
            grupo = "01",
            asignatura = "Asignatura $codigo",
            dia = dia,
            inicio = inicio,
            fin = inicio + 2,
            edificio = "E23",
            aula = "SALA 2",
            tipo = TipoDeBloqueHorario.AULA,
        )

    private companion object {
        val PERIODO =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
    }
}
