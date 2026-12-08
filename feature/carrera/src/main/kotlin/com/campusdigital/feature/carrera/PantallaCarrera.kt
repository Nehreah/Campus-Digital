package com.campusdigital.feature.carrera

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/** Pantalla de carrera (historial, métricas y tareas). Se completa en la fase 5. */
@Composable
fun PantallaCarrera(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Carrera", subtitulo = "Historial por semestres")
        EstadoVacio(
            titulo = "Sin historial todavía",
            mensaje =
                "Cuando importes el tabulado del SIRA verás aquí tus semestres, " +
                    "promedios y tareas.",
        )
    }
}
