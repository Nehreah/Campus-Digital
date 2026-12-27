package com.campusdigital.feature.campus

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Paleta cromática exclusiva del Atlas interactivo de la sección Campus. */
object AtlasCampusColores {
    val Bosque = Color(0xFF202719)
    val BosqueElevado = Color(0xFF2B3322)
    val Pergamino = Color(0xFFEAD5A5)
    val PergaminoSuave = Color(0xFFCBB88B)
    val Terracota = Color(0xFFB87B45)
    val Oliva = Color(0xFF78856B)
    val Ocre = Color(0xFFB99A58)
}

private val EsquemaAtlasCampus = darkColorScheme(
    primary = AtlasCampusColores.Pergamino,
    onPrimary = AtlasCampusColores.Bosque,
    primaryContainer = AtlasCampusColores.Pergamino,
    onPrimaryContainer = AtlasCampusColores.Bosque,
    secondary = AtlasCampusColores.Oliva,
    onSecondary = AtlasCampusColores.Bosque,
    secondaryContainer = AtlasCampusColores.BosqueElevado,
    onSecondaryContainer = AtlasCampusColores.Pergamino,
    tertiary = AtlasCampusColores.Terracota,
    onTertiary = AtlasCampusColores.Bosque,
    tertiaryContainer = AtlasCampusColores.Ocre,
    onTertiaryContainer = AtlasCampusColores.Bosque,
    background = AtlasCampusColores.Bosque,
    onBackground = AtlasCampusColores.Pergamino,
    surface = AtlasCampusColores.Bosque,
    onSurface = AtlasCampusColores.Pergamino,
    surfaceVariant = AtlasCampusColores.BosqueElevado,
    onSurfaceVariant = AtlasCampusColores.PergaminoSuave,
    outline = AtlasCampusColores.Ocre.copy(alpha = 0.55f),
    outlineVariant = AtlasCampusColores.Oliva.copy(alpha = 0.45f),
)

/** Aplica la identidad visual del Atlas únicamente dentro de Campus, sin alterar el tema global. */
@Composable
fun TemaAtlasCampus(contenido: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EsquemaAtlasCampus,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = contenido,
    )
}
