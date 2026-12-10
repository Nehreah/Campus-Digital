package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.Resultado
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

/** Pruebas del encabezado del tabulado del SIRA (plan 4.4). */
class AnalizadorDeEncabezadoTest {
    @Test
    fun `lee el golden del tabulado y une el programa partido`() {
        val encabezado = exito(lineasDelTabulado())

        assertEquals("202500001", encabezado.estudiante.codigo)
        assertEquals("Pérez Gómez Ana María", encabezado.estudiante.nombre)
        assertEquals("2724", encabezado.programa?.codigo)
        assertEquals("NOC", encabezado.programa?.jornada)
        assertEquals("TECNOLOGÍA EN DESARROLLO DE SOFTWARE", encabezado.programa?.nombre)
        assertEquals("ana.perez@correounivalle.edu.co", encabezado.correoInstitucional)
        assertEquals(emptyList(), encabezado.advertencias)
    }

    @Test
    fun `tolera un correo ausente y lo reporta como advertencia`() {
        val lineas = lineasDelTabulado().filterNot { it.contains("Email Institucional") }

        val encabezado = exito(lineas)

        assertEquals(null, encabezado.correoInstitucional)
        assertEquals(listOf("correo_ilegible"), encabezado.advertencias.map { it.codigo })
    }

    @Test
    fun `tolera un programa ausente y lo reporta como advertencia`() {
        val lineas =
            lineasDelTabulado().filterNot {
                it.contains("Programa Académico") || it == "SOFTWARE"
            }

        val encabezado = exito(lineas)

        assertEquals(null, encabezado.programa)
        assertEquals(listOf("programa_ilegible"), encabezado.advertencias.map { it.codigo })
    }

    @Test
    fun `falla solo cuando no encuentra al estudiante`() {
        val resultado =
            AnalizadorDeEncabezado.analizar(
                listOf(
                    "Programa Académico : 2724-00-NOC-TECNOLOGÍA EN DESARROLLO DE SOFTWARE",
                    "Email Institucional: ana.perez@correounivalle.edu.co",
                ),
            )

        assertIs<Resultado.Fallo>(resultado)
        assertEquals("estudiante_ilegible", resultado.error.codigo)
    }

    @Test
    fun `no conserva el documento de identidad en el resultado`() {
        val encabezado = exito(lineasDelTabulado())

        assertFalse(encabezado.toString().contains("1144192002"))
    }

    @Test
    fun `normaliza el nombre en mayusculas y respeta las particulas`() {
        assertEquals("De la Cruz Pérez Ana María", NormalizadorDeNombre.normalizar("  DE LA CRUZ   PÉREZ ANA MARÍA "))
        assertEquals("Gómez Ruiz Juan", NormalizadorDeNombre.normalizar("GÓMEZ RUIZ JUAN"))
    }

    private fun lineasDelTabulado(): List<String> =
        FiltroDePagina.filtrarPagina(
            listOf(
                "09/12/2026, 14:35",
                "https://sira.universidad.edu/tabulado",
                "Estudiante : 202500001 -- PÉREZ GÓMEZ ANA MARÍA",
                "Documento: C.C. 1144192002",
                "Programa Académico : 2724-00-NOC-TECNOLOGÍA EN DESARROLLO DE",
                "SOFTWARE",
                "Email Institucional: ana.perez@correounivalle.edu.co",
                "1 / 2",
            ),
        )

    private fun exito(lineas: List<String>) = (AnalizadorDeEncabezado.analizar(lineas) as Resultado.Exito).valor
}
