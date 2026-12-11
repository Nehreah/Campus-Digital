package com.campusdigital.core.domain.academico.carrera

import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import io.kotest.property.Arb
import io.kotest.property.arbitrary.int
import io.kotest.property.checkAll
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pruebas del cálculo del semestre actual (plan 5.1 y sección 8.4). */
class SemestreActualTest {
    @Test
    fun `el primer periodo es el semestre uno`() {
        assertEquals(1, SemestreActual.calcular(listOf(primeraMitad(2025)), 2025, MesAcademico.MARZO))
    }

    @Test
    fun `diciembre de 2026 con inicio en 2025 da el cuarto semestre`() {
        assertEquals(4, SemestreActual.calcular(listOf(primeraMitad(2025)), 2026, MesAcademico.DICIEMBRE))
    }

    @Test
    fun `un inicio en la segunda mitad da el tercer semestre`() {
        assertEquals(3, SemestreActual.calcular(listOf(segundaMitad(2025)), 2026, MesAcademico.DICIEMBRE))
    }

    @Test
    fun `julio conserva el semestre de la primera mitad`() {
        assertEquals(3, SemestreActual.calcular(listOf(primeraMitad(2025)), 2026, MesAcademico.JULIO))
    }

    @Test
    fun `enero conserva la segunda mitad del ano anterior`() {
        assertEquals(2, SemestreActual.calcular(listOf(primeraMitad(2025)), 2026, MesAcademico.ENERO))
    }

    @Test
    fun `el receso conserva la clave y no archiva ese periodo hasta el siguiente`() {
        assertEquals("I-2026", SemestreActual.claveEn(2026, MesAcademico.JULIO))
        assertEquals("II-2026", SemestreActual.claveEn(2027, MesAcademico.ENERO))
        assertFalse(SemestreActual.esAnterior(segundaMitad(2026), 2027, MesAcademico.ENERO))
        assertTrue(SemestreActual.esAnterior(segundaMitad(2026), 2027, MesAcademico.FEBRERO))
        assertFalse(SemestreActual.esAnterior(primeraMitad(2027), 2027, MesAcademico.ENERO))
    }

    @Test
    fun `cuenta los semestres sin datos entre dos periodos`() {
        val periodos = listOf(primeraMitad(2023), primeraMitad(2025))

        assertEquals(8, SemestreActual.calcular(periodos, 2026, MesAcademico.DICIEMBRE))
        assertEquals(2, SemestreActual.conInformacion(periodos))
    }

    @Test
    fun `sin periodos no hay semestre actual`() {
        assertNull(SemestreActual.calcular(emptyList(), 2026, MesAcademico.DICIEMBRE))
    }

    @Test
    fun `un periodo repetido no suma otro semestre con informacion`() {
        val periodo = primeraMitad(2025)

        assertEquals(1, SemestreActual.conInformacion(listOf(periodo, periodo)))
    }

    @Test
    fun `el semestre nunca retrocede al avanzar el calendario`() =
        runTest {
            val periodos = listOf(primeraMitad(2024), segundaMitad(2025))
            val meses = MesAcademico.entries

            checkAll(Arb.int(2024..2035), Arb.int(0 until meses.size - 1)) { anio, indice ->
                val actual = SemestreActual.calcular(periodos, anio, meses[indice])!!
                val siguiente = SemestreActual.calcular(periodos, anio, meses[indice + 1])!!

                assertTrue(
                    siguiente >= actual,
                    "El semestre retrocedió de $anio/${meses[indice]} a $anio/${meses[indice + 1]}",
                )
                assertTrue(siguiente - actual <= 1, "El semestre saltó más de uno")
            }
        }

    private fun primeraMitad(anio: Int): PeriodoAcademico =
        PeriodoAcademico(anio, MesAcademico.FEBRERO, anio, MesAcademico.JUNIO)

    private fun segundaMitad(anio: Int): PeriodoAcademico =
        PeriodoAcademico(anio, MesAcademico.AGOSTO, anio, MesAcademico.DICIEMBRE)
}
