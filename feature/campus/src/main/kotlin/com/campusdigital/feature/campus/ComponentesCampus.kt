package com.campusdigital.feature.campus

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCristalVioleta
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.ZonaCampus

@Composable
internal fun ControlesCampus(
    filtros: FiltrosCampus,
    alZona: (ZonaCampus?) -> Unit,
    alCategoria: (CategoriaCampus?) -> Unit,
    alOcultar: (Boolean) -> Unit,
    alSoloProyectados: (Boolean) -> Unit,
    consulta: String,
    alConsulta: (String) -> Unit,
    busquedaDisponible: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (busquedaDisponible) {
            OutlinedTextField(
                value = consulta, onValueChange = alConsulta,
                label = { Text("Buscar en el campus") },
                placeholder = { Text("Código, nombre o dependencia") },
                singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                trailingIcon = {
                    if (consulta.isNotEmpty()) {
                        BotonCampus(
                            texto = "Borrar",
                            onClick = { alConsulta("") },
                            tipo = TipoBoton.TEXTO,
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("buscar_campus"),
            )
        }
        Text("Categorías", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FiltroChip("Todas", filtros.categoria == null) { alCategoria(null) }
            CategoriaCampus.entries.forEach { categoria ->
                FiltroChip(categoria.etiqueta, filtros.categoria == categoria) { alCategoria(categoria) }
            }
        }
        Text("Zonas", style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FiltroChip("Todas las zonas", filtros.zona == null) { alZona(null) }
            ZonaCampus.entries.forEach { zona ->
                FiltroChip("Zona ${zona.clave}", filtros.zona == zona) { alZona(zona) }
            }
        }
        filtros.zona?.let { Text(it.descripcion, style = MaterialTheme.typography.bodySmall) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ocultar proyectados", style = MaterialTheme.typography.bodyMedium)
                Text("Incluye discrepancias de estado", style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                checked = filtros.ocultarProyectados,
                onCheckedChange = alOcultar,
                modifier = Modifier.semantics { contentDescription = "Ocultar proyectados" },
            )
        }
        if (!filtros.ocultarProyectados) {
            FiltroChip("Solo proyectados o discrepantes", filtros.soloProyectados) {
                alSoloProyectados(!filtros.soloProyectados)
            }
        }
    }
}

@Composable
private fun FiltroChip(etiqueta: String, seleccionado: Boolean, alPulsar: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = alPulsar,
        label = { Text(etiqueta) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
internal fun TarjetaEdificioCampus(edificio: EdificioCampus, seleccionado: Boolean, alAbrir: () -> Unit) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth().testTag("edificio-${edificio.codigo}"), onClick = alAbrir) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(edificio.codigo, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge)
                }
                if (seleccionado) Text("Desde tu horario", color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium)
            }
            Text(edificio.nombreCompleto, style = MaterialTheme.typography.titleMedium)
            val categorias = edificio.categorias.joinToString(" · ") { it.etiqueta }
            if (categorias.isNotBlank()) Text(categorias, style = MaterialTheme.typography.labelMedium)
            if (edificio.estado != edificio.estadoSegunCarpetas) {
                Text("Estado por confirmar (fuentes discrepantes)", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium)
            } else if (edificio.esProyectadoOPendiente()) {
                Text("Proyectado · no confirmado como construido", color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelMedium)
            }
            if (edificio.descripcion.isNotBlank()) {
                Text(edificio.descripcion, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (edificio.dependencias.isNotEmpty()) {
                Text(edificio.dependencias.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun SeleccionHorario(
    codigo: String,
    edificio: EdificioCampus?,
    visible: Boolean,
    alLimpiar: () -> Unit,
    alAbrir: () -> Unit,
    alMostrar: () -> Unit,
) {
    TarjetaCristalVioleta(destacada = true, paddingContenido = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Edificio solicitado: $codigo", style = MaterialTheme.typography.titleMedium)
            Text(when {
                edificio == null -> "No se encontró una coincidencia única en el catálogo."
                !visible -> "El registro está oculto por los filtros actuales."
                else -> "${edificio.codigo} · ${edificio.nombreCompleto}"
            }, style = MaterialTheme.typography.bodyMedium)
            if (edificio != null && !visible) {
                BotonCampus(texto = "Mostrar en listado", onClick = alMostrar, tipo = TipoBoton.TEXTO)
            }
            if (edificio != null) BotonCampus(texto = "Ver ficha", onClick = alAbrir, tipo = TipoBoton.TEXTO)
            BotonCampus(texto = "Limpiar selección", onClick = alLimpiar, tipo = TipoBoton.TEXTO)
        }
    }
}
