package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pruebas del conteo de tareas del semestre (plan 6.6 y 8.5.1). */
class TareasDelSemestreTest {
    @Test
    fun `las activas excluyen entregadas archivadas y canceladas`() {
        val resumen =
            TareasDelSemestre.resumen(
                tareas =
                    listOf(
                        tarea("pendiente", fecha = "2026-12-16T23:59"),
                        tarea("en-curso", fecha = "2026-12-20T10:00", estado = EstadoDeTarea.EN_CURSO),
                        tarea("vencida", fecha = "2026-12-01T23:59"),
                        tarea(
                            "entregada",
                            fecha = "2026-12-05T20:00",
                            estado = EstadoDeTarea.ENTREGADA,
                            fechaEntregaReal = "2026-12-05T20:00",
                        ),
                        tarea("archivada", fecha = "2026-12-10T23:59", archivada = true),
                        tarea("cancelada", codigo = "402182M", fecha = "2026-12-11T23:59"),
                        tarea("otra-asignatura", codigo = "402999M", fecha = "2026-12-09T23:59"),
                        tarea("otro-periodo", periodo = primeraMitad, fecha = "2026-05-09T23:59"),
                    ),
                matricula = matricula,
                ahora = AHORA,
            )

        assertEquals(listOf("vencida", "pendiente", "en-curso"), resumen.activas.map(Tarea::id))
        assertEquals(3, resumen.totalActivas)
        assertEquals(listOf("vencida"), resumen.vencidas.map(Tarea::id))
        assertEquals(listOf("entregada"), resumen.entregadas.map(Tarea::id))
        assertEquals(listOf("archivada"), resumen.archivadas.map(Tarea::id))
        assertEquals(listOf("cancelada"), resumen.deAsignaturaCancelada.map(Tarea::id))
        assertEquals(listOf("otra-asignatura"), resumen.sinAsignatura.map(Tarea::id))
        assertEquals("vencida", resumen.proximoVencimiento?.id)
    }

    @Test
    fun `una tarea entregada no vuelve a contar aunque su fecha ya paso`() {
        val entregada =
            tarea(
                "entregada",
                fecha = "2026-01-01T23:59",
                estado = EstadoDeTarea.ENTREGADA,
                fechaEntregaReal = "2026-01-01T20:00",
            )

        val resumen = TareasDelSemestre.resumen(listOf(entregada), matricula, AHORA)

        assertTrue(resumen.activas.isEmpty())
        assertTrue(resumen.vencidas.isEmpty())
        assertEquals(1, resumen.entregadas.size)
    }

    @Test
    fun `una vencida sin entregar sigue activa y se avisa como vencida`() {
        val vencida = tarea("vencida", fecha = "2026-12-15T11:59")

        val resumen = TareasDelSemestre.resumen(listOf(vencida), matricula, AHORA)

        assertEquals(1, resumen.totalActivas)
        assertEquals(1, resumen.totalVencidas)
        assertTrue(TareasDelSemestre.estaVencida(vencida, AHORA))
    }

    @Test
    fun `una entrega en el mismo instante no se considera vencida`() {
        val justoAhora = tarea("justo", fecha = AHORA)

        assertFalse(TareasDelSemestre.estaVencida(justoAhora, AHORA))
        assertTrue(TareasDelSemestre.resumen(listOf(justoAhora), matricula, AHORA).vencidas.isEmpty())
    }

    @Test
    fun `sin tareas activas no hay proximo vencimiento`() {
        val resumen = TareasDelSemestre.resumen(emptyList(), matricula, AHORA)

        assertEquals(0, resumen.totalActivas)
        assertNull(resumen.proximoVencimiento)
    }

    @Test
    fun `las activas se ordenan por fecha de entrega`() {
        val resumen =
            TareasDelSemestre.resumen(
                listOf(
                    tarea("tercera", fecha = "2026-12-30T23:59"),
                    tarea("primera", fecha = "2026-12-16T07:00"),
                    tarea("segunda", fecha = "2026-12-16T19:00"),
                ),
                matricula,
                AHORA,
            )

        assertEquals(listOf("primera", "segunda", "tercera"), resumen.activas.map(Tarea::id))
        assertEquals("primera", resumen.proximoVencimiento?.id)
    }

    @Suppress("LongParameterList")
    private fun tarea(
        id: String,
        codigo: String = "402181M",
        grupo: String = "01",
        fecha: String,
        estado: EstadoDeTarea = EstadoDeTarea.PENDIENTE,
        fechaEntregaReal: String? = null,
        archivada: Boolean = false,
        periodo: PeriodoAcademico = periodoActual,
    ): Tarea =
        Tarea(
            id = id,
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            titulo = "Tarea $id",
            fechaEntrega = fecha,
            estado = estado,
            fechaEntregaReal = fechaEntregaReal,
            archivada = archivada,
        )

    private fun asignatura(
        codigo: String,
        estado: EstadoAsignatura = EstadoAsignatura.CURSADA,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodoActual,
            codigo = codigo,
            grupo = "01",
            nombre = "Asignatura $codigo",
            creditos = 3,
            estado = estado,
        )

    private val matricula =
        MatriculaSemestre(
            periodo = periodoActual,
            programa = ProgramaAcademico("4021", "Psicología"),
            asignaturas =
                listOf(
                    asignatura("402181M"),
                    asignatura("402182M", EstadoAsignatura.CANCELADA),
                ),
        )

    private companion object {
        const val AHORA = "2026-12-15T12:00"

        val periodoActual =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
        val primeraMitad =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.FEBRERO,
                anioFin = 2026,
                mesFin = MesAcademico.JUNIO,
            )
    }
}
