package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class EmparejadorDeHorarioTest {
    @Test
    fun `la coincidencia exacta de periodo codigo y grupo gana`() {
        val matricula = matricula(asignatura("402181M", "01"))
        val horario = emparejar(matricula, bloque("402181M", "01", DiaDeHorario.MARTES, 7, 9))

        assertEquals("II-2026", horario.periodo.clave)
        assertEquals(listOf("402181M" to "01"), horario.asignaturas.map { it.asignatura.codigo to it.asignatura.grupo })
        assertEquals(1, horario.conHorario.size)
        assertTrue(horario.sinHorarioFijo.isEmpty())
        assertTrue(horario.sinHorarioEnLaFuente.isEmpty())
    }

    @Test
    fun `el sufijo M o C del JSON no impide la union si la matricula trae la base`() {
        val matricula = matricula(asignatura("402181", "01"))
        val horario =
            emparejar(
                matricula,
                bloque("402181M", "01", DiaDeHorario.LUNES, 7, 9),
                bloque("402181M", "01", DiaDeHorario.MIERCOLES, 7, 9),
            )

        val bloques = horario.conHorario.single().bloques
        assertEquals(2, bloques.size)
    }

    @Test
    fun `una base con dos sufijos distintos no se une`() {
        val matricula = matricula(asignatura("402181", "01"))
        val horario =
            emparejar(
                matricula,
                bloque("402181M", "01", DiaDeHorario.LUNES, 7, 9),
                bloque("402181C", "01", DiaDeHorario.MARTES, 7, 9),
            )

        assertEquals(1, horario.sinHorarioEnLaFuente.size)
        assertTrue(horario.conHorario.isEmpty())
    }

    @Test
    fun `un periodo distinto se rechaza sin emparejar`() {
        val otro =
            periodo.copy(
                mesInicio = MesAcademico.ENERO,
                mesFin = MesAcademico.JUNIO,
                anioInicio = 2027,
                anioFin = 2027,
            )
        val bloqueDeOtro = bloque("402181M", "01", DiaDeHorario.LUNES, 7, 9, periodoDelBloque = otro)
        val fallo =
            assertIs<Resultado.Fallo>(
                EmparejadorDeHorario.emparejar(
                    matricula(asignatura("402181M", "01")),
                    listOf(bloqueDeOtro),
                ),
            )

        assertEquals("horario_otro_periodo", fallo.error.codigo)
    }

    @Test
    fun `un horario vacio devuelve fallo`() {
        val fallo =
            assertIs<Resultado.Fallo>(
                EmparejadorDeHorario.emparejar(
                    matricula(asignatura("402181M", "01")),
                    emptyList(),
                ),
            )

        assertEquals("horario_vacio", fallo.error.codigo)
    }

    @Test
    fun `las asignaturas canceladas quedan fuera del horario`() {
        val horario =
            emparejar(
                matricula(
                    asignatura("402181M", "01"),
                    asignatura("402182M", "01", estado = EstadoAsignatura.CANCELADA),
                ),
                bloque("402181M", "01", DiaDeHorario.LUNES, 7, 9),
                bloque("402182M", "01", DiaDeHorario.MARTES, 7, 9),
            )

        assertEquals(listOf("402181M"), horario.asignaturas.map { it.asignatura.codigo })
    }

    @Test
    fun `una asignatura ausente del JSON queda como sin horario en la fuente`() {
        val horario =
            emparejar(
                matricula(asignatura("402181M", "01")),
                bloque("402182M", "01", DiaDeHorario.LUNES, 7, 9),
            )

        val ausente = horario.sinHorarioEnLaFuente.single()
        assertEquals("402181M", ausente.asignatura.codigo)
        assertTrue(horario.sinHorarioFijo.isEmpty())
    }

    @Test
    fun `solo filas con guion quedan como sin horario fijo`() {
        val horario = emparejar(matricula(asignatura("402181M", "01")), bloqueSinHorario("402181M", "01"))

        assertTrue(horario.sinHorarioEnLaFuente.isEmpty())
        assertEquals(1, horario.sinHorarioFijo.size)
        assertTrue(horario.conHorario.isEmpty())
    }

    @Test
    fun `dos bloques que comparten una hora chocan y el borde exacto no`() {
        val horario =
            emparejar(
                matricula(
                    asignatura("402181M", "01"),
                    asignatura("402182M", "01"),
                    asignatura("402183M", "01"),
                ),
                bloque("402181M", "01", DiaDeHorario.MARTES, 7, 9),
                bloque("402182M", "01", DiaDeHorario.MARTES, 10, 12),
                bloque("402183M", "01", DiaDeHorario.MARTES, 8, 10),
            )

        val choque = horario.choques.single()
        assertEquals(DiaDeHorario.MARTES, choque.dia)
        assertEquals("402181M" to 7, choque.primero.codigo to choque.primero.inicio)
        assertEquals("402183M" to 8, choque.segundo.codigo to choque.segundo.inicio)
    }

    @Test
    fun `las sesiones de una misma asignatura y grupo no se consideran choque`() {
        val horario =
            emparejar(
                matricula(asignatura("402181M", "01")),
                bloque("402181M", "01", DiaDeHorario.LUNES, 7, 10),
                bloque("402181M", "01", DiaDeHorario.LUNES, 9, 11),
            )

        assertTrue(horario.choques.isEmpty())
    }

    @Test
    fun `reconoce la practica de dia completo y los bloques sin espacio`() {
        val horario =
            emparejar(
                matricula(
                    asignatura("402224M", "01"),
                    asignatura("402181M", "01"),
                    asignatura("402182M", "01"),
                ),
                bloque(
                    "402224M",
                    "01",
                    DiaDeHorario.MARTES,
                    8,
                    17,
                    tipo = TipoDeBloqueHorario.PRACTICA,
                    edificio = null,
                    aula = null,
                ),
                bloque("402181M", "01", DiaDeHorario.LUNES, 7, 9, edificio = null, aula = null),
                bloque("402182M", "01", DiaDeHorario.MIERCOLES, 7, 9),
            )

        val practica = horario.practicasDeDiaCompleto.single()
        assertEquals("402224M", practica.asignatura.codigo)
        assertEquals(9, practica.practicasDeDiaCompleto.single().let { it.fin!! - it.inicio!! })
        assertEquals(
            setOf("402224M", "402181M"),
            horario.sinEspacio.map { it.asignatura.codigo }.toSet(),
        )
    }

    @Test
    fun `una practica corta no se marca como dia completo`() {
        val horario =
            emparejar(
                matricula(asignatura("402181M", "01")),
                bloque(
                    "402181M",
                    "01",
                    DiaDeHorario.JUEVES,
                    10,
                    13,
                    tipo = TipoDeBloqueHorario.PRACTICA,
                ),
            )

        assertTrue(horario.practicasDeDiaCompleto.isEmpty())
        assertTrue(horario.sinEspacio.isEmpty())
    }

    @Test
    fun modoManualSinPaquetePermiteAsignaturasSinBloques() {
        val m = matricula(asignatura("402181M","01"))
        val r = assertIs<Resultado.Exito<HorarioEmparejado>>(EmparejadorDeHorario.emparejar(m,emptyList(),permitirSinBloques=true))
        assertEquals(1,r.valor.sinHorarioEnLaFuente.size)
    }

    private fun emparejar(
        matricula: MatriculaSemestre,
        vararg bloques: BloqueHorario,
    ): HorarioEmparejado =
        assertIs<Resultado.Exito<HorarioEmparejado>>(EmparejadorDeHorario.emparejar(matricula, bloques.toList())).valor

    private fun matricula(vararg asignaturas: AsignaturaCursada): MatriculaSemestre =
        MatriculaSemestre(
            periodo = periodo,
            programa = ProgramaAcademico("4021", "Psicología"),
            asignaturas = asignaturas.toList(),
        )

    private fun asignatura(
        codigo: String,
        grupo: String,
        estado: EstadoAsignatura = EstadoAsignatura.CURSADA,
    ): AsignaturaCursada =
        AsignaturaCursada(
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            nombre = "Asignatura $codigo",
            creditos = 3,
            estado = estado,
        )

    @Suppress("LongParameterList")
    private fun bloque(
        codigo: String,
        grupo: String,
        dia: DiaDeHorario,
        inicio: Int,
        fin: Int,
        periodoDelBloque: PeriodoAcademico = periodo,
        tipo: TipoDeBloqueHorario = TipoDeBloqueHorario.AULA,
        edificio: String? = "E23",
        aula: String? = "SALA 2",
    ): BloqueHorario =
        BloqueHorario(
            periodo = periodoDelBloque,
            codigo = codigo,
            grupo = grupo,
            asignatura = "Asignatura $codigo",
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = edificio,
            aula = aula,
            tipo = tipo,
        )

    private fun bloqueSinHorario(
        codigo: String,
        grupo: String,
    ): BloqueHorario =
        BloqueHorario(
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            asignatura = "Asignatura $codigo",
            dia = null,
            inicio = null,
            fin = null,
            edificio = null,
            aula = null,
            tipo = TipoDeBloqueHorario.SIN_HORARIO,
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
