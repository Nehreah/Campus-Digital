package com.campusdigital.core.domain.academico.importar

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado

/**
 * Selector de archivos del sistema (Storage Access Framework).
 *
 * La interfaz se usa para abrir un PDF del tabulado sin pedir permisos de
 * almacenamiento: el usuario elige el archivo y la app recibe un `InputStream`
 * que puede leer una sola vez. La implementación Android usa `ActivityResultContracts.OpenDocument`.
 */
interface SelectorDeArchivos {
    /**
     * Abre el selector del sistema para elegir un PDF.
     *
     * Devuelve un `InputStream` que debe cerrarse tras la lectura. Si el usuario
     * cancela, devuelve un fallo `usuario_cancelo`.
     */
    suspend fun abrirPdf(): Resultado<java.io.InputStream>
}