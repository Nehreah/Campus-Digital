package com.campusdigital.feature.historia

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.campusdigital.core.designsystem.iconos.IconosCampus

/** Observa si la pantalla está en primer plano (STARTED+) para pausar animaciones al fondo. */
@Composable
internal fun rememberPantallaVisible(): Boolean {
    val owner = LocalLifecycleOwner.current
    var visible by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, _ ->
            visible = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return visible
}

/** Barra segmentada que se ilumina conforme avanza la sesión. */
@Composable
internal fun BarraProgresoSesion(
    actual: Int,
    total: Int,
    modifier: Modifier = Modifier,
) {
    if (total <= 0) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(total) { i ->
            val activo = i < actual
            val enCurso = i == actual
            val color by animateColorAsState(
                targetValue = when {
                    activo -> MaterialTheme.colorScheme.primary
                    enCurso -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                },
                label = "segmento_$i",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}

internal enum class EstadoOpcionJuego { NEUTRO, SELECCIONADA_CORRECTA, SELECCIONADA_REVISAR, CORRECTA_REVELADA, DESHABILITADA }

/** Tarjeta de opción interactiva con color de feedback, check y animación sutil. */
@Composable
internal fun OpcionInteractivaMemoria(
    texto: String,
    estado: EstadoOpcionJuego,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
) {
    val fondo by animateColorAsState(
        targetValue = when (estado) {
            EstadoOpcionJuego.SELECCIONADA_CORRECTA -> MaterialTheme.colorScheme.secondaryContainer
            EstadoOpcionJuego.CORRECTA_REVELADA -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            EstadoOpcionJuego.SELECCIONADA_REVISAR -> MaterialTheme.colorScheme.tertiaryContainer
            EstadoOpcionJuego.DESHABILITADA -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            EstadoOpcionJuego.NEUTRO -> MaterialTheme.colorScheme.surface
        },
        label = "opcion_fondo",
    )
    val bordeColor by animateColorAsState(
        targetValue = when (estado) {
            EstadoOpcionJuego.SELECCIONADA_CORRECTA -> MaterialTheme.colorScheme.secondary
            EstadoOpcionJuego.CORRECTA_REVELADA -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            EstadoOpcionJuego.SELECCIONADA_REVISAR -> MaterialTheme.colorScheme.tertiary
            EstadoOpcionJuego.DESHABILITADA -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            EstadoOpcionJuego.NEUTRO -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "opcion_borde",
    )
    val escala by animateFloatAsState(
        targetValue = if (estado == EstadoOpcionJuego.SELECCIONADA_CORRECTA) 1.015f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "opcion_escala",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = habilitado, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = fondo,
        border = BorderStroke(
            width = if (estado == EstadoOpcionJuego.SELECCIONADA_CORRECTA || estado == EstadoOpcionJuego.SELECCIONADA_REVISAR) 2.dp else 1.dp,
            color = bordeColor,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                texto,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = when (estado) {
                    EstadoOpcionJuego.SELECCIONADA_CORRECTA, EstadoOpcionJuego.CORRECTA_REVELADA ->
                        MaterialTheme.colorScheme.onSecondaryContainer
                    EstadoOpcionJuego.SELECCIONADA_REVISAR -> MaterialTheme.colorScheme.onTertiaryContainer
                    EstadoOpcionJuego.DESHABILITADA -> MaterialTheme.colorScheme.onSurfaceVariant
                    EstadoOpcionJuego.NEUTRO -> MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (estado == EstadoOpcionJuego.SELECCIONADA_CORRECTA) FontWeight.SemiBold else FontWeight.Normal,
            )
            when (estado) {
                EstadoOpcionJuego.SELECCIONADA_CORRECTA, EstadoOpcionJuego.CORRECTA_REVELADA -> {
                    Box(
                        modifier = Modifier.size(24.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(IconosCampus.Check, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondary)
                    }
                }
                EstadoOpcionJuego.SELECCIONADA_REVISAR -> {
                    Icon(IconosCampus.Info, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onTertiaryContainer)
                }
                else -> Unit
            }
        }
    }
}
