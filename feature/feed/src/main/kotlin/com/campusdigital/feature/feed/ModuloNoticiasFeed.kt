package com.campusdigital.feature.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.model.feed.AjustesDelFeed

/**
 * Módulo desplegable «Noticias de la U» para integrar en Perfil (plan 8.2 y 9.6).
 */
@Composable
fun ModuloNoticiasFeed(
    estado: EstadoNoticiasFeed,
    alAlternarDesplegado: () -> Unit,
    alActualizar: () -> Unit,
    alAbrirAjustes: (Boolean) -> Unit,
    alGuardarAjustes: (AjustesDelFeed) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (estado.mostrandoAjustes) {
        DialogoAjustesFeed(
            ajustes = estado.ajustes,
            alCerrar = { alAbrirAjustes(false) },
            alGuardar = alGuardarAjustes,
        )
    }

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        EncabezadoNoticias(estado, alAlternarDesplegado, alActualizar, alAbrirAjustes)
        AnimatedVisibility(visible = estado.desplegado) {
            ContenidoDesplegadoNoticias(estado)
        }
    }
}

@Composable
private fun EncabezadoNoticias(
    estado: EstadoNoticiasFeed,
    alAlternarDesplegado: () -> Unit,
    alActualizar: () -> Unit,
    alAbrirAjustes: (Boolean) -> Unit,
) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth(), onClick = alAlternarDesplegado) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Noticias de la U", style = MaterialTheme.typography.titleMedium)
                val subtitulo =
                    when {
                        estado.entradas.isEmpty() -> "Toca para consultar avisos"
                        estado.desdeCache -> "${estado.entradas.size} aviso(s) · caché local"
                        else -> "${estado.entradas.size} aviso(s) vigentes"
                    }
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = alActualizar, enabled = !estado.cargando) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Actualizar noticias")
            }
            IconButton(onClick = { alAbrirAjustes(true) }) {
                Icon(Icons.Outlined.Settings, contentDescription = "Ajustes de noticias")
            }
            Icon(
                imageVector = if (estado.desplegado) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = if (estado.desplegado) "Contraer noticias" else "Desplegar noticias",
            )
        }
    }
}

@Composable
private fun ContenidoDesplegadoNoticias(estado: EstadoNoticiasFeed) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (estado.cargando) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        estado.mensajeAviso?.let { aviso ->
            Text(
                text = aviso,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (estado.entradas.isEmpty() && !estado.cargando) {
            Text(
                text = "No hay noticias vigentes disponibles.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            estado.entradas.forEach { entrada ->
                TarjetaEntradaFeed(
                    entrada = entrada,
                    imagenBytes = entrada.imagen?.let { estado.imagenesPorHash[it.sha256] },
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}
