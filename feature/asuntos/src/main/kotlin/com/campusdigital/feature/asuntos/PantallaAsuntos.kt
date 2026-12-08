package com.campusdigital.feature.asuntos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/** Pantalla de asuntos estudiantiles. Se completa en la fase 14. */
@Composable
fun PantallaAsuntos(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Asuntos estudiantiles", subtitulo = "Comunidad y participación")
        EstadoVacio(
            titulo = "En construcción",
            mensaje =
                "Denuncias, consejería y autosuficiencia estudiantil. " +
                    "Necesitamos a la comunidad para empezar a operar.",
        )
    }
}
