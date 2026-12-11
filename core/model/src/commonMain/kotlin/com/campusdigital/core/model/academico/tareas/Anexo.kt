package com.campusdigital.core.model.academico.tareas

/**
 * Anexo de una tarea (plan 8.5.3 y 6.8).
 *
 * Un archivo (PDF o imagen) guarda [nombreArchivo] y [tamanoBytes]; un enlace
 * guarda [url] y no ocupa espacio. [titulo] es opcional y se muestra en la
 * lista. [archivoId] identifica una copia importada al almacenamiento privado.
 * Los metadatos creados antes de incorporar la copia pueden carecer de ese identificador.
 */
data class Anexo(
    val tipo: TipoDeAnexo,
    val titulo: String? = null,
    val nombreArchivo: String? = null,
    val url: String? = null,
    val tamanoBytes: Long = 0,
    val archivoId: String? = null,
) {
    /** Un enlace no ocupa espacio, pero sí necesita una URL. */
    val esEnlace: Boolean
        get() = tipo == TipoDeAnexo.ENLACE
}
