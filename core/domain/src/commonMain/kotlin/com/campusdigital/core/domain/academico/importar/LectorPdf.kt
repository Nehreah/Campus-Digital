package com.campusdigital.core.domain.academico.importar

import com.campusdigital.core.common.resultado.Resultado
import java.io.InputStream

/** Palabra extraída con su caja; base para anclar columnas por geometría. */
data class FragmentoDeTexto(
    val texto: String,
    val x: Float,
    val y: Float,
    val ancho: Float,
    val alto: Float,
)

/**
 * Bloque de texto extraído de un PDF, con su caja dentro de la página.
 *
 * Las coordenadas usan el sistema ajustado por dirección de PdfBox: `x` crece
 * hacia la derecha e `y` hacia abajo, con el origen en la esquina superior
 * izquierda. Por eso el orden de lectura es `y` y después `x`.
 *
 * [fragmentos] contiene las palabras de la línea con su posición individual.
 * Se añadió en la fase 4.5 para que el analizador pueda anclar las columnas del
 * tabulado sin depender de los espacios del texto plano.
 */
data class BloqueDeTexto(
    val texto: String,
    val x: Float,
    val y: Float,
    val ancho: Float,
    val alto: Float,
    val fragmentos: List<FragmentoDeTexto> = emptyList(),
)

/** Página extraída con su tamaño y sus bloques en orden de lectura. */
data class PaginaPdf(
    val numero: Int,
    val ancho: Float,
    val alto: Float,
    val bloques: List<BloqueDeTexto>,
)

/** Documento completo extraído en memoria (plan 4.2). */
data class DocumentoPdf(
    val paginas: List<PaginaPdf>,
) {
    val totalPaginas: Int
        get() = paginas.size
}

/**
 * Lector de PDF detrás de una interfaz para poder cambiarlo en pruebas.
 *
 * La implementación real usa PdfBox-Android; quien llama solo ve bloques con
 * posición y un `Resultado`, nunca excepciones del parser.
 */
interface LectorPdf {
    /**
     * Extrae el texto de [entrada] sin cerrarla (la cierra quien la abre).
     *
     * Devuelve un fallo seguro si el archivo supera los límites, tarda
     * demasiado o no es un PDF legible.
     */
    suspend fun leer(entrada: InputStream): Resultado<DocumentoPdf>
}