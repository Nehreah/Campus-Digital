package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Tarjeta base compacta para listas (campus, noticias, asignaturas, asuntos).
 *
 * Si se pasa [onClick] la tarjeta es un solo objetivo táctil; el contenido no
 * debe añadir botones que compitan con ese gesto.
 */
@Composable
fun TarjetaCampus(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(18.dp)
    val borde = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    val colores =
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        )

    if (onClick == null) {
        Card(modifier = modifier, shape = forma, border = borde, colors = colores) {
            Column(modifier = Modifier.padding(12.dp), content = contenido)
        }
    } else {
        Card(
            onClick = onClick,
            modifier = modifier.semantics { role = Role.Button },
            shape = forma,
            border = borde,
            colors = colores,
        ) {
            Column(modifier = Modifier.padding(12.dp), content = contenido)
        }
    }
}

/** Título y texto secundario con la jerarquía habitual de una tarjeta. */
@Composable
fun TextoTarjeta(
    titulo: String,
    detalle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = titulo, style = MaterialTheme.typography.titleMedium)
        if (!detalle.isNullOrBlank()) {
            Text(
                text = detalle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
