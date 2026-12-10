package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.EstadoAsignatura
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Pruebas de la tabla del tabulado anclada por geometría (plan 4.5). */
class AnalizadorDeTablaTest {
    @Test
    fun `lee dos periodos y une nombres de varias lineas`() {
        val lineas =
            listOf(
                encabezado(y = 50f),
                linea(y = 70f, "PERIODO: AGOSTO/2025 - DICIEMBRE/2025" to 36f),
                fila(
                    y = 100f,
                    codigo = "111023C",
                    grupo = "01",
                    nombre = listOf("MATEMÁTICAS", "BÁSICAS"),
                    creditos = 3,
                    nota = 4.6,
                ),
                linea(y = 120f, "COMP. Y PROD. TEXTOS ACADÉMIC." to 205f),
                fila(y = 130f, codigo = "204133C", grupo = "30", nombre = emptyList(), creditos = 2),
                linea(y = 140f, "GENERALES" to 205f),
                linea(y = 190f, "PERIODO: FEBRERO/2026 - JUNIO/2026" to 36f),
                fila(
                    y = 220f,
                    codigo = "111021C",
                    grupo = "06",
                    nombre = listOf("CÁLCULO", "MONOVARIABLE"),
                    creditos = 3,
                    nota = 3.6,
                ),
            )

        val tabla = exito(lineas)

        assertEquals(2, tabla.periodos.size)
        assertEquals("II-2025", tabla.periodos[0].periodo.clave)
        assertEquals("I-2026", tabla.periodos[1].periodo.clave)
        assertEquals(3, tabla.totalAsignaturas)

        val primera = tabla.periodos[0].asignaturas
        assertEquals(listOf("111023C", "204133C"), primera.map { it.codigo })
        assertEquals("MATEMÁTICAS BÁSICAS", primera[0].nombre)
        assertEquals(3, primera[0].creditos)
        assertEquals(4.6, primera[0].nota)
        assertEquals("COMP. Y PROD. TEXTOS ACADÉMIC. GENERALES", primera[1].nombre)
        assertEquals(null, primera[1].nota)
    }

    @Test
    fun `no confunde los resumenes con nombres ni con notas`() {
        val lineas =
            listOf(
                encabezado(y = 50f),
                linea(y = 70f, "PERIODO: AGOSTO/2025 - DICIEMBRE/2025" to 36f),
                fila(
                    y = 100f,
                    codigo = "701001C",
                    grupo = "80",
                    nombre = listOf("INSERCIÓN", "A", "LA", "VIDA", "UNIVERSITARIA"),
                    creditos = 2,
                    nota = 4.9,
                ),
                linea(y = 115f, "Créditos Matriculados:" to 205f),
                linea(y = 125f, "Promedio Semestral:" to 205f),
            )

        val tabla = exito(lineas)

        assertEquals(1, tabla.totalAsignaturas)
        val periodo = tabla.periodos.single()
        val asignatura = periodo.asignaturas.single()
        assertEquals("INSERCIÓN A LA VIDA UNIVERSITARIA", asignatura.nombre)
        assertEquals(4.9, asignatura.nota)
    }

    @Test
    fun `reutiliza el encabezado cuando la pagina siguiente no lo repite`() {
        val lineas =
            listOf(
                encabezado(y = 50f),
                lineaEn(pagina = 1, y = 70f, "PERIODO: AGOSTO/2025 - DICIEMBRE/2025" to 36f),
                fila(
                    y = 100f,
                    pagina = 1,
                    codigo = "750004C",
                    grupo = "80",
                    nombre = listOf("MATEMÁTICAS", "DISCRETAS", "I"),
                    creditos = 4,
                    nota = 3.2,
                ),
                lineaEn(pagina = 2, y = 70f, "PERIODO: AGOSTO/2026 - DICIEMBRE/2026" to 36f),
                fila(
                    y = 100f,
                    pagina = 2,
                    codigo = "750005C",
                    grupo = "01",
                    nombre = listOf("MATEMÁTICAS", "DISCRETAS", "II"),
                    creditos = 4,
                ),
            )

        val tabla = exito(lineas)

        assertEquals(2, tabla.periodos.size)
        assertEquals(
            listOf("750004C", "750005C"),
            tabla.periodos.flatMap { periodo -> periodo.asignaturas.map { it.codigo } },
        )
    }

    @Test
    fun `falla de forma segura si no encuentra el encabezado`() {
        val resultado =
            AnalizadorDeTabla.analizar(
                listOf(
                    linea(y = 100f, "111023C" to 36f, "01" to 120f, "MATEMÁTICAS" to 205f, "3" to 575f, "4.6" to 610f),
                ),
            )

        assertIs<Resultado.Fallo>(resultado)
        assertEquals("tabla_ilegible", resultado.error.codigo)
    }

    @Test
    fun `no marca cancelada una fecha de reactivacion`() {
        val lineas =
            listOf(
                encabezado(y = 50f),
                linea(y = 70f, "PERIODO: AGOSTO/2025 - DICIEMBRE/2025" to 36f),
                linea(y = 90f, "REACTIVACIÓN:" to 760f),
                fila(
                    y = 100f,
                    codigo = "750001C",
                    grupo = "01",
                    nombre = listOf("SISTEMAS", "OPERATIVOS"),
                    creditos = 4,
                    fechaCancelacion = "2026-10-08",
                ),
            )

        val tabla = exito(lineas)
        val periodo = tabla.periodos.single()
        val asignatura = periodo.asignaturas.single()

        assertEquals(EstadoAsignatura.CURSADA, asignatura.estado)
        assertEquals(null, asignatura.fechaCancelacion)
    }

    @Test
    fun `asocia por geometria una fecha de cancelacion que va en otra linea`() {
        val lineas =
            listOf(
                encabezado(y = 50f),
                linea(y = 70f, "PERIODO: AGOSTO/2025 - DICIEMBRE/2025" to 36f),
                fila(
                    y = 100f,
                    codigo = "750001C",
                    grupo = "80",
                    nombre = listOf("SISTEMAS", "OPERATIVOS"),
                    creditos = 4,
                ),
                linea(y = 110f, "CANCELACIÓN:" to 760f),
                linea(y = 120f, "2026-07-31" to 765f),
            )

        val tabla = exito(lineas)
        val periodo = tabla.periodos.single()
        val asignatura = periodo.asignaturas.single()

        assertEquals(EstadoAsignatura.CANCELADA, asignatura.estado)
        assertEquals("2026-07-31", asignatura.fechaCancelacion)
    }

    private fun encabezado(y: Float): LineaDeTabulado =
        linea(
            y = y,
            "CÓDIGO" to 36f,
            "GR" to 120f,
            "SDE" to 152f,
            "ASIGNATURA" to 205f,
            "TM" to 470f,
            "FUN" to 495f,
            "COM" to 520f,
            "CRD" to 575f,
            "CAL" to 610f,
            "CANCELACIÓN/" to 760f,
        )

    @Suppress("LongParameterList") // Constructor de líneas sintéticas para las pruebas.
    private fun fila(
        y: Float,
        codigo: String,
        grupo: String,
        nombre: List<String>,
        creditos: Int,
        nota: Double? = null,
        pagina: Int = 1,
        fechaCancelacion: String? = null,
    ): LineaDeTabulado {
        val fragmentos =
            mutableListOf(
                codigo to 36f,
                grupo to 120f,
                "00" to 152f,
            )
        var x = 205f
        nombre.forEach { palabra ->
            fragmentos += palabra to x
            x += 40f
        }
        fragmentos += "N" to 470f
        fragmentos += "AB" to 495f
        fragmentos += "SIN" to 520f
        fragmentos += creditos.toString() to 575f
        if (nota != null) fragmentos += nota.toString() to 610f
        if (fechaCancelacion != null) fragmentos += fechaCancelacion to 765f
        return lineaEn(pagina = pagina, y = y, *fragmentos.toTypedArray())
    }

    private fun linea(
        y: Float,
        vararg columnas: Pair<String, Float>,
    ): LineaDeTabulado = lineaEn(pagina = 1, y = y, *columnas)

    private fun lineaEn(
        pagina: Int,
        y: Float,
        vararg columnas: Pair<String, Float>,
    ): LineaDeTabulado =
        LineaDeTabulado(
            pagina = pagina,
            y = y,
            fragmentos = columnas.map { (texto, x) -> FragmentoDeTabulado(texto = texto, x = x, y = y) },
        )

    private fun exito(lineas: List<LineaDeTabulado>) = (AnalizadorDeTabla.analizar(lineas) as Resultado.Exito).valor
}
