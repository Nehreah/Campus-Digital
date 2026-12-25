package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.campusdigital.core.designsystem.tema.VioletaAcento
import com.campusdigital.core.designsystem.tema.VioletaBorde
import com.campusdigital.core.designsystem.tema.VioletaFondoBase
import com.campusdigital.core.designsystem.tema.VioletaFondoMedio

/** Fondo oscuro con ondas y destellos violeta sutiles. */
@Composable
fun FondoEstelarVioleta(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(VioletaFondoBase, VioletaFondoMedio, VioletaFondoBase),
                    ),
                ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x559B4DFF), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.08f),
                    radius = w * 0.65f,
                ),
                center = Offset(w * 0.92f, h * 0.08f),
                radius = w * 0.65f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x387B2CBF), Color.Transparent),
                    center = Offset(w * 0.95f, h * 0.30f),
                    radius = w * 0.45f,
                ),
                center = Offset(w * 0.95f, h * 0.30f),
                radius = w * 0.45f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x406D28D9), Color.Transparent),
                    center = Offset(w * 0.85f, h * 0.88f),
                    radius = w * 0.55f,
                ),
                center = Offset(w * 0.85f, h * 0.88f),
                radius = w * 0.55f,
            )
            val onda = Path().apply {
                moveTo(0f, h * 0.22f)
                cubicTo(w * 0.35f, h * 0.14f, w * 0.68f, h * 0.04f, w, h * 0.08f)
                lineTo(w, h * 0.30f)
                cubicTo(w * 0.62f, h * 0.22f, w * 0.32f, h * 0.32f, 0f, h * 0.38f)
                close()
            }
            drawPath(
                path = onda,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0x149B4DFF), Color(0x0528114D)),
                    start = Offset(0f, h * 0.10f),
                    end = Offset(w, h * 0.35f),
                ),
            )
        }
        content()
    }
}

/** Tarjeta translúcida oscura con borde violeta suave. */
@Composable
fun TarjetaCristalVioleta(
    modifier: Modifier = Modifier,
    radio: Dp = 22.dp,
    destacada: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val forma = RoundedCornerShape(radio)
    val fondo =
        if (destacada) {
            Brush.linearGradient(
                colors = listOf(Color(0xE6221042), Color(0xCC160B2B), Color(0xE630145C)),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(Color(0xCC1D1038), Color(0xBF150B29)),
            )
        }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .border(
                    BorderStroke(1.dp, if (destacada) Color(0x66C77DFF) else VioletaBorde),
                    forma,
                ),
        shape = forma,
        color = Color.Transparent,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(fondo, forma)
                    .padding(18.dp),
            content = content,
        )
    }
}

/** Marca superior «CampusDigital» con acento violeta en «Digital». */
@Composable
fun BarraMarcaCampusDigital(modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                buildAnnotatedString {
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)) {
                        append("Campus")
                    }
                    withStyle(SpanStyle(color = VioletaAcento, fontWeight = FontWeight.SemiBold)) {
                        append("Digital")
                    }
                },
            fontSize = 22.sp,
        )
    }
}
