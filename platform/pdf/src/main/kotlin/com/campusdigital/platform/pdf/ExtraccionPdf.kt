package com.campusdigital.platform.pdf

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition

/**
 * Extrae las páginas de [documento] como bloques con posición (plan 4.2).
 *
 * Se separa del lector Android para poder probar el orden de lectura en JVM
 * con un PDF generado por la propia prueba.
 */
internal fun extraerPaginas(
    documento: PDDocument,
    limites: LimitesDePdf,
): List<PaginaPdf> {
    val extractor = ExtractorDeBloques(limites)
    extractor.getText(documento)
    return extractor.paginas
}

/**
 * Recorre el PDF con PdfBox y guarda cada línea como un bloque con su caja.
 *
 * `sortByPosition` hace que PdfBox entregue las páginas, y dentro de cada una
 * las líneas, en orden de lectura aunque el PDF las escriba desordenadas.
 */
private class ExtractorDeBloques(
    private val limites: LimitesDePdf,
) : PDFTextStripper() {
    private val inicio = System.nanoTime()
    private val bloques = mutableListOf<BloqueDeTexto>()

    val paginas = mutableListOf<PaginaPdf>()

    init {
        sortByPosition = true
    }

    override fun startPage(pagina: PDPage) {
        super.startPage(pagina)
        comprobarTiempo()
        bloques.clear()
    }

    override fun endPage(pagina: PDPage) {
        comprobarTiempo()
        val caja = pagina.cropBox ?: pagina.mediaBox
        paginas +=
            PaginaPdf(
                numero = currentPageNo,
                ancho = caja.width,
                alto = caja.height,
                bloques = bloques.toList(),
            )
        super.endPage(pagina)
    }

    override fun writeString(
        texto: String,
        posiciones: List<TextPosition>,
    ) {
        comprobarTiempo()
        val limpio = texto.trim()
        if (limpio.isEmpty() || posiciones.isEmpty()) return
        val izquierda = posiciones.minOf { it.xDirAdj }
        val arriba = posiciones.minOf { it.yDirAdj }
        val derecha = posiciones.maxOf { it.xDirAdj + it.widthDirAdj }
        val abajo = posiciones.maxOf { it.yDirAdj + it.heightDir }
        bloques +=
            BloqueDeTexto(
                texto = limpio,
                x = izquierda,
                y = arriba,
                ancho = derecha - izquierda,
                alto = abajo - arriba,
            )
    }

    private fun comprobarTiempo() {
        val transcurrido = (System.nanoTime() - inicio) / 1_000_000
        if (transcurrido > limites.tiempoMaximoMs) throw TiempoExcedido()
    }
}
