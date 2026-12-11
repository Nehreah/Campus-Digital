package com.campusdigital.core.domain.academico.importar

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.common.resultado.map
import com.campusdigital.core.domain.academico.AnalizadorDeEncabezado
import com.campusdigital.core.domain.academico.EncabezadoSira
import com.campusdigital.core.domain.academico.FiltroDePagina
import com.campusdigital.core.domain.academico.tabulado.AnalizadorDeTabla
import com.campusdigital.core.domain.academico.tabulado.FragmentoDeTabulado
import com.campusdigital.core.domain.academico.tabulado.LineaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.comprobarResumen

/** Encabezado y tabla del SIRA que se revisan antes de guardar. */
data class TabuladoAnalizado(
    val encabezado: EncabezadoSira,
    val tabla: TablaDeTabulado,
)

/** Analiza en memoria el texto con posiciones de un PDF del SIRA. */
fun analizarTabulado(documento: DocumentoPdf): Resultado<TabuladoAnalizado> {
    val paginas =
        documento.paginas.sortedBy { it.numero }.map { pagina ->
            pagina.bloques.sortedWith(compareBy({ it.y }, { it.x })).map { bloque ->
                val palabras = bloque.fragmentos.map { FragmentoDeTabulado(it.texto, it.x, it.y, it.ancho, it.alto) }
                LineaDeTabulado(
                    pagina.numero,
                    bloque.y,
                    palabras.ifEmpty { listOf(FragmentoDeTabulado(bloque.texto, bloque.x, bloque.y)) },
                )
            }
        }
    val lineas = FiltroDePagina.filtrarPaginas(paginas, LineaDeTabulado::texto).flatten()
    val encabezado =
        when (val resultado = AnalizadorDeEncabezado.analizar(lineas.map { it.texto })) {
            is Resultado.Exito -> resultado.valor
            is Resultado.Fallo -> return resultado
        }
    return AnalizadorDeTabla.analizar(lineas).map { tabla ->
        val advertencias = encabezado.advertencias + tabla.advertencias + comprobarResumen(tabla)
        TabuladoAnalizado(encabezado, tabla.copy(advertencias = advertencias))
    }
}
