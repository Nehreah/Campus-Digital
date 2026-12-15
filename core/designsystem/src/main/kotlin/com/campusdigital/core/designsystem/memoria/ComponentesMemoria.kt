package com.campusdigital.core.designsystem.memoria

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun EncabezadoMemoria(titulo: String, subtitulo: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
        Text(subtitulo, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun AccionMemoria(texto: String, onClick: () -> Unit, modifier: Modifier = Modifier, habilitada: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = MedidasMemoria.TACTIL_MINIMA.dp, minHeight = MedidasMemoria.TACTIL_MINIMA.dp),
        enabled = habilitada,
    ) { Text(texto) }
}

@Composable
fun FiltroMemoria(texto: String, seleccionado: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (seleccionado) {
            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            labelColor = MaterialTheme.colorScheme.onSurface,
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = modifier.sizeIn(minWidth = MedidasMemoria.TACTIL_MINIMA.dp, minHeight = MedidasMemoria.TACTIL_MINIMA.dp),
    )
}

@Composable
fun TarjetaMemoria(modifier: Modifier = Modifier, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            Modifier.padding(MedidasMemoria.MARGEN.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = contenido,
        )
    }
}

enum class TipoEtiquetaMemoria { TERRITORIO, COLECCION, SELECCION }

/** No interactiva: el significado siempre se escribe, no depende del color. */
@Composable
fun EtiquetaMemoria(texto: String, tipo: TipoEtiquetaMemoria, modifier: Modifier = Modifier) {
    val esquema = MaterialTheme.colorScheme
    val (fondo, textoColor) = when (tipo) {
        TipoEtiquetaMemoria.TERRITORIO -> esquema.secondaryContainer to esquema.onSecondaryContainer
        TipoEtiquetaMemoria.COLECCION -> esquema.tertiaryContainer to esquema.onTertiaryContainer
        TipoEtiquetaMemoria.SELECCION -> esquema.primaryContainer to esquema.onPrimaryContainer
    }
    Surface(modifier, shape = MaterialTheme.shapes.small, color = fondo, contentColor = textoColor) {
        Text(texto, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium)
    }
}

enum class EstadoVisualMemoria {
    INICIAL, CARGANDO, DATOS, VACIO, SIN_RESULTADOS, NO_DISPONIBLE, ERROR, OFFLINE, SELECCIONADO,
}

/** Bloque contextual: el contenido real permanece a cargo de la pantalla. */
@Composable
fun AvisoMemoria(
    estado: EstadoVisualMemoria,
    detalle: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
) {
    val titulo = when (estado) {
        EstadoVisualMemoria.INICIAL -> "Explora la memoria"
        EstadoVisualMemoria.CARGANDO -> "Cargando"
        EstadoVisualMemoria.DATOS -> "Contenido disponible"
        EstadoVisualMemoria.VACIO -> "Todavía no hay contenido"
        EstadoVisualMemoria.SIN_RESULTADOS -> "Sin resultados"
        EstadoVisualMemoria.NO_DISPONIBLE -> "Recurso no disponible"
        EstadoVisualMemoria.ERROR -> "No se pudo completar la operación"
        EstadoVisualMemoria.OFFLINE -> "Sin conexión"
        EstadoVisualMemoria.SELECCIONADO -> "Seleccionado"
    }
    TarjetaMemoria(modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        if (estado == EstadoVisualMemoria.CARGANDO) CircularProgressIndicator()
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Text(detalle, style = MaterialTheme.typography.bodyMedium)
        if (textoAccion != null && onAccion != null) {
            AccionMemoria(textoAccion, onAccion, Modifier.fillMaxWidth())
        }
    }
}
