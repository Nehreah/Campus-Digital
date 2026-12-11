package com.campusdigital.core.domain.academico.tabulado

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.AnalizadorDePeriodo
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlin.math.abs

/**
 * Extrae la tabla del tabulado anclando las columnas por la posición de los
 * encabezados (plan 4.5) y completa cancelaciones, estímulo y sumas de control
 * (plan 4.6).
 *
 * El lector de PDF entrega palabras con su caja. Este analizador:
 *
 * 1. Localiza el encabezado (`CÓDIGO`, `GR`, `SDE`, `ASIGNATURA`, `CRD`, `CAL`…)
 *    y guarda la coordenada `x` de cada columna. Si una página no repite el
 *    encabezado, se reutiliza el de la última página.
 * 2. Toma como inicio de fila cada línea que tenga un código en la columna de
 *    código y un grupo en la columna `GR`.
 * 3. Junta las palabras de la columna `ASIGNATURA` que están a la misma altura
 *    o en las líneas inmediatamente anterior y posterior de la fila, así los
 *    nombres de dos líneas quedan completos.
 * 4. Asocia la fecha de cancelación a la fila cuya altura está más cerca, usando
 *    la etiqueta `CANCELACIÓN:` como contexto para no confundirla con una
 *    reactivación.
 * 5. Lee créditos y calificación de las columnas `CRD` y `CAL`, y las sumas de
 *    control y el estímulo del bloque de resumen de cada periodo.
 */
@Suppress("TooManyFunctions")
object AnalizadorDeTabla {
    private const val TOLERANCIA_COLUMNA = 12f
    private const val DISTANCIA_MAXIMA_NOMBRE = 24f
    private const val DISTANCIA_MAXIMA_CANCELACION = 30f
    private const val DISTANCIA_MAXIMA_ETIQUETA = 40f

    private val CODIGO = Regex("""^\d{5,7}[A-Za-z]?$""")
    private val GRUPO = Regex("""^\d{1,2}$""")
    private val NOTA = Regex("""^[0-5](?:[.,]\d{1,2})?$""")
    private val FECHA = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val ROTULO_PERIODO = Regex("""\bPERIODO\s*:""", RegexOption.IGNORE_CASE)

    private val MARCAS_ESTRUCTURALES =
        listOf(
            "resumen de finalización",
            "créditos matriculados",
            "créditos acumulados",
            "promedio semestral",
            "promedio total acumulado",
            "fecha matricula",
            "estímulos académico",
            "cancelación",
            "reactivación",
            "num. créd",
            "% créd",
            "sistema de registro",
            "http",
        )

    /** Analiza las líneas ya ordenadas por página y altura. */
    fun analizar(lineas: List<LineaDeTabulado>): Resultado<TablaDeTabulado> {
        val ordenadas =
            lineas
                .filter { it.fragmentos.isNotEmpty() }
                .sortedWith(compareBy({ it.pagina }, { it.y }, { it.fragmentos.minOf { fragmento -> fragmento.x } }))

        if (ordenadas.isEmpty()) return fallo("tabulado_vacio", "El tabulado no tiene texto legible.")

        val columnasPorPagina = mutableMapOf<Int, Columnas>()
        val anclasPorPagina = mutableMapOf<Int, MutableList<AnclaDeColumna>>()
        var columnasVigentes: Columnas? = null
        val marcadores = mutableListOf<MarcadorDePeriodo>()
        val filas = mutableListOf<FilaPendiente>()
        val indicesDeFilas = mutableSetOf<Int>()
        val advertencias = mutableListOf<AdvertenciaDeImportacion>()

        ordenadas.forEachIndexed { indice, linea ->
            val anclasLinea = anclasDe(linea)
            if (anclasLinea.isNotEmpty()) {
                anclasPorPagina.getOrPut(linea.pagina) { mutableListOf() } += anclasLinea
            }

            val columnas = columnasDe(linea, anclasPorPagina[linea.pagina].orEmpty())
            if (columnas != null) {
                columnasPorPagina[linea.pagina] = columnas
                columnasVigentes = columnas
                return@forEachIndexed
            }

            if (ROTULO_PERIODO.containsMatchIn(linea.texto)) {
                when (val resultado = AnalizadorDePeriodo.analizar(linea.texto)) {
                    is Resultado.Exito -> marcadores += MarcadorDePeriodo(linea.pagina, linea.y, resultado.valor)
                    is Resultado.Fallo ->
                        advertencias +=
                            AdvertenciaDeImportacion(
                                codigo = resultado.error.codigo,
                                mensaje = "No se pudo leer un periodo del tabulado.",
                            )
                }
                return@forEachIndexed
            }

            val columnasDeLaPagina = columnasPorPagina[linea.pagina] ?: columnasVigentes ?: return@forEachIndexed
            val fila = filaDe(linea, columnasDeLaPagina, marcadores, advertencias) ?: return@forEachIndexed
            filas += fila
            indicesDeFilas += indice
        }

        if (columnasPorPagina.isEmpty()) {
            return fallo("tabla_ilegible", "No se encontró el encabezado de la tabla de asignaturas.")
        }

        unirNombres(ordenadas, indicesDeFilas, filas, columnasPorPagina, columnasVigentes)
        unirCancelaciones(ordenadas, filas, columnasPorPagina, columnasVigentes)

        val resumenes = resumenesDe(ordenadas, marcadores)
        val tablas = construirTablas(filas, marcadores, resumenes, advertencias)
        return Resultado.Exito(
            TablaDeTabulado(
                periodos = tablas,
                promedioAcumulado = AnalizadorDeResumen.promedioAcumulado(ordenadas.joinToString("\n") { it.texto }),
                advertencias = advertencias,
            ),
        )
    }

    private fun filaDe(
        linea: LineaDeTabulado,
        columnas: Columnas,
        marcadores: List<MarcadorDePeriodo>,
        advertencias: MutableList<AdvertenciaDeImportacion>,
    ): FilaPendiente? {
        val codigo = columnas.fragmentosDe(linea, TipoDeColumna.CODIGO).firstOrNull { CODIGO.matches(it.texto) }?.texto
        val grupo = columnas.fragmentosDe(linea, TipoDeColumna.GRUPO).firstOrNull { GRUPO.matches(it.texto) }?.texto
        if (codigo == null || grupo == null) return null

        val periodo =
            periodoDe(linea.pagina, linea.y, marcadores)
                ?: run {
                    advertencias +=
                        AdvertenciaDeImportacion(
                            codigo = "fila_sin_periodo",
                            mensaje = "La asignatura $codigo aparece antes del primer periodo.",
                        )
                    return null
                }

        val creditos =
            columnas
                .fragmentosDe(linea, TipoDeColumna.CREDITOS)
                .firstNotNullOfOrNull { it.texto.toIntOrNull()?.takeIf { valor -> valor in 1..20 } }
        if (creditos == null) {
            advertencias +=
                AdvertenciaDeImportacion(
                    codigo = "creditos_ilegibles",
                    mensaje = "No se pudieron leer los créditos de $codigo ($grupo).",
                )
        }

        val nota =
            columnas
                .fragmentosDe(linea, TipoDeColumna.CALIFICACION)
                .firstOrNull { NOTA.matches(it.texto) }
                ?.texto
                ?.replace(',', '.')
                ?.toDoubleOrNull()

        return FilaPendiente(
            pagina = linea.pagina,
            y = linea.y,
            periodo = periodo,
            codigo = codigo,
            grupo = grupo,
            creditos = creditos ?: 0,
            nota = nota,
            nombre =
                mutableListOf<Pair<Float, String>>().apply {
                    val enLinea = columnas.fragmentosDe(linea, TipoDeColumna.ASIGNATURA).map { it.texto }
                    if (enLinea.isNotEmpty()) add(linea.y to enLinea.joinToString(" "))
                },
        )
    }

    /**
     * Asigna a la fila más cercana las palabras de `ASIGNATURA` que ocupan las
     * líneas de su nombre. Es el paso que une nombres de dos o más líneas.
     */
    private fun unirNombres(
        lineas: List<LineaDeTabulado>,
        indicesDeFilas: Set<Int>,
        filas: List<FilaPendiente>,
        columnasPorPagina: Map<Int, Columnas>,
        columnasVigentes: Columnas?,
    ) {
        val filasPorPagina = filas.groupBy { it.pagina }
        lineas.forEachIndexed { indice, linea ->
            if (indice in indicesDeFilas || esEstructural(linea.texto) || esEncabezado(linea)) {
                // Las filas, los encabezados y los textos estructurales no
                // aportan palabras al nombre de una asignatura.
                return@forEachIndexed
            }
            val columnas = columnasPorPagina[linea.pagina] ?: columnasVigentes ?: return@forEachIndexed
            val palabras =
                columnas
                    .fragmentosDe(linea, TipoDeColumna.ASIGNATURA)
                    .filter { fragmento ->
                        fragmento.texto.any { it.isLetter() } && fragmento.texto.none { it.isDigit() }
                    }
            if (palabras.isEmpty()) return@forEachIndexed

            val fila =
                filasPorPagina[linea.pagina]
                    ?.minByOrNull { abs(it.y - linea.y) }
                    ?.takeIf { abs(it.y - linea.y) <= DISTANCIA_MAXIMA_NOMBRE }
                    ?: return@forEachIndexed
            fila.nombre += linea.y to palabras.joinToString(" ") { it.texto }
        }
    }

    /**
     * Asocia las fechas de la columna de cancelación a la fila más cercana.
     *
     * La etiqueta `CANCELACIÓN:` sirve de contexto: una fecha bajo
     * `REACTIVACIÓN:` no marca la asignatura como cancelada.
     */
    @Suppress("CyclomaticComplexMethod") // Dos pasadas geométricas sobre la misma lista.
    private fun unirCancelaciones(
        lineas: List<LineaDeTabulado>,
        filas: List<FilaPendiente>,
        columnasPorPagina: Map<Int, Columnas>,
        columnasVigentes: Columnas?,
    ) {
        val etiquetas = mutableMapOf<Int, MutableList<Pair<Float, Boolean>>>()
        lineas.forEach { linea ->
            val columnas = columnasPorPagina[linea.pagina] ?: columnasVigentes ?: return@forEach
            columnas.fragmentosDe(linea, TipoDeColumna.CANCELACION).forEach { fragmento ->
                val texto = fragmento.texto.uppercase()
                val esCancelacion = texto.contains("CANCELACIÓN") || texto.contains("CANCELACION")
                val esReactivacion = texto.contains("REACTIVACIÓN") || texto.contains("REACTIVACION")
                if (esCancelacion || esReactivacion) {
                    etiquetas.getOrPut(linea.pagina) { mutableListOf() } += fragmento.y to esCancelacion
                }
            }
        }
        etiquetas.values.forEach { lista -> lista.sortBy { (altura, _) -> altura } }

        val filasPorPagina = filas.groupBy { it.pagina }
        lineas.forEach { linea ->
            val columnas = columnasPorPagina[linea.pagina] ?: columnasVigentes ?: return@forEach
            val fecha =
                columnas
                    .fragmentosDe(linea, TipoDeColumna.CANCELACION)
                    .firstOrNull { FECHA.matches(it.texto) }
                    ?.texto
                    ?: return@forEach
            val etiqueta =
                etiquetas[linea.pagina]
                    ?.lastOrNull { (altura, _) -> altura <= linea.y && linea.y - altura <= DISTANCIA_MAXIMA_ETIQUETA }
                    ?: return@forEach
            if (!etiqueta.second) return@forEach

            val fila =
                filasPorPagina[linea.pagina]
                    ?.minByOrNull { abs(it.y - linea.y) }
                    ?.takeIf { abs(it.y - linea.y) <= DISTANCIA_MAXIMA_CANCELACION }
                    ?: return@forEach
            fila.cancelada = true
            fila.fechaCancelacion = fecha
        }
    }

    /** Concatena el texto de cada periodo y delega la lectura del resumen. */
    private fun resumenesDe(
        lineas: List<LineaDeTabulado>,
        marcadores: List<MarcadorDePeriodo>,
    ): Map<String, ResumenDePeriodo> {
        val textos = LinkedHashMap<String, StringBuilder>()
        marcadores.forEach { marcador -> textos.getOrPut(marcador.periodo.clave) { StringBuilder() } }
        lineas.forEach { linea ->
            val periodo = periodoDe(linea.pagina, linea.y, marcadores) ?: return@forEach
            textos[periodo.clave]?.append(linea.texto)?.append('\n')
        }
        return textos.mapValues { (_, texto) -> AnalizadorDeResumen.analizar(texto.toString()) }
    }

    private fun construirTablas(
        filas: List<FilaPendiente>,
        marcadores: List<MarcadorDePeriodo>,
        resumenes: Map<String, ResumenDePeriodo>,
        advertencias: MutableList<AdvertenciaDeImportacion>,
    ): List<TablaDePeriodo> {
        val porPeriodo = LinkedHashMap<String, Pair<PeriodoAcademico, MutableList<AsignaturaCursada>>>()
        marcadores.forEach { marcador ->
            porPeriodo.getOrPut(marcador.periodo.clave) { marcador.periodo to mutableListOf() }
        }

        filas.forEach { fila ->
            val nombre =
                fila.nombre
                    .sortedBy { (altura, _) -> altura }
                    .joinToString(" ") { (_, texto) -> texto }
                    .replace(ESPACIOS, " ")
                    .trim()
            val nombreFinal =
                if (nombre.isEmpty()) {
                    advertencias +=
                        AdvertenciaDeImportacion(
                            codigo = "nombre_ilegible",
                            mensaje = "No se pudo leer el nombre de ${fila.codigo} (${fila.grupo}).",
                        )
                    "Asignatura ${fila.codigo}"
                } else {
                    nombre
                }

            val entrada =
                porPeriodo.getOrPut(fila.periodo.clave) {
                    fila.periodo to mutableListOf()
                }
            entrada.second +=
                AsignaturaCursada(
                    periodo = fila.periodo,
                    codigo = fila.codigo,
                    grupo = fila.grupo,
                    nombre = nombreFinal,
                    creditos = fila.creditos,
                    nota = fila.nota,
                    estado = if (fila.cancelada) EstadoAsignatura.CANCELADA else EstadoAsignatura.CURSADA,
                    fechaCancelacion = fila.fechaCancelacion,
                )
        }

        val tablas =
            porPeriodo.values.map { (periodo, asignaturas) ->
                TablaDePeriodo(
                    periodo = periodo,
                    asignaturas = asignaturas,
                    resumen = resumenes[periodo.clave] ?: ResumenDePeriodo(),
                )
            }
        if (tablas.all { it.asignaturas.isEmpty() }) {
            advertencias +=
                AdvertenciaDeImportacion(
                    codigo = "sin_asignaturas",
                    mensaje = "El tabulado no trae filas de asignaturas legibles.",
                )
        }
        return tablas
    }

    private fun periodoDe(
        pagina: Int,
        y: Float,
        marcadores: List<MarcadorDePeriodo>,
    ): PeriodoAcademico? =
        marcadores
            .lastOrNull { marcador ->
                marcador.pagina < pagina || (marcador.pagina == pagina && marcador.y <= y)
            }?.periodo

    /**
     * Anclas de una línea de encabezado. El SIRA parte el rótulo de
     * cancelación en varias líneas (`CANCELACIÓN/`, el encabezado principal y
     * `REACTIVACIÓN`), así que las anclas se acumulan por página antes de
     * construir las columnas.
     */
    private fun anclasDe(linea: LineaDeTabulado): List<AnclaDeColumna> =
        linea.fragmentos.mapNotNull { fragmento ->
            tipoDeEncabezado(fragmento.texto)?.let { tipo -> AnclaDeColumna(tipo, fragmento.x) }
        }

    private fun esEncabezado(linea: LineaDeTabulado): Boolean = anclasDe(linea).isNotEmpty()

    private fun columnasDe(
        linea: LineaDeTabulado,
        anclasAcumuladas: List<AnclaDeColumna>,
    ): Columnas? {
        val propias = anclasDe(linea)
        val tieneCodigo = propias.any { it.tipo == TipoDeColumna.CODIGO }
        val tieneAsignatura = propias.any { it.tipo == TipoDeColumna.ASIGNATURA }
        if (!tieneCodigo || !tieneAsignatura) return null

        val anclas =
            (anclasAcumuladas + propias)
                .distinctBy { ancla -> ancla.tipo to ancla.x }
                .sortedBy { ancla -> ancla.x }
        return Columnas(anclas)
    }

    private fun tipoDeEncabezado(texto: String): TipoDeColumna? =
        when {
            texto.equals("CÓDIGO", ignoreCase = true) || texto.equals("CODIGO", ignoreCase = true) ->
                TipoDeColumna.CODIGO
            texto.equals("GR", ignoreCase = true) -> TipoDeColumna.GRUPO
            texto.equals("SDE", ignoreCase = true) -> TipoDeColumna.SDE
            texto.startsWith("ASIGNATURA", ignoreCase = true) -> TipoDeColumna.ASIGNATURA
            texto.equals("TM", ignoreCase = true) -> TipoDeColumna.TM
            texto.equals("FUN", ignoreCase = true) -> TipoDeColumna.FUN
            texto.equals("COM", ignoreCase = true) -> TipoDeColumna.COM
            texto.equals("CRD", ignoreCase = true) -> TipoDeColumna.CREDITOS
            texto.equals("CAL", ignoreCase = true) -> TipoDeColumna.CALIFICACION
            texto.startsWith("CANCELACIÓN", ignoreCase = true) ||
                texto.startsWith("CANCELACION", ignoreCase = true) -> TipoDeColumna.CANCELACION
            else -> null
        }

    private fun esEstructural(texto: String): Boolean {
        val minusculas = texto.lowercase()
        return MARCAS_ESTRUCTURALES.any { minusculas.contains(it) } || ROTULO_PERIODO.containsMatchIn(texto)
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))

    private enum class TipoDeColumna {
        CODIGO,
        GRUPO,
        SDE,
        ASIGNATURA,
        TM,
        FUN,
        COM,
        CREDITOS,
        CALIFICACION,
        CANCELACION,
    }

    private data class AnclaDeColumna(
        val tipo: TipoDeColumna,
        val x: Float,
    )

    private data class Columnas(
        val anclas: List<AnclaDeColumna>,
    ) {
        /** La columna cuyo inicio queda más a la derecha sin pasarse de la palabra. */
        fun tipoDe(fragmento: FragmentoDeTabulado): TipoDeColumna? =
            anclas
                .filter { it.x <= fragmento.x + TOLERANCIA_COLUMNA }
                .maxByOrNull { it.x }
                ?.tipo

        fun fragmentosDe(
            linea: LineaDeTabulado,
            tipo: TipoDeColumna,
        ): List<FragmentoDeTabulado> =
            linea.fragmentos
                .filter { fragmento -> tipoDe(fragmento) == tipo }
                .sortedBy { it.x }
    }

    private data class MarcadorDePeriodo(
        val pagina: Int,
        val y: Float,
        val periodo: PeriodoAcademico,
    )

    @Suppress("LongParameterList") // Es un acumulador interno de una fila ya validada.
    private class FilaPendiente(
        val pagina: Int,
        val y: Float,
        val periodo: PeriodoAcademico,
        val codigo: String,
        val grupo: String,
        val creditos: Int,
        val nota: Double?,
        val nombre: MutableList<Pair<Float, String>>,
        var cancelada: Boolean = false,
        var fechaCancelacion: String? = null,
    )

    private val ESPACIOS = Regex("\\s+")
}
