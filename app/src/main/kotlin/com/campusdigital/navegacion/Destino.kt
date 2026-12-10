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
}
