package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/** Pantalla de historia. Se completa en la fase 15. */
@Composable
fun PantallaHistoria(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Historia", subtitulo = "Movimiento estudiantil")
        EstadoVacio(
            titulo = "Línea de tiempo",
            mensaje = "Univalle, Cali, Colombia y Latinoamérica, con fuentes verificables.",
        )
    }
}
