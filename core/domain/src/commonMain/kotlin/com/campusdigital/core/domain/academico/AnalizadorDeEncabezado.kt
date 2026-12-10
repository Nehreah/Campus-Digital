package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.ValidadorDeCorreo
import com.campusdigital.core.model.academico.ProgramaAcademico

/**
 * Lee el encabezado del tabulado del SIRA (plan 4.4).
 *
 * Se trabaja sobre líneas ya ordenadas por posición y sin cabecera ni pie de
 * impresión ([FiltroDePagina]). El formato real del anexo 15.2 es:
 *
 * ```
 * Estudiante : 202535936 -- CONTRERAS DIAZ JAVIER FELIPE
 * Documento: C.C. 1144192002                         ← se ignora
 * Programa Académico : 2724-00-NOC-TECNOLOGÍA EN DESARROLLO DE
 * SOFTWARE
 * Email Institucional: nombre@correounivalle.edu.co
 * ```
 *
 * El programa trae cuatro partes separadas por guiones (código, dos dígitos,
 * jornada y nombre) y el nombre puede continuar en la línea siguiente. El
 * nombre del estudiante se normaliza, pero el documento de identidad nunca se
 * lee ni se guarda.
 */
object AnalizadorDeEncabezado {
    private const val MAXIMO_LINEAS_DE_PROGRAMA = 2

    private val ESTUDIANTE =
        Regex(
            pattern = """Estudiante\s*:\s*(\d{4,20})\s*-+\s*(.+)""",
            option = RegexOption.IGNORE_CASE,
        )

    private val PROGRAMA =
        Regex(
            pattern =
                """Programa\s+Acad[eé]mico\s*:\s*([0-9A-Za-z]+)\s*-\s*(\d{2})\s*-\s*""" +
                    """([A-Za-z]{2,8})\s*-\s*(.+)""",
            option = RegexOption.IGNORE_CASE,
        )

    private val CORREO =
        Regex(
            pattern = """(?:Email|Correo)\s+Institucional\s*:\s*(\S+@\S+)""",
            option = RegexOption.IGNORE_CASE,
        )

    /**
     * Analiza [lineas] y devuelve el encabezado.
     *
     * Falla con `estudiante_ilegible` solo si no se encuentra el bloque del
     * estudiante. El programa y el correo son opcionales: si faltan, el
     * resultado sigue siendo un éxito con sus advertencias.
     */
    fun analizar(lineas: List<String>): Resultado<EncabezadoSira> {
        val estudiante =
            buscarEstudiante(lineas)
                ?: return Resultado.Fallo(
                    ErrorDeOperacion(
                        codigo = "estudiante_ilegible",
                        mensaje = "No se encontró el estudiante en el tabulado.",
                    ),
                )

        val advertencias = mutableListOf<AdvertenciaDeImportacion>()

        val programa = buscarPrograma(lineas)
        if (programa == null) {
            advertencias +=
                AdvertenciaDeImportacion(
                    codigo = "programa_ilegible",
                    mensaje = "No se pudo leer el programa académico.",
                )
        }

        val correo = buscarCorreo(lineas)
        if (correo == null) {
            advertencias +=
                AdvertenciaDeImportacion(
                    codigo = "correo_ilegible",
                    mensaje = "No se pudo leer el correo institucional.",
                )
        }

        return Resultado.Exito(
            EncabezadoSira(
                estudiante = estudiante,
                programa = programa,
                correoInstitucional = correo,
                advertencias = advertencias,
            ),
        )
    }

    private fun buscarEstudiante(lineas: List<String>): EstudianteSira? {
        for (linea in lineas) {
            val coincidencia = ESTUDIANTE.find(linea) ?: continue
            val nombre = NormalizadorDeNombre.normalizar(coincidencia.groupValues[2])
            if (nombre.isNotEmpty()) {
                return EstudianteSira(
                    codigo = coincidencia.groupValues[1],
                    nombre = nombre,
                )
            }
        }
        return null
    }

    private fun buscarPrograma(lineas: List<String>): ProgramaAcademico? {
        lineas.forEachIndexed { indice, linea ->
            val coincidencia = PROGRAMA.find(linea) ?: return@forEachIndexed
            val nombre = StringBuilder(ESPACIOS.replace(coincidencia.groupValues[4], " "))
            unirContinuacion(lineas, indice + 1, nombre)
            return ProgramaAcademico(
                codigo = coincidencia.groupValues[1],
                nombre = ESPACIOS.replace(nombre.toString(), " ").trim(),
                jornada = coincidencia.groupValues[3].uppercase(),
            )
        }
        return null
    }

    /** Une hasta [MAXIMO_LINEAS_DE_PROGRAMA] líneas que continúen el nombre. */
    private fun unirContinuacion(
        lineas: List<String>,
        desde: Int,
        nombre: StringBuilder,
    ) {
        var agregadas = 0
        var indice = desde
        while (indice < lineas.size && agregadas < MAXIMO_LINEAS_DE_PROGRAMA) {
            val linea = lineas[indice].trim()
            if (!esContinuacionDePrograma(linea)) break
            nombre.append(' ').append(linea)
            agregadas += 1
            indice += 1
        }
    }

    /**
     * Una línea continúa el programa si está en mayúsculas, no trae etiqueta
     * (`Email Institucional:`) y no es una marca de impresión.
     */
    private fun esContinuacionDePrograma(linea: String): Boolean {
        if (linea.isEmpty() || linea.contains(':')) return false
        if (linea.length > LARGO_MAXIMO_DE_CONTINUACION) return false
        if (linea.none { it.isLetter() }) return false
        return linea == linea.uppercase()
    }

    private fun buscarCorreo(lineas: List<String>): String? {
        for (linea in lineas) {
            val correo = CORREO.find(linea)?.groupValues?.get(1) ?: continue
            if (ValidadorDeCorreo.validar(correo) == null) return correo
        }
        return null
    }

    private const val LARGO_MAXIMO_DE_CONTINUACION = 80
    private val ESPACIOS = Regex("\\s+")
}
