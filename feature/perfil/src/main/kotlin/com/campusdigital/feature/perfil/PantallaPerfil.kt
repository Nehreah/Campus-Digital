package com.campusdigital.feature.perfil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/** Pantalla de perfil. Se completa en la fase 3. */
@Composable
fun PantallaPerfil(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Perfil", subtitulo = "Tus datos académicos")
        EstadoVacio(
            titulo = "Todavía no hay datos",
            mensaje = "Importa el tabulado de notas del SIRA o edita tu perfil a mano.",
        )
    }
}
