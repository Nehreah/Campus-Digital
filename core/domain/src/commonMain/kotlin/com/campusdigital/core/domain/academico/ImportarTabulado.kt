package com.campusdigital.core.domain.academico

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.DocumentoPdf
import com.campusdigital.core.domain.academico.importar.LectorPdf
import com.campusdigital.core.domain.academico.importar.SelectorDeArchivos
import com.campusdigital.core.domain.academico.tabulado.AnalizadorDeTabla
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.FragmentoDeTabulado
import com.campusdigital.core.domain.academico.tabulado.LineaDeTabulado
import com.campusdigital.core.domain.academico.AnalizadorDeEncabezado
import com.campusdigital.core.domain.academico.tabulado.ValidadorDeImportacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Caso de uso: importa el tabulado del SIRA desde un PDF elegido por el usuario
 * (fase 4.9).
 *
 * Orquesta la lectura del PDF, la extracción de texto con posiciones, el
 * filtrado de cabeceras y pies, el análisis del encabezado (estudiante,
 * programa, correo) y la tabla de asignaturas por geometría, y la validación
 * final. Devuelve la tabla lista para la vista previa o un fallo seguro.
 */
class ImportarTabulado(
    private val lectorPdf: LectorPdf,
    private val selectorDeArchivos: SelectorDeArchivos,
) {
    operator fun invoke(): Resultado<TablaDeTabulado> =
        kotlinx.coroutines.runBlocking {
            withContext(Dispatchers.IO) { ejecutar() }
        }

    private suspend fun ejecutar(): Resultado<TablaDeTabulado> {
        // 1. El usuario elige el PDF.
        val stream = selectorDeArchivos.abrirPdf()
        if (stream is Resultado.Fallo) return stream
        val inputStream = (stream as Resultado.Exito<java.io.InputStream>).valor

        // 2. Lee el PDF y extrae bloques con posición.
        val documento = lectorPdf.leer(inputStream)
        if (documento is Resultado.Fallo) {
            inputStream.close()
            return documento
        }
        inputStream.close()

        // 3. Convierte a líneas ordenadas con fragmentos.
        val lineasPorPagina = LineasDeTabulado.desdeDocumento((documento as Resultado.Exito<DocumentoPdf>).valor)

        // 4. Filtra cabeceras y pies de impresión del navegador.
        val lineasFiltradas = FiltroDePagina.filtrarPaginas(lineasPorPagina)

        // 5. Analiza el encabezado (estudiante, programa, correo).
        // El encabezado está en la primera página, primeras líneas.
        val primeraPagina = lineasFiltradas.firstOrNull() ?: emptyList()
        val encabezado = AnalizadorDeEncabezado.analizar(primeraPagina.map { it.texto })
        if (encabezado is Resultado.Fallo) return encabezado

        // 6. Analiza la tabla de asignaturas por geometría.
        val todasLasLineas = lineasFiltradas.flatten()
        val tabla = AnalizadorDeTabla.analizar(todasLasLineas)
        if (tabla is Resultado.Fallo) return tabla

        // 7. Valida el tabulado (acumula advertencias, no aborta).
        val validada = ValidadorDeImportacion.validar((tabla as Resultado.Exito<TablaDeTabulado>).valor)
        return validada
    }
}

/**
 * Convierte un [DocumentoPdf] en líneas de tabulado con sus fragmentos
 * (fase 4.9).
 *
 * Cada bloque de texto se convierte en una [LineaDeTabulado] manteniendo la
 * página y la coordenada `y` original. Los fragmentos ya vienen del lector
 * con su posición `x`, `y`, ancho y alto.
 */
object LineasDeTabulado {
    fun desdeDocumento(documento: DocumentoPdf): List<List<LineaDeTabulado>> =
        documento.paginas.map { pagina ->
            pagina.bloques.map { bloque ->
                LineaDeTabulado(
                    pagina = pagina.numero,
                    y = bloque.y,
                    fragmentos = bloque.fragmentos.map { fragmento ->
                        FragmentoDeTabulado(
                            texto = fragmento.texto,
                            x = fragmento.x,
                            y = fragmento.y,
                            ancho = fragmento.ancho,
                            alto = fragmento.alto,
                        )
                    },
                )
            }
        }
}