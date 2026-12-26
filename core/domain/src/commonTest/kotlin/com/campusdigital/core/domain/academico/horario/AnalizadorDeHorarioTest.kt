package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class AnalizadorDeHorarioTest {
    @Test
    fun `normaliza los textos sin perder el cero del grupo ni los guiones del aula`() {
        val fila = fila("mie\u0301", "7–9", " e23 - SALA-A ", asignatura = "Psicologi\u0301a")
        val entrada = fila.replace("Codigo", "Co\u0301digo")
        val bloque = bloques("[$entrada]").single()

        assertEquals("II-2026", bloque.periodo.clave)
        assertEquals("402181M", bloque.codigo)
        assertEquals("01", bloque.grupo)
        assertEquals("Psicología", bloque.asignatura)
        assertEquals(DiaDeHorario.MIERCOLES, bloque.dia)
        assertEquals(7, bloque.inicio)
        assertEquals(9, bloque.fin)
        assertEquals("E23", bloque.edificio)
        assertEquals("SALA-A", bloque.aula)
        assertEquals(TipoDeBloqueHorario.AULA, bloque.tipo)
    }

    @Test
    fun `conserva 98 filas sinteticas y distingue tres bloques sin horario`() {
        val filasConHorario = List(94) { fila("MAR", "7-9", "E23-SALA 2") }
        val practica = fila("SÁB", "8–16", "Sin espacio")
        val filasSinHorario = List(3) { fila("—", "—", "—") }
        val bloques = bloques((filasConHorario + practica + filasSinHorario).joinToString(",", "[", "]"))
        val bloqueDePractica = bloques.single { it.tipo == TipoDeBloqueHorario.PRACTICA }
        val sinHorario = bloques.filter { it.tipo == TipoDeBloqueHorario.SIN_HORARIO }

        assertEquals(98, bloques.size)
        assertEquals(3, sinHorario.size)
        assertNull(sinHorario.first().dia)
        assertNull(sinHorario.first().inicio)
        assertNull(sinHorario.first().fin)
        assertEquals(DiaDeHorario.SABADO, bloqueDePractica.dia)
        assertNull(bloqueDePractica.edificio)
        assertNull(bloqueDePractica.aula)
    }

    @Test
    fun `si hay dos periodos conserva solo el mas reciente e ignora el anterior`() {
        val diciembre = fila("MAR", "7-9", "—")
        val noviembre = diciembre.replace("DICIEMBRE/2026", "NOVIEMBRE/2026")
        val exitoMismaClave =
            assertIs<Resultado.Exito<List<BloqueHorario>>>(AnalizadorDeHorario.analizar("[$noviembre,$diciembre]"))
        assertEquals(1, exitoMismaClave.valor.size)
        assertEquals(12, exitoMismaClave.valor.single().periodo.mesFin.numero)

        val futuro =
            diciembre
                .replace("AGOSTO/2026 - DICIEMBRE/2026", "FEBRERO/2027 - JUNIO/2027")
                .replace("750001C", "750002C")
        val exitoDosPeriodos =
            assertIs<Resultado.Exito<List<BloqueHorario>>>(AnalizadorDeHorario.analizar("[$diciembre,$futuro]"))
        assertEquals(1, exitoDosPeriodos.valor.size)
        assertEquals("I-2027", exitoDosPeriodos.valor.single().periodo.clave)
    }

    @Test
    fun `rechaza entradas invalidas con un error de lista o de fila`() {
        val entradas = listOf("""{"filas":[]}""", """[{"Periodo":""", "[]")
        for (entrada in entradas) {
            val fallo = assertIs<Resultado.Fallo>(AnalizadorDeHorario.analizar(entrada))
            assertEquals("horario_json_invalido", fallo.error.codigo)
        }
        val filas =
            listOf(
                fila("DOM", "7-9", "—"),
                fila("LUN", "9-7", "—"),
                fila("LUN", "9-24", "—"),
                fila("LUN", "—", "—"),
                fila("LUN", "7-9", "E23"),
                fila("LUN", "7-9", "—").replace("\"01\"", "1"),
            )
        for (fila in filas) {
            val fallo = assertIs<Resultado.Fallo>(AnalizadorDeHorario.analizar("[$fila]"))
            assertEquals("horario_fila_invalida", fallo.error.codigo)
        }
    }

    private fun bloques(json: String): List<BloqueHorario> =
        assertIs<Resultado.Exito<List<BloqueHorario>>>(AnalizadorDeHorario.analizar(json)).valor

    private fun fila(
        dia: String,
        hora: String,
        espacio: String,
        asignatura: String = "Psicología",
    ): String =
        """
        {
          "Periodo": "AGOSTO/2026 - DICIEMBRE/2026",
          "Codigo": "402181m",
          "Asignatura": "$asignatura",
          "Grupo": "01",
          "Dia": "$dia",
          "Hora": "$hora",
          "Espacio": "$espacio"
        }
        """.trimIndent()
}
