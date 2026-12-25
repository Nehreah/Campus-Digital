package com.campusdigital.feature.feed

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import java.text.DateFormat
import java.util.Date
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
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

    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = IconosCampus.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Noticias de la U", style = MaterialTheme.typography.titleMedium)
                val subtitulo =
                    when {
                        estado.entradas.isEmpty() && estado.archivadas.isNotEmpty() -> "${estado.archivadas.size} aviso(s) archivados"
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
            IconButton(onClick = alActualizar, enabled = !estado.cargando && estado.actualizacionDisponible) {
                Icon(IconosCampus.Refresh, contentDescription = "Actualizar noticias")
            }
            IconButton(onClick = { alAbrirAjustes(true) }) {
                Icon(IconosCampus.Settings, contentDescription = "Ajustes de noticias")
            }
            Icon(
                imageVector = if (estado.desplegado) IconosCampus.ExpandLess else IconosCampus.ExpandMore,
                contentDescription = if (estado.desplegado) "Contraer noticias" else "Desplegar noticias",
            )
        }
    }
}

@Composable
private fun ContenidoDesplegadoNoticias(estado: EstadoNoticiasFeed) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!estado.actualizacionDisponible) Text("Actualización remota no configurada; consulta local disponible.", style = MaterialTheme.typography.bodySmall)
        if (estado.recuperado) Text("Copia de respaldo recuperada. Su vigencia no está confirmada.", style = MaterialTheme.typography.bodySmall)
        estado.actualizadoEpochSeg?.let {
            Text("Última instalación: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it * 1000L)),
                style = MaterialTheme.typography.bodySmall)
        }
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
        var verArchivo by remember { mutableStateOf(false) }
        var pagina by remember(verArchivo, estado.entradas.map { it.id }, estado.archivadas.map { it.id }) { mutableIntStateOf(0) }
        if (estado.archivadas.isNotEmpty()) {
            BotonCampus(
                texto = if (verArchivo) "Ver avisos vigentes" else "Ver archivo (${estado.archivadas.size})",
                onClick = { verArchivo = !verArchivo },
                tipo = TipoBoton.TEXTO,
            )
        }
        val archivo = verArchivo && estado.archivadas.isNotEmpty()
        val visibles = if (archivo) estado.archivadas else estado.entradas
        if (archivo) Text("Archivo de la última copia guardada. Los avisos no están vigentes ni deben tomarse como alertas actuales.", style = MaterialTheme.typography.bodySmall)
        if (visibles.isEmpty() && !estado.cargando) Text("No hay noticias vigentes disponibles.", style = MaterialTheme.typography.bodyMedium)
        val paginas = (visibles.size + 7) / 8
        val actual = pagina.coerceIn(0, (paginas - 1).coerceAtLeast(0))
        visibles.drop(actual * 8).take(8).forEach { entrada ->
            TarjetaEntradaFeed(entrada = entrada, imagenBytes = entrada.imagen?.let { estado.imagenesPorHash[it.sha256] }, archivada = archivo)
        }
        if (paginas > 1) Row(verticalAlignment = Alignment.CenterVertically) {
            BotonCampus(
                texto = "Anterior",
                onClick = { pagina = actual - 1 },
                tipo = TipoBoton.TEXTO,
                habilitado = actual > 0,
            )
            Text("${actual+1} / $paginas")
            BotonCampus(
                texto = "Siguiente",
                onClick = { pagina = actual + 1 },
                tipo = TipoBoton.TEXTO,
                habilitado = actual < paginas - 1,
            )
        }
    }
}
