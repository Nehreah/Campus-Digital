package com.campusdigital.core.designsystem.tema

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Paleta sobria con un acento propio (no se usa la marca institucional).
// Contraste AA sobre fondos claros y oscuros.

internal val Vino = Color(0xFF8E1B2E)
internal val VinoClaro = Color(0xFFB34555)
internal val VinoOscuro = Color(0xFF5F0A1A)
internal val Arena = Color(0xFFF6F1E9)
internal val ArenaOscura = Color(0xFF1B1A18)
internal val Carbon = Color(0xFF1F1E1D)
internal val Gris = Color(0xFF5E5D59)
internal val Salvia = Color(0xFF3F6B57)
internal val Ambar = Color(0xFF8A5A00)
internal val Azul = Color(0xFF2F5D8A)
internal val RojoAlerta = Color(0xFF9B1C1C)

/** Esquema claro: fondo cálido y texto de alto contraste. */
internal val EsquemaClaro =
    lightColorScheme(
        primary = Vino,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFF7D9DD),
        onPrimaryContainer = VinoOscuro,
        secondary = Salvia,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFD6E9DF),
        onSecondaryContainer = Color(0xFF14301F),
        tertiary = Ambar,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE3B0),
        onTertiaryContainer = Color(0xFF3D2600),
        error = RojoAlerta,
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = Arena,
        onBackground = Carbon,
        surface = Color(0xFFFFFBF5),
        onSurface = Carbon,
        surfaceVariant = Color(0xFFEDE5D9),
        onSurfaceVariant = Gris,
        outline = Color(0xFF7A756C),
        outlineVariant = Color(0xFFD1C8BA),
        inverseSurface = Carbon,
        inverseOnSurface = Arena,
        inversePrimary = VinoClaro,
        scrim = Color.Black,
    )

/** Esquema oscuro: mismo acento, superficies casi negras. */
internal val EsquemaOscuro =
    darkColorScheme(
        primary = VinoClaro,
        onPrimary = Color(0xFF3A0009),
        primaryContainer = VinoOscuro,
        onPrimaryContainer = Color(0xFFFFD9DE),
        secondary = Color(0xFF9CCFB7),
        onSecondary = Color(0xFF0B2A1B),
        secondaryContainer = Color(0xFF264A38),
        onSecondaryContainer = Color(0xFFD6E9DF),
        tertiary = Color(0xFFE7B85C),
        onTertiary = Color(0xFF3D2600),
        tertiaryContainer = Color(0xFF5C3D00),
        onTertiaryContainer = Color(0xFFFFE3B0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = ArenaOscura,
        onBackground = Color(0xFFE8E2D8),
        surface = Color(0xFF211F1C),
        onSurface = Color(0xFFE8E2D8),
        surfaceVariant = Color(0xFF4A463F),
        onSurfaceVariant = Color(0xFFD1C8BA),
        outline = Color(0xFF9A948A),
        outlineVariant = Color(0xFF4A463F),
        inverseSurface = Color(0xFFE8E2D8),
        inverseOnSurface = Color(0xFF1F1E1D),
        inversePrimary = Vino,
        scrim = Color.Black,
    )

/** Colores semánticos que no existen en Material 3. */
object ColoresCampus {
    val informativo = Azul
    val importante = Ambar
    val critico = RojoAlerta
}
