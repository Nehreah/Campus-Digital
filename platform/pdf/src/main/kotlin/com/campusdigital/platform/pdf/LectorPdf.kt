package com.campusdigital.platform.pdf

import com.campusdigital.core.common.resultado.Resultado
import java.io.InputStream

/**
 * Lector de PDF detrás de una interfaz para poder cambiarlo en pruebas.
 *
 * La implementación real usa PdfBox-Android; quien llama solo ve bloques con
 * posición y un `Resultado`, nunca excepciones del parser.
 *
 * Quien abre [InputStream] también se encarga de cerrarlo.
 */
interface LectorPdf {
    suspend fun leer(entrada: InputStream): Resultado<DocumentoPdf>
}

/**
 * Reexporta los tipos de datos del dominio para que el módulo `:platform:pdf`
 * pueda usarlos sin duplicarlos.
 */
typealias DocumentoPdf = com.campusdigital.core.domain.academico.importar.DocumentoPdf
typealias PaginaPdf = com.campusdigital.core.domain.academico.importar.PaginaPdf
typealias BloqueDeTexto = com.campusdigital.core.domain.academico.importar.BloqueDeTexto
typealias FragmentoDeTexto = com.campusdigital.core.domain.academico.importar.FragmentoDeTexto
