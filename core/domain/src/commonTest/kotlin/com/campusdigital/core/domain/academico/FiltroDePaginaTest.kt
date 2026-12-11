package com.campusdigital.core.domain.academico

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Pruebas del filtro de cabecera y pie del navegador (plan 4.3). */
class FiltroDePaginaTest {
    @Test
    fun `quita fecha hora url y numero de pagina`() {
        val lineas =
            listOf(
                "09/12/2026, 14:35",
                "https://sira.universidad.edu/tabulado",
                "AGOSTO/2025 - DICIEMBRE/2025",
                "1 / 2",
                "",
                "Código: 20251001",
            )

        assertEquals(
            listOf("AGOSTO/2025 - DICIEMBRE/2025", "Código: 20251001"),
            FiltroDePagina.filtrarPagina(lineas),
        )
    }

    @Test
    fun `quita el titulo de impresion repetido al inicio de varias paginas`() {
        val paginas =
            listOf(
                listOf("Universidad Nacional", "Página 1 de 2", "Primera fila"),
                listOf("Universidad Nacional", "Página 2 de 2", "Segunda fila"),
            )

        assertEquals(
            listOf(listOf("Primera fila"), listOf("Segunda fila")),
            FiltroDePagina.filtrarPaginas(paginas),
        )
    }

    @Test
    fun `conserva la primera linea cuando las paginas empiezan distinto`() {
        val paginas =
            listOf(
                listOf("Periodo AGOSTO/2025 - DICIEMBRE/2025", "Primera fila"),
                listOf("Código: 20251001", "Segunda fila"),
            )

        assertEquals(paginas, FiltroDePagina.filtrarPaginas(paginas))
    }

    @Test
    fun `conserva el encabezado de columnas aunque se repita`() {
        val cabecera = "CÓDIGO GR ASIGNATURA CRD CAL"
        val paginas = listOf(listOf(cabecera, "Primera fila"), listOf(cabecera, "Segunda fila"))

        assertEquals(paginas, FiltroDePagina.filtrarPaginas(paginas))
    }

    @Test
    fun `reconoce las marcas de impresion del navegador`() {
        assertTrue(FiltroDePagina.esCabeceraOPie("Impreso el 09/12/2026"))
        assertTrue(FiltroDePagina.esCabeceraOPie("Página 3 de 7"))
        assertFalse(FiltroDePagina.esCabeceraOPie("Código: 20251001"))
    }
}
