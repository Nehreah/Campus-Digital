package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.carrera.calcularMetricas
import com.campusdigital.core.domain.academico.importar.BloqueDeTexto
import com.campusdigital.core.domain.academico.importar.DocumentoPdf
import com.campusdigital.core.domain.academico.importar.FragmentoDeTexto
import com.campusdigital.core.domain.academico.importar.PaginaPdf
import com.campusdigital.core.domain.academico.importar.TabuladoAnalizado
import com.campusdigital.core.domain.academico.importar.analizarTabulado
import com.campusdigital.core.model.academico.EstadoAsignatura
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Golden de la fase 4.5 sobre el tabulado de ejemplo.
 *
 * Las coordenadas y los saltos de línea se copiaron del PDF anonimizado: los
 * códigos de asignatura se renumeraron, pero se conservaron sus columnas, sus
 * nombres, sus créditos y sus notas. Así la prueba ejercita la geometría real
 * (nombres de dos líneas, cabecera repetida, cambio de página) sin publicar
 * datos personales.
 */
class TabuladoDeEjemploTest {
    @Test
    fun `lee las 27 filas del tabulado de ejemplo`() {
        val analizado = assertIs<Resultado.Exito<TabuladoAnalizado>>(analizarTabulado(documento(lineas()))).valor
        val tabla = analizado.tabla
        assertEquals("202500001", analizado.encabezado.estudiante.codigo)
        assertEquals("Pérez Gómez Ana María", analizado.encabezado.estudiante.nombre)
        assertEquals("2724", analizado.encabezado.programa?.codigo)

        assertEquals(listOf("II-2025", "I-2026", "II-2026"), tabla.periodos.map { it.periodo.clave })
        assertEquals(listOf(12, 5, 10), tabla.periodos.map { it.asignaturas.size })
        assertEquals(27, tabla.totalAsignaturas)
        assertTrue(tabla.advertencias.isEmpty(), tabla.advertencias.toString())

        val primerPeriodo = tabla.periodos.first()
        val primera = primerPeriodo.asignaturas.first()
        assertEquals("MATEMÁTICAS BÁSICAS", primera.nombre)
        assertEquals(3, primera.creditos)
        assertEquals(4.6, primera.nota)

        val nombreDoble = primerPeriodo.asignaturas[2]
        assertEquals("COMP. Y PROD. TEXTOS ACADÉMIC. GENERALES", nombreDoble.nombre)
        assertEquals(null, nombreDoble.nota)

        val canceladas =
            tabla.periodos.map { periodo ->
                periodo.asignaturas.count { it.estado == EstadoAsignatura.CANCELADA }
            }
        assertEquals(listOf(4, 0, 6), canceladas)
        val matriculadas = tabla.periodos.zip(canceladas) { periodo, cantidad -> periodo.asignaturas.size - cantidad }
        assertEquals(listOf(8, 5, 4), matriculadas)
        val cancelada = primerPeriodo.asignaturas.first { it.fechaCancelacion != null }
        assertEquals("900001C", cancelada.codigo)
        assertEquals("24", cancelada.grupo)
        assertEquals("2025-08-08", cancelada.fechaCancelacion)

        val resumenes = tabla.periodos.map { it.resumen }
        assertEquals(listOf(20, 15, 14), resumenes.map { it.creditosMatriculados })
        assertEquals(listOf(20, 15, 0), resumenes.map { it.creditosAprobados })
        assertEquals(listOf(20, 35, 35), resumenes.map { it.creditosAcumulados })
        assertEquals(listOf(4.82, 3.86), resumenes.take(2).map { it.promedioSemestral })
        assertNull(resumenes[2].promedioSemestral)
        assertEquals(listOf(1, null, null), resumenes.map { it.estimuloPuesto })
        assertEquals(4.41, tabla.promedioAcumulado)
    }

    @Test
    fun `recalcula las metricas del historial a partir de las asignaturas`() {
        val tabla = assertIs<Resultado.Exito<TabuladoAnalizado>>(analizarTabulado(documento(lineas()))).valor.tabla
        val semestres = tabla.periodos.map { calcularMetricas(it.asignaturas) }
        val historial = calcularMetricas(tabla.periodos.flatMap { it.asignaturas })

        assertEquals(listOf(4.82, 3.86, null), semestres.map { it.promedioPonderado })
        assertEquals(listOf(20L, 15L, 14L), semestres.map { it.creditosMatriculados })
        assertEquals(listOf(20L, 15L, 0L), semestres.map { it.creditosAprobados })
        assertEquals(4.41, historial.promedioPonderado)
        assertEquals(35L, historial.creditosAprobados)
    }

    private fun lineas(): List<LineaDeTabulado> =
        LINEAS
            .lines()
            .filter { it.isNotBlank() }
            .map { fila ->
                val (pagina, y, resto) = fila.split("|", limit = 3)
                LineaDeTabulado(
                    pagina = pagina.toInt(),
                    y = y.toFloat(),
                    fragmentos =
                        resto
                            .split(";")
                            .map { trozo ->
                                val partes = trozo.split("~")
                                FragmentoDeTabulado(
                                    texto = partes[0],
                                    x = partes[1].toFloat(),
                                    y = y.toFloat(),
                                    ancho = partes[2].toFloat(),
                                    alto = partes[3].toFloat(),
                                )
                            },
                )
            }

    @Test
    fun `tolera texto y geometria corruptos sin lanzar excepciones`() {
        val azar = Random(49)
        val caracteres = "Aá9/?—: \u0000"
        val originales = lineas()
        repeat(200) { iteracion ->
            val corruptas =
                originales.map { fila ->
                    val fragmentos =
                        fila.fragmentos.map { fragmento ->
                            if (azar.nextInt(10) > 0) {
                                fragmento
                            } else {
                                val texto = (1..azar.nextInt(50)).map { caracteres.random(azar) }.joinToString("")
                                fragmento.copy(texto = texto, x = azar.nextFloat() * 500)
                            }
                        }
                    fila.copy(fragmentos = fragmentos)
                }
            val entrada = if (iteracion % 2 == 0) corruptas else corruptas.drop(azar.nextInt(corruptas.size))
            when (val resultado = analizarTabulado(documento(entrada))) {
                is Resultado.Exito -> assertTrue(resultado.valor.tabla.totalAsignaturas <= 27)
                is Resultado.Fallo -> assertTrue(resultado.error.mensaje.isNotBlank())
            }
        }
    }

    private fun documento(lineas: List<LineaDeTabulado>): DocumentoPdf {
        val encabezado =
            listOf(
                "Estudiante : 202500001 -- PÉREZ GÓMEZ ANA MARÍA",
                "Programa Académico : 2724-00-NOC-TECNOLOGÍA EN DESARROLLO DE",
                "SOFTWARE",
                "Email Institucional: ana.perez@example.org",
            ).mapIndexed { indice, texto ->
                LineaDeTabulado(
                    1,
                    indice * 15f,
                    listOf(
                        FragmentoDeTabulado(
                            texto,
                            30f,
                            indice * 15f,
                        ),
                    ),
                )
            }
        val paginas =
            (encabezado + lineas).groupBy { it.pagina }.map { (numero, filas) ->
                val bloques =
                    filas.map { fila ->
                        BloqueDeTexto(
                            fila.texto,
                            fila.fragmentos.first().x,
                            fila.y,
                            0f,
                            0f,
                            fila.fragmentos.map { FragmentoDeTexto(it.texto, it.x, it.y, it.ancho, it.alto) },
                        )
                    }
                PaginaPdf(numero, 600f, 800f, bloques)
            }
        return DocumentoPdf(paginas)
    }

    private companion object {
        const val LINEAS = """1|241.1|4.41~457.4~23.4~13.4
1|243.9|Promedio~286.9~38.5~10.1;Total~327.8~19.0~10.1;Acumulado~348.8~45.0~10.1;del~396.3~12.0~10.1;estudiante:~410.9~44.0~10.1
1|265.7|PERIODO:~35.2~48.2~10.9;AGOSTO/2025~85.8~66.5~10.9;-~155.0~3.2~10.9;DICIEMBRE/2025~160.9~79.1~10.9
1|280.5|Fecha~309.8~23.8~9.2;Matricula:~335.9~39.0~9.2;2025-07-28~377.2~42.2~9.2;00:00:00~421.7~33.0~9.2
1|314.3|ESTíMULOS~82.2~48.1~9.2;ACADÉMICO,~132.3~53.2~9.2;Puesto~187.8~27.5~9.2;ocupado:~217.6~37.1~9.2;1~257.0~4.6~9.2
1|333.8|CANCELACIÓN/~417.5~63.2~9.2
1|338.3|CÓDIGO~35.2~33.5~9.2;GR~82.2~12.4~9.2;SDE~103.6~17.0~9.2;ASIGNATURA~129.0~54.4~9.2;TM~288.7~11.9~9.2;FUN~309.8~17.0~9.2;COM~330.5~19.2~9.2;CRD~353.5~17.9~9.2;CAL~375.2~17.0~9.2;HAB~395.9~17.9~9.2
1|342.8|REACTIVACIÓN~417.5~62.2~9.2
1|355.5|900001C~35.2~32.3~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;MATEMÁTICAS~129.0~59.0~9.2;BÁSICAS~190.3~35.8~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;CTE~331.9~16.5~9.2;3~360.2~4.6~9.2;4.6~377.9~11.5~9.2
1|368.3|CANCELACIÓN:~418.2~61.9~9.2
1|377.3|900001C~35.2~32.3~9.2;24~86.4~9.2~9.2;00~109.9~9.2~9.2;MATEMÁTICAS~129.0~59.0~9.2;BÁSICAS~190.3~35.8~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;CTE~331.9~16.5~9.2;3~360.2~4.6~9.2;2025-08-08~428.0~42.2~9.2
1|386.3|08:00:16~433.1~32.1~9.2
1|399.0|CANCELACIÓN:~418.2~61.9~9.2
1|403.5|COMP.~129.0~26.0~9.2;Y~157.2~5.5~9.2;PROD.~164.8~26.1~9.2;TEXTOS~193.1~32.9~9.2;ACADÉMIC.~227.8~45.8~9.2
1|408.0|900002C~35.2~33.5~9.2;30~86.4~9.2~9.2;00~109.9~9.2~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;2~360.2~4.6~9.2;2025-09-10~428.0~42.2~9.2
1|412.5|GENERALES~129.0~50.4~9.2
1|417.0|08:12:02~433.1~32.1~9.2
1|429.8|COMP.~129.0~26.0~9.2;Y~157.2~5.5~9.2;PROD.~164.8~26.1~9.2;TEXTOS~193.1~32.9~9.2;ACADÉMIC.~227.8~45.8~9.2
1|434.3|900002C~35.2~33.5~9.2;31~86.4~9.2~9.2;00~109.9~9.2~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;2~360.2~4.6~9.2;4.6~377.9~11.5~9.2
1|438.8|GENERALES~129.0~50.4~9.2
1|451.5|900003C~35.2~33.5~9.2;41~86.4~9.2~9.2;00~109.9~9.2~9.2;DEPORTE~129.0~39.7~9.2;Y~170.9~5.5~9.2;SALUD~178.6~27.5~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;SIN~333.3~13.8~9.2;2~360.2~4.6~9.2;5.0~377.9~11.5~9.2
1|464.3|CANCELACIÓN:~418.2~61.9~9.2
1|473.3|900004C~35.2~33.5~9.2;31~86.4~9.2~9.2;00~109.9~9.2~9.2;DEPORTE~129.0~39.7~9.2;FORMATIVO~171.1~48.4~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;EVS~331.9~16.5~9.2;3~360.2~4.6~9.2;2025-08-05~428.0~42.2~9.2
1|482.3|10:14:24~433.1~32.1~9.2
1|495.0|900005C~35.2~33.5~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;TEATRO,~129.0~35.1~9.2;SUEÑO~166.5~29.3~9.2;Y~197.9~5.5~9.2;CREACIÓN~205.6~43.5~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;AHU~331.4~17.4~9.2;3~360.2~4.6~9.2;4.8~377.9~11.5~9.2
1|507.8|CANCELACIÓN:~418.2~61.9~9.2
1|516.8|900006M~35.2~34.4~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;TALLER~129.0~30.6~9.2;DE~161.9~11.5~9.2;TEATRO~175.5~32.8~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;ART~332.0~16.4~9.2;4~360.2~4.6~9.2;2025-08-05~428.0~42.2~9.2
1|525.8|09:29:32~433.1~32.1~9.2
1|538.5|900007C~35.2~33.5~9.2;80~86.4~9.2~9.2;00~109.9~9.2~9.2;INSERCIÓN~129.0~45.8~9.2;A~176.7~5.5~9.2;LA~184.0~10.1~9.2;VIDA~196.0~19.3~9.2;UNIVERSITARIA~217.1~62.6~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;EVS~331.9~16.5~9.2;2~360.2~4.6~9.2;4.9~377.9~11.5~9.2
1|551.3|900008C~35.2~33.5~9.2;81~86.4~9.2~9.2;00~109.9~9.2~9.2;INTRODUCCIÓN~129.0~64.2~9.2;A~195.0~5.5~9.2;LAS~202.4~15.6~9.2;TECNOLOGÍAS~220.1~59.6~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;2~360.2~4.6~9.2;4.8~377.9~11.5~9.2
1|564.0|900009C~35.2~33.5~9.2;83~86.4~9.2~9.2;00~109.9~9.2~9.2;TALLER~129.0~30.6~9.2;TECNOLÓGICO~161.7~61.0~9.2;I~225.0~2.3~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;3~360.2~4.6~9.2;5.0~377.9~11.5~9.2
1|576.8|FUNDAMENTOS~129.0~63.6~9.2;DE~194.9~11.5~9.2;PROGRAMACIÓN~208.6~68.8~9.2
1|581.3|900010C~35.2~33.5~9.2;80~86.4~9.2~9.2;00~109.9~9.2~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;CTE~331.9~16.5~9.2;3~360.2~4.6~9.2;4.9~377.9~11.5~9.2
1|585.8|IMPERATIVA~129.0~48.7~9.2
1|600.8|Resumen~184.7~37.1~9.2;de~224.1~9.6~9.2;Finalización~236.0~47.2~9.2;por~285.5~13.3~9.2;periodo~301.1~30.2~9.2
1|612.8|Créditos~37.5~33.5~9.2;Matriculados:~73.3~53.6~9.2;20~165.6~9.2~9.2;Núm.~184.5~20.6~9.2;Créd.~207.4~21.1~9.2;Aprobados~230.4~43.5~9.2;:~276.3~2.7~9.2;20~312.6~9.2~9.2;%~331.4~7.3~9.2;Créd.~341.0~21.1~9.2;Aprobados~364.1~43.5~9.2;:~409.9~2.7~9.2;100%~455.1~21.1~9.2
1|624.8|Num.~184.5~20.6~9.2;Créd.~207.4~21.1~9.2;Aprobados~230.4~43.5~9.2;4.82~452.9~23.4~13.4
1|629.3|Créditos~37.5~33.5~9.2;Acumulados:~72.9~52.3~9.2;20~165.6~9.2~9.2;20~312.6~9.2~9.2;Promedio~331.4~38.0~9.2;Semestral~371.7~39.4~9.2;:~413.5~2.7~9.2
1|633.8|Acumulados:~184.5~52.3~9.2
1|652.7|PERIODO:~35.2~48.2~10.9;FEBRERO/2026~86.2~72.1~10.9;-~160.9~3.2~10.9;JUNIO/2026~166.9~54.2~10.9
1|667.5|Fecha~309.8~23.8~9.2;Matricula:~335.9~39.0~9.2;2026-03-04~377.2~42.2~9.2;00:00:00~421.7~33.0~9.2
1|693.8|CANCELACIÓN/~417.5~63.2~9.2
1|698.3|CÓDIGO~35.2~33.5~9.2;GR~79.9~12.4~9.2;SDE~100.6~17.0~9.2;ASIGNATURA~125.4~54.4~9.2;TM~289.4~11.9~9.2;FUN~309.8~17.0~9.2;COM~330.5~19.2~9.2;CRD~353.5~17.9~9.2;CAL~375.2~17.0~9.2;HAB~395.9~17.9~9.2
1|702.8|REACTIVACIÓN~417.5~62.2~9.2
1|715.5|900011C~35.2~32.3~9.2;06~83.8~9.2~9.2;00~106.5~9.2~9.2;CÁLCULO~125.4~39.0~9.2;MONOVARIABLE~166.6~65.4~9.2;N~294.7~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;3~360.2~4.6~9.2;3.6~377.9~11.5~9.2
1|728.3|900012C~35.2~32.3~9.2;04~83.8~9.2~9.2;00~106.5~9.2~9.2;ÁLGEBRA~125.4~39.0~9.2;LINEAL.~166.2~30.7~9.2;N~294.7~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;3~360.2~4.6~9.2;4.3~377.9~11.5~9.2
1|741.0|INGLÉS~125.4~30.3~9.2;CON~157.9~18.3~9.2;FINES~178.5~24.3~9.2;GENERALES~205.1~50.4~9.2;Y~257.7~5.5~9.2
1|745.5|900013C~35.2~33.5~9.2;41~83.8~9.2~9.2;00~106.5~9.2~9.2;N~294.7~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;2~360.2~4.6~9.2;4.1~377.9~11.5~9.2
1|750.0|ACADÉM.~125.4~37.6~9.2;I~165.2~2.3~9.2
2|30.0|900014C~35.2~33.5~9.2;80~83.8~9.2~9.2;00~106.5~9.2~9.2;MATEMÁTICAS~125.4~59.0~9.2;DISCRETAS~186.6~46.6~9.2;I~235.5~2.3~9.2;N~294.7~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2;3.2~377.9~11.5~9.2
2|42.8|FUND.PROGRAMACIÓN~125.4~94.0~9.2;ORIENTADA~221.6~47.5~9.2;A~270.5~5.5~9.2
2|47.3|900015C~35.2~33.5~9.2;01~83.8~9.2~9.2;00~106.5~9.2~9.2;N~294.7~6.0~9.2;AB~312.8~11.0~9.2;LCO~331.7~17.0~9.2;3~360.2~4.6~9.2;4.4~377.9~11.5~9.2
2|51.8|OBJETOS~125.4~38.4~9.2
2|66.8|Resumen~184.7~37.1~9.2;de~224.1~9.6~9.2;Finalización~236.0~47.2~9.2;por~285.5~13.3~9.2;periodo~301.1~30.2~9.2
2|78.8|Créditos~37.5~33.5~9.2;Matriculados:~73.3~53.6~9.2;15~165.6~9.2~9.2;Núm.~184.5~20.6~9.2;Créd.~207.4~21.1~9.2;Aprobados~230.4~43.5~9.2;:~276.3~2.7~9.2;15~312.6~9.2~9.2;%~331.4~7.3~9.2;Créd.~341.0~21.1~9.2;Aprobados~364.1~43.5~9.2;:~409.9~2.7~9.2;100%~455.1~21.1~9.2
2|90.8|Num.~184.5~20.6~9.2;Créd.~207.4~21.1~9.2;Aprobados~230.4~43.5~9.2;3.86~452.9~23.4~13.4
2|95.3|Créditos~37.5~33.5~9.2;Acumulados:~72.9~52.3~9.2;35~165.6~9.2~9.2;35~312.6~9.2~9.2;Promedio~331.4~38.0~9.2;Semestral~371.7~39.4~9.2;:~413.5~2.7~9.2
2|99.8|Acumulados:~184.5~52.3~9.2
2|118.7|PERIODO:~35.2~48.2~10.9;AGOSTO/2026~85.8~66.5~10.9;-~155.0~3.2~10.9;DICIEMBRE/2026~160.9~79.1~10.9
2|133.5|Fecha~309.8~23.8~9.2;Matricula:~335.9~39.0~9.2;2026-07-29~377.2~42.2~9.2;00:00:00~421.7~33.0~9.2
2|159.8|CANCELACIÓN/~417.5~63.2~9.2
2|164.3|CÓDIGO~35.2~33.5~9.2;GR~82.2~12.4~9.2;SDE~103.6~17.0~9.2;ASIGNATURA~129.0~54.4~9.2;TM~288.7~11.9~9.2;FUN~309.8~17.0~9.2;COM~330.5~19.2~9.2;CRD~353.5~17.9~9.2;CAL~375.2~17.0~9.2;HAB~395.9~17.9~9.2
2|168.8|REACTIVACIÓN~417.5~62.2~9.2
2|181.5|CANCELACIÓN:~418.2~61.9~9.2
2|190.5|900016C~35.2~33.5~9.2;16~86.4~9.2~9.2;00~109.9~9.2~9.2;FÍSICA~129.0~26.6~9.2;I~157.5~2.3~9.2;+~162.0~4.8~9.2;LABORATORIO~169.2~58.8~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2;2026-10-08~428.0~42.2~9.2
2|199.5|09:20:23~433.1~32.1~9.2
2|212.3|CANCELACIÓN:~418.2~61.9~9.2
2|221.3|900017C~35.2~33.5~9.2;02~86.4~9.2~9.2;00~109.9~9.2~9.2;CIENCIA,~129.0~35.8~9.2;CULTURA~167.1~38.3~9.2;Y~207.1~5.5~9.2;CREATIVIDAD~214.8~54.9~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;AHU~331.4~17.4~9.2;3~360.2~4.6~9.2;2026-09-22~428.0~42.2~9.2
2|230.3|08:06:28~433.1~32.1~9.2
2|243.0|CANCELACIÓN:~418.2~61.9~9.2
2|252.0|900018C~35.2~33.5~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;REFLEXIONES~129.0~57.8~9.2;EN~189.1~11.5~9.2;TORNO~202.7~29.6~9.2;AL~234.2~10.1~9.2;CUERPO~246.3~35.3~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;AHU~331.4~17.4~9.2;3~360.2~4.6~9.2;2026-09-16~428.0~42.2~9.2
2|261.0|15:03:24~433.1~32.1~9.2
2|273.8|CANCELACIÓN:~418.2~61.9~9.2
2|282.8|900019M~35.2~34.4~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;TALLER~129.0~30.6~9.2;DE~161.9~11.5~9.2;JUEGOS~175.6~33.9~9.2;CON~211.9~18.3~9.2;ESPADAS~232.5~38.4~9.2;N~294.4~6.0~9.2;EC~312.6~11.5~9.2;ART~332.0~16.4~9.2;3~360.2~4.6~9.2;2026-10-08~428.0~42.2~9.2
2|291.8|09:20:37~433.1~32.1~9.2
2|304.5|900020C~35.2~33.5~9.2;03~86.4~9.2~9.2;00~109.9~9.2~9.2;IMPACTOS~129.0~42.3~9.2;AMBIENTALES~173.2~57.2~9.2;N~294.4~6.0~9.2;AP~312.8~11.0~9.2;FSC~331.9~16.5~9.2;3~360.2~4.6~9.2
2|317.3|900021C~35.2~33.5~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;SISTEMAS~129.0~41.7~9.2;OPERATIVOS~173.0~53.0~9.2;N~294.4~6.0~9.2;AP~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2
2|330.0|CANCELACIÓN:~418.2~61.9~9.2
2|339.0|900021C~35.2~33.5~9.2;80~86.4~9.2~9.2;00~109.9~9.2~9.2;SISTEMAS~129.0~41.7~9.2;OPERATIVOS~173.0~53.0~9.2;N~294.4~6.0~9.2;AP~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2;2026-07-31~428.0~42.2~9.2
2|348.0|08:00:18~433.1~32.1~9.2
2|360.8|900022C~35.2~33.5~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;MATEMÁTICAS~129.0~59.0~9.2;DISCRETAS~190.3~46.6~9.2;II~239.2~4.6~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2
2|373.5|CANCELACIÓN:~418.2~61.9~9.2
2|382.5|900022C~35.2~33.5~9.2;80~86.4~9.2~9.2;00~109.9~9.2~9.2;MATEMÁTICAS~129.0~59.0~9.2;DISCRETAS~190.3~46.6~9.2;II~239.2~4.6~9.2;N~294.4~6.0~9.2;AB~312.8~11.0~9.2;SIN~333.3~13.8~9.2;4~360.2~4.6~9.2;2026-07-31~428.0~42.2~9.2
2|391.5|08:11:50~433.4~31.5~9.2
2|404.3|FUNDAM.~129.0~37.6~9.2;PROGRAMACIÓN~168.9~68.8~9.2
2|408.8|900023C~35.2~33.5~9.2;01~86.4~9.2~9.2;00~109.9~9.2~9.2;N~294.4~6.0~9.2;AP~312.8~11.0~9.2;SIN~333.3~13.8~9.2;3~360.2~4.6~9.2
2|413.3|ORIENTADA~129.0~47.5~9.2;A~177.9~5.5~9.2;EVENTOS~185.3~39.3~9.2
2|428.3|Resumen~184.7~37.1~9.2;de~224.1~9.6~9.2;Finalización~236.0~47.2~9.2;por~285.5~13.3~9.2;periodo~301.1~30.2~9.2
2|440.3|Créditos~37.5~33.5~9.2;Matriculados:~73.3~53.6~9.2;14~166.6~9.2~9.2;Núm.~185.5~20.6~9.2;Créd.~208.4~21.1~9.2;Aprobados~231.5~43.5~9.2;:~277.3~2.7~9.2;0~316.9~4.6~9.2;%~333.5~7.3~9.2;Créd.~343.1~21.1~9.2;Aprobados~366.2~43.5~9.2;:~412.0~2.7~9.2;0~464.9~4.6~9.2
2|452.3|Num.~185.5~20.6~9.2;Créd.~208.4~21.1~9.2;Aprobados~231.5~43.5~9.2
2|456.8|Créditos~37.5~33.5~9.2;Acumulados:~72.9~52.3~9.2;35~166.6~9.2~9.2;35~314.6~9.2~9.2;Promedio~333.5~38.0~9.2;Semestral~373.8~39.4~9.2;:~415.6~2.7~9.2
2|461.3|Acumulados:~185.5~52.3~9.2"""
    }
}
