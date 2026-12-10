package com.campusdigital.platform.pdf

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.DocumentoPdf
import com.campusdigital.core.domain.academico.importar.LectorPdf
import com.campusdigital.core.domain.academico.importar.PaginaPdf
import com.campusdigital.core.domain.academico.importar.BloqueDeTexto
import com.campusdigital.core.domain.academico.importar.FragmentoDeTexto
import java.io.InputStream

/**
 * Lector de PDF detrás de una interfaz para poder cambiarlo en pruebas.
 *
 * La implementación real usa PdfBox-Android; quien llama solo ve bloques con
 * posición y un `Resultado`, nunca excepciones del parser.
 *
 * Esta interfaz se reexporta desde `:core:domain` para que el dominio no
 * dependa de Android.
 */
typealias LectorPdf = com.campusdigital.core.domain.academico.importar.LectorPdf

/**
 * Reexporta los tipos de datos del dominio para que el módulo `:platform:pdf`
 * pueda usarlos sin duplicarlos. Las anotaciones @Serializable están en el
 * dominio.
 */
typealias DocumentoPdf = com.campusdigital.core.domain.academico.importar.DocumentoPdf
typealias PaginaPdf = com.campusdigital.core.domain.academico.importar.PaginaPdf
typealias BloqueDeTexto = com.campusdigital.core.domain.academico.importar.BloqueDeTexto
typealias FragmentoDeTexto = com.campusdigital.core.domain.academico.importar.FragmentoDeTexto