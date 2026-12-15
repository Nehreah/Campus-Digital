package com.campusdigital.navegacion

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.ui.graphics.vector.ImageVector

/** Los cinco destinos de la barra inferior (sección 8.1 del plan). */
enum class Destino(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector,
) {
    PERFIL("perfil", "Perfil", Icons.Filled.Person),
    CARRERA("carrera", "Carrera", Icons.Filled.School),
    CAMPUS("campus", "Campus", Icons.Filled.Map),
    ASUNTOS("asuntos", "Asuntos", Icons.Filled.Groups),
    HISTORIA("historia", "Historia", Icons.Filled.History),
}

/** Rutas adicionales que no están en la barra inferior. */
object RutasExtra {
    const val VISTA_PREVIA_IMPORTACION = "vista-previa-importacion"
    const val COMPARTIR_BLUETOOTH = "perfil/bluetooth"
    const val TAREAS = "tareas"
    const val ARCHIVO_TAREAS = "tareas/archivo"
    const val ASIGNATURA_TAREAS = "tareas/asignatura"
    const val NUEVA_TAREA = "tareas/nueva"
    const val EDITAR_TAREA = "tareas/editar"

    /**
     * Ruta de una asignatura con las claves que la identifican.
     *
     * Los códigos y grupos del SIRA son alfanuméricos sin barras, así que se
     * pueden usar tal cual como segmentos de la ruta. Al viajar como argumentos
     * de navegación, la pantalla se recupera tras girar o recrear la actividad.
     */
    fun asignaturaTareas(
        periodo: String,
        programa: String,
        codigo: String,
        grupo: String,
    ): String = "$ASIGNATURA_TAREAS/$periodo/$programa/$codigo/$grupo"

    /** Ruta para crear una tarea en la asignatura indicada. */
    fun nuevaTarea(
        periodo: String,
        programa: String,
        codigo: String,
        grupo: String,
    ): String = "$NUEVA_TAREA/$periodo/$programa/$codigo/$grupo"

    /** Ruta para editar una tarea existente de la asignatura. */
    fun editarTarea(
        periodo: String,
        programa: String,
        codigo: String,
        grupo: String,
        id: String,
    ): String = "$EDITAR_TAREA/$periodo/$programa/$codigo/$grupo/$id"
}
