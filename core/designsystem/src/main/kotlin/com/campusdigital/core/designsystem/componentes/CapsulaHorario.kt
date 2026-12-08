package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Cápsula horaria: nombre, hora y espacio de un bloque.
 *
 * El color lo elige la pantalla de horario de forma estable por asignatura; el
 * texto siempre usa un color de contraste calculado por el tema.
 */
@Composable
fun CapsulaHorario(
    titulo: String,
    hora: String,
    espacio: String? = null,
    color: Color = MaterialTheme.colorScheme.primaryContainer,
    colorTexto: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(color)
                .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.labelLarge,
            color = colorTexto,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = hora,
            style = MaterialTheme.typography.labelSmall,
            color = colorTexto,
        )
        if (!espacio.isNullOrBlank()) {
            Text(
                text = espacio,
                style = MaterialTheme.typography.labelSmall,
                color = colorTexto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
