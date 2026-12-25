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

internal val VerdeCampus = Color(0xFF15593E)
internal val VerdeCampusClaro = Color(0xFF84BE97)
internal val VerdeCampusOscuro = Color(0xFF0C3826)
internal val TerracotaCampus = Color(0xFFCD5510)
internal val PapelCampus = Color(0xFFFAF8F4)
internal val PapelCampusOscuro = Color(0xFF161A17)

/** Esquema claro alternativo (Fase 3 · identidad nacida del campus). */
internal val EsquemaCampusClaro =
    lightColorScheme(
        primary = VerdeCampus,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCFE4C5),
        onPrimaryContainer = VerdeCampusOscuro,
        secondary = TerracotaCampus,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFFFDFCC),
        onSecondaryContainer = Color(0xFF4A1B00),
        tertiary = Ambar,
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFE3B0),
        onTertiaryContainer = Color(0xFF3D2600),
        error = RojoAlerta,
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = PapelCampus,
        onBackground = Carbon,
        surface = Color(0xFFFFFFFF),
        onSurface = Carbon,
        surfaceVariant = Color(0xFFE1EDDE),
        onSurfaceVariant = Color(0xFF3F4A42),
        outline = Color(0xFF6B786E),
        outlineVariant = Color(0xFFC4D1C6),
        inverseSurface = Carbon,
        inverseOnSurface = PapelCampus,
        inversePrimary = VerdeCampusClaro,
        scrim = Color.Black,
    )

/** Esquema oscuro alternativo (Fase 3 · alto contraste). */
internal val EsquemaCampusOscuro =
    darkColorScheme(
        primary = VerdeCampusClaro,
        onPrimary = Color(0xFF06291A),
        primaryContainer = VerdeCampusOscuro,
        onPrimaryContainer = Color(0xFFCFE4C5),
        secondary = Color(0xFFFFB58E),
        onSecondary = Color(0xFF4A1B00),
        secondaryContainer = Color(0xFF702A00),
        onSecondaryContainer = Color(0xFFFFDFCC),
        tertiary = Color(0xFFE7B85C),
        onTertiary = Color(0xFF3D2600),
        tertiaryContainer = Color(0xFF5C3D00),
        onTertiaryContainer = Color(0xFFFFE3B0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = PapelCampusOscuro,
        onBackground = Color(0xFFE4EBE5),
        surface = Color(0xFF1D221E),
        onSurface = Color(0xFFE4EBE5),
        surfaceVariant = Color(0xFF364238),
        onSurfaceVariant = Color(0xFFC4D1C6),
        outline = Color(0xFF8B998E),
        outlineVariant = Color(0xFF364238),
        inverseSurface = Color(0xFFE4EBE5),
        inverseOnSurface = Color(0xFF161A17),
        inversePrimary = VerdeCampus,
        scrim = Color.Black,
    )

internal val VioletaFondoBase = Color(0xFF0A0516)
internal val VioletaFondoMedio = Color(0xFF150A2B)
internal val VioletaTarjeta = Color(0xCC1A0E33)
internal val VioletaAcento = Color(0xFFB86BFF)
internal val VioletaBrillo = Color(0xFFD5A6FF)
internal val VioletaContenedor = Color(0xFF2D1754)
internal val VioletaBorde = Color(0x4DB86BFF)

/** Esquema oscuro violeta (fidelidad visual de la interfaz actualizada). */
internal val EsquemaVioletaOscuro =
    darkColorScheme(
        primary = VioletaAcento,
        onPrimary = Color(0xFF1B0736),
        primaryContainer = VioletaContenedor,
        onPrimaryContainer = Color(0xFFF1E4FF),
        secondary = Color(0xFF9E7BFF),
        onSecondary = Color(0xFF170833),
        secondaryContainer = Color(0xFF28154C),
        onSecondaryContainer = Color(0xFFE7D9FF),
        tertiary = Color(0xFF6EE7B7),
        onTertiary = Color(0xFF062E1F),
        tertiaryContainer = Color(0xFF124734),
        onTertiaryContainer = Color(0xFFCFFAEA),
        error = Color(0xFFFF8A8A),
        onError = Color(0xFF4A0008),
        errorContainer = Color(0xFF6E0E1A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = VioletaFondoBase,
        onBackground = Color(0xFFF5F0FF),
        surface = VioletaTarjeta,
        onSurface = Color(0xFFF5F0FF),
        surfaceVariant = Color(0xFF241342),
        onSurfaceVariant = Color(0xFFC7B8DF),
        outline = Color(0xFF7B5EA7),
        outlineVariant = VioletaBorde,
        inverseSurface = Color(0xFFF5F0FF),
        inverseOnSurface = VioletaFondoBase,
        inversePrimary = Color(0xFF6A29B8),
        scrim = Color.Black,
    )
