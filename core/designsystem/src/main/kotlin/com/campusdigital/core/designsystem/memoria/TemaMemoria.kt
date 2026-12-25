package com.campusdigital.core.designsystem.memoria

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun esquemaMemoria(oscuro: Boolean): androidx.compose.material3.ColorScheme {
    val p = if (oscuro) MemoriaOscura else MemoriaClara
    val base = if (oscuro) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = Color(p.primario), onPrimary = Color(p.sobrePrimario),
        primaryContainer = Color(p.seleccionado), onPrimaryContainer = Color(p.sobreSeleccionado),
        secondary = Color(p.territorio), onSecondary = Color(p.sobreTerritorio),
        secondaryContainer = Color(p.territorioSuave), onSecondaryContainer = Color(p.sobreTerritorioSuave),
        tertiary = Color(p.coleccion), onTertiary = Color(p.sobreColeccion),
        tertiaryContainer = Color(p.coleccion), onTertiaryContainer = Color(p.sobreColeccion),
        background = Color(p.fondo), onBackground = Color(p.texto),
        surface = Color(p.superficie), onSurface = Color(p.texto),
        surfaceVariant = Color(p.seleccionado), onSurfaceVariant = Color(p.textoSecundario),
        outline = Color(p.borde), outlineVariant = Color(p.borde),
        error = Color(p.error), onError = Color(p.sobreError),
        errorContainer = Color(p.error), onErrorContainer = Color(p.sobreError),
        inverseSurface = Color(p.texto), inverseOnSurface = Color(p.fondo),
        inversePrimary = Color(if (oscuro) MemoriaClara.primario else MemoriaOscura.primario),
        surfaceTint = Color(p.primario),
        surfaceBright = Color(p.superficie), surfaceDim = Color(p.fondo),
        surfaceContainerLowest = Color(p.fondo), surfaceContainerLow = Color(p.superficie),
        surfaceContainer = Color(p.superficie), surfaceContainerHigh = Color(p.superficie),
        surfaceContainerHighest = Color(p.superficie),
    )
}

private fun estilo(tamano: Int, alto: Int, peso: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontSize = tamano.sp,
    lineHeight = alto.sp,
    fontWeight = peso,
)

// Fallback local sin descarga en ejecución. Sustituir por Plus Jakarta Sans y Lora
// cuando estén disponibles los archivos originales y sus licencias OFL.
private val tipografiaMemoria = Typography(
    displayLarge = estilo(32, 40, FontWeight.Bold),
    displayMedium = estilo(32, 40, FontWeight.Bold),
    displaySmall = estilo(32, 40, FontWeight.Bold),
    headlineLarge = estilo(28, 36, FontWeight.Bold),
    headlineMedium = estilo(24, 32, FontWeight.SemiBold),
    headlineSmall = estilo(22, 30, FontWeight.SemiBold),
    titleLarge = estilo(20, 28, FontWeight.SemiBold),
    titleMedium = estilo(18, 26, FontWeight.SemiBold),
    titleSmall = estilo(16, 24, FontWeight.SemiBold),
    bodyLarge = estilo(16, 24), bodyMedium = estilo(14, 22), bodySmall = estilo(12, 18),
    labelLarge = estilo(14, 20, FontWeight.SemiBold),
    labelMedium = estilo(12, 18, FontWeight.Medium), labelSmall = estilo(12, 18),
)

val TextoEditorialMemoria = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = 18.sp,
    lineHeight = 28.sp,
)

/** Tema anidado: respeta el modo efectivo del tema padre, incluso si fue forzado. */
@Composable
fun TemaMemoria(
    oscuro: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f,
    contenido: @Composable () -> Unit,
) {
    val esquemaPadre = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = esquemaPadre,
        typography = tipografiaMemoria,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(MedidasMemoria.RADIO.dp),
            large = RoundedCornerShape(22.dp), extraLarge = RoundedCornerShape(28.dp),
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
            Box { contenido() }
        }
    }
}
