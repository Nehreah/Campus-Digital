package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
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
 * Tarjeta base para listas (campus, noticias, asignaturas).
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
    val colores =
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        )

    if (onClick == null) {
        Card(modifier = modifier, colors = colores) {
            Column(modifier = Modifier.padding(16.dp), content = contenido)
        }
    } else {
        Card(
            onClick = onClick,
            modifier = modifier.semantics { role = Role.Button },
            colors = colores,
        ) {
            Column(modifier = Modifier.padding(16.dp), content = contenido)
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
