package com.campusdigital.feature.campus

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/** Pantalla de campus. Se completa en las fases 11 y 12. */
@Composable
fun PantallaCampus(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Campus", subtitulo = "Sede Meléndez")
        EstadoVacio(
            titulo = "Explora el campus",
            mensaje = "Aquí encontrarás los edificios, zonas y espacios deportivos y culturales.",
        )
    }
}
