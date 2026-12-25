package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Fondo atmosférico pastel/neón que se adapta a la paleta clara u oscura activa. */
@Composable
fun FondoEstelarVioleta(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    val esOscuro = esquema.background.luminance() < 0.5f
    val acento = esquema.primary
    val brilloAlto = if (esOscuro) 0.28f else 0.14f
    val brilloMedio = if (esOscuro) 0.18f else 0.09f

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(esquema.background, esquema.surfaceVariant.copy(alpha = if (esOscuro) 0.35f else 0.45f), esquema.background),
                    ),
                ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(acento.copy(alpha = brilloAlto), Color.Transparent),
                    center = Offset(w * 0.90f, h * 0.06f),
                    radius = w * 0.65f,
                ),
                center = Offset(w * 0.90f, h * 0.06f),
                radius = w * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(acento.copy(alpha = brilloMedio), Color.Transparent),
                    center = Offset(w * 0.10f, h * 0.45f),
                    radius = w * 0.50f,
                ),
                center = Offset(w * 0.10f, h * 0.45f),
                radius = w * 0.50f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(acento.copy(alpha = brilloAlto * 0.85f), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.90f),
                    radius = w * 0.55f,
                ),
                center = Offset(w * 0.85f, h * 0.90f),
                radius = w * 0.55f,
            )
            val onda = Path().apply {
                moveTo(0f, h * 0.18f)
                cubicTo(w * 0.35f, h * 0.10f, w * 0.68f, h * 0.02f, w, h * 0.06f)
                lineTo(w, h * 0.25f)
                cubicTo(w * 0.62f, h * 0.18f, w * 0.32f, h * 0.28f, 0f, h * 0.34f)
                close()
            }
            drawPath(
                path = onda,
                brush = Brush.linearGradient(
                    colors = listOf(acento.copy(alpha = if (esOscuro) 0.10f else 0.06f), Color.Transparent),
                    start = Offset(0f, h * 0.08f),
                    end = Offset(w, h * 0.30f),
                ),
            )
        }
        content()
    }
}

/** Tarjeta translúcida compacta con borde neón/pastel según la paleta activa. */
@Composable
fun TarjetaCristalVioleta(
    modifier: Modifier = Modifier,
    radio: Dp = 18.dp,
    destacada: Boolean = false,
    paddingContenido: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    val forma = RoundedCornerShape(radio)
    val fondo =
        if (destacada) {
            Brush.linearGradient(
                colors = listOf(
                    esquema.surface.copy(alpha = 0.94f),
                    esquema.primaryContainer.copy(alpha = 0.42f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    esquema.surface.copy(alpha = 0.92f),
                    esquema.surfaceVariant.copy(alpha = 0.32f),
                ),
            )
        }
    val bordeColor = if (destacada) esquema.primary.copy(alpha = 0.55f) else esquema.outlineVariant
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .border(BorderStroke(1.dp, bordeColor), forma),
        shape = forma,
        color = Color.Transparent,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(fondo, forma)
                    .padding(paddingContenido),
            content = content,
        )
    }
}
