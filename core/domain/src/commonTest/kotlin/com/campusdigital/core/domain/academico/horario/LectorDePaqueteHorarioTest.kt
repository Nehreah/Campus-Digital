package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class LectorDePaqueteHorarioTest {
    @Test
    fun `lee el manifiesto y la tabla normalizada`() {
        val paquete =
            leer(
                manifiesto(),
                "[${bloque()}," +
                    bloque(
                        codigo = "990001C",
                        grupo = "01",
                        dia = null,
                        inicio = null,
                        fin = null,
                        edificio = null,
                        aula = null,
                        tipo = "SIN_HORARIO",
                    ) +
                    "]",
            )

        assertEquals("II-2026", paquete.periodo.clave)
        assertEquals(2, paquete.bloques.size)
        val primera = paquete.bloques.first()
        assertEquals("402181M", primera.codigo)
        assertEquals(DiaDeHorario.MARTES, primera.dia)
        assertEquals(7, primera.inicio)
        assertEquals(9, primera.fin)
        assertEquals("E23", primera.edificio)
        assertEquals("SALA 2", primera.aula)
        assertEquals(TipoDeBloqueHorario.AULA, primera.tipo)
        assertEquals(TipoDeBloqueHorario.SIN_HORARIO, paquete.bloques.last().tipo)
    }

    @Test
    fun `rechaza un manifiesto de otra version o con fechas incoherentes`() {
        val casos =
            listOf(
                manifiesto().replace("\"esquema\": 1", "\"esquema\": 2"),
                manifiesto().replace("\"mesInicio\": 8", "\"mesInicio\": 13"),
                manifiesto().replace("\"periodo\": \"II-2026\"", "\"periodo\": \"I-2026\""),
            )

        for (caso in casos) {
            val fallo = assertIs<Resultado.Fallo>(LectorDePaqueteHorario.leer(caso, "[${bloque()}]"))
            assertEquals("horario_paquete_invalido", fallo.error.codigo)
        }
    }

    @Test
    fun `rechaza una tabla vacia o con filas mal formadas`() {
        val casos =
            listOf(
                "[]",
                "[${bloque(tipo = "OTRO")}]",
                "[${bloque(dia = "DOMINGO")}]",
                "[${bloque(inicio = 9, fin = 9)}]",
                "[${bloque(codigo = "")}]",
                "[{\"codigo\": 1}]",
            )

        for (caso in casos) {
            val fallo = assertIs<Resultado.Fallo>(LectorDePaqueteHorario.leer(manifiesto(), caso))
            assertEquals("horario_paquete_invalido", fallo.error.codigo)
        }
    }

    private fun leer(
        manifiesto: String,
        tabla: String,
    ): PaqueteDeHorario =
        assertIs<Resultado.Exito<PaqueteDeHorario>>(LectorDePaqueteHorario.leer(manifiesto, tabla)).valor

    private fun manifiesto(): String =
        """
        {
          "esquema": 1,
          "periodo": "II-2026",
          "anioInicio": 2026,
          "mesInicio": 8,
          "anioFin": 2026,
          "mesFin": 12,
          "tabla": "bloques.json",
          "sha256": "00",
          "filas": 1
        }
        """.trimIndent()

    @Suppress("LongParameterList")
    private fun bloque(
        codigo: String = "402181M",
        grupo: String = "01",
        dia: String? = "MARTES",
        inicio: Int? = 7,
        fin: Int? = 9,
        edificio: String? = "E23",
        aula: String? = "SALA 2",
        tipo: String = "AULA",
    ): String =
        """
        {
          "codigo": "$codigo",
          "grupo": "$grupo",
          "asignatura": "Psicología clínica",
          "dia": ${dia?.let { "\"$it\"" } ?: "null"},
          "inicio": ${inicio ?: "null"},
          "fin": ${fin ?: "null"},
          "edificio": ${edificio?.let { "\"$it\"" } ?: "null"},
          "aula": ${aula?.let { "\"$it\"" } ?: "null"},
          "tipo": "$tipo"
        }
        """.trimIndent()
}
