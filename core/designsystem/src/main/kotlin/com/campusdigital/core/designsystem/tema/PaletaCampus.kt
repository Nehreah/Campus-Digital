package com.campusdigital.core.designsystem.tema

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Paletas pastel con detalles neón en versiones clara y oscura (contraste AA).
 */
enum class PaletaCampus(
    val etiqueta: String,
    val muestra: Color,
    val acentoNeonOscuro: Color,
    val acentoNeonClaro: Color,
) {
    MORADO("Morado", Color(0xFFC084FC), Color(0xFFC084FC), Color(0xFF7C3AED)),
    ROJO("Rojo", Color(0xFFFF5C7A), Color(0xFFFF5C7A), Color(0xFFE11D48)),
    AZUL("Azul", Color(0xFF38BDF8), Color(0xFF38BDF8), Color(0xFF0284C7)),
    VERDE("Verde", Color(0xFF34D399), Color(0xFF34D399), Color(0xFF059669)),
    AMARILLO("Amarillo", Color(0xFFFACC15), Color(0xFFFACC15), Color(0xFFB45309)),
    ROSADO("Rosado", Color(0xFFF472B6), Color(0xFFF472B6), Color(0xFFDB2777)),
    TURQUESA("Turquesa", Color(0xFF2DD4BF), Color(0xFF2DD4BF), Color(0xFF0D9488)),
    MONOCROMO("Blanco y negro", Color(0xFFD4D4D4), Color(0xFFFFFFFF), Color(0xFF111111));

    fun esquema(oscuro: Boolean): ColorScheme = if (oscuro) esquemaOscuro() else esquemaClaro()

    private fun esquemaClaro(): ColorScheme =
        when (this) {
            MORADO -> pastelClaro(
                primario = Color(0xFF6D28D9),
                contenedorPrimario = Color(0xFFEDE4FF),
                sobreContenedorPrimario = Color(0xFF2E1065),
                secundario = Color(0xFF7E22CE),
                fondo = Color(0xFFFAF7FF),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFF1E9FE),
                borde = Color(0xFFD6BFFF),
            )
            ROJO -> pastelClaro(
                primario = Color(0xFFBE123C),
                contenedorPrimario = Color(0xFFFFE4EA),
                sobreContenedorPrimario = Color(0xFF5A061C),
                secundario = Color(0xFF9F1239),
                fondo = Color(0xFFFFF8F9),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFFFECEF),
                borde = Color(0xFFFFC2CE),
            )
            AZUL -> pastelClaro(
                primario = Color(0xFF0369A1),
                contenedorPrimario = Color(0xFFE0F2FE),
                sobreContenedorPrimario = Color(0xFF082F49),
                secundario = Color(0xFF075985),
                fondo = Color(0xFFF5FAFF),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFE6F4FE),
                borde = Color(0xFFBAE6FD),
            )
            VERDE -> pastelClaro(
                primario = Color(0xFF047857),
                contenedorPrimario = Color(0xFFD1FAE5),
                sobreContenedorPrimario = Color(0xFF022C22),
                secundario = Color(0xFF047857),
                fondo = Color(0xFFF4FCF8),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFE2F9EE),
                borde = Color(0xFFA7F3D0),
            )
            AMARILLO -> pastelClaro(
                primario = Color(0xFFB45309),
                contenedorPrimario = Color(0xFFFEF3C7),
                sobreContenedorPrimario = Color(0xFF451A03),
                secundario = Color(0xFF92400E),
                fondo = Color(0xFFFFFCF2),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFFEF7DC),
                borde = Color(0xFFFDE68A),
            )
            ROSADO -> pastelClaro(
                primario = Color(0xFFBE185D),
                contenedorPrimario = Color(0xFFFCE7F3),
                sobreContenedorPrimario = Color(0xFF500724),
                secundario = Color(0xFF9D174D),
                fondo = Color(0xFFFFF6FA),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFFDEBF4),
                borde = Color(0xFFFBCFE8),
            )
            TURQUESA -> pastelClaro(
                primario = Color(0xFF0F766E),
                contenedorPrimario = Color(0xFFCCFBF1),
                sobreContenedorPrimario = Color(0xFF042F2E),
                secundario = Color(0xFF115E59),
                fondo = Color(0xFFF2FCFB),
                superficie = Color(0xFFFFFFFF),
                variante = Color(0xFFE0FAF6),
                borde = Color(0xFF99F6E4),
            )
            MONOCROMO -> lightColorScheme(
                primary = Color(0xFF111111),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE5E5E5),
                onPrimaryContainer = Color(0xFF111111),
                secondary = Color(0xFF2E2E2E),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFF0F0F0),
                onSecondaryContainer = Color(0xFF111111),
                tertiary = Color(0xFF111111),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFE5E5E5),
                onTertiaryContainer = Color(0xFF111111),
                error = Color(0xFFBA1A1A),
                onError = Color.White,
                errorContainer = Color(0xFFFFDAD6),
                onErrorContainer = Color(0xFF410002),
                background = Color(0xFFFAFAFA),
                onBackground = Color(0xFF111111),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFF0F0F0),
                onSurfaceVariant = Color(0xFF4A4A4A),
                outline = Color(0xFF111111),
                outlineVariant = Color(0xFFD0D0D0),
                inverseSurface = Color(0xFF111111),
                inverseOnSurface = Color(0xFFFAFAFA),
                inversePrimary = Color.White,
                scrim = Color.Black,
            )
        }

    private fun esquemaOscuro(): ColorScheme =
        when (this) {
            MORADO -> neonOscuro(
                primario = Color(0xFFC084FC),
                sobrePrimario = Color(0xFF1E083B),
                contenedorPrimario = Color(0xFF2E1557),
                sobreContenedorPrimario = Color(0xFFF3E8FF),
                fondo = Color(0xFF0B0617),
                superficie = Color(0xFF170D2E),
                variante = Color(0xFF241447),
                borde = Color(0xFF5B3496),
            )
            ROJO -> neonOscuro(
                primario = Color(0xFFFF6B8B),
                sobrePrimario = Color(0xFF3B0514),
                contenedorPrimario = Color(0xFF4C0D20),
                sobreContenedorPrimario = Color(0xFFFFE4EA),
                fondo = Color(0xFF14060A),
                superficie = Color(0xFF220B12),
                variante = Color(0xFF33111B),
                borde = Color(0xFF8C2540),
            )
            AZUL -> neonOscuro(
                primario = Color(0xFF38BDF8),
                sobrePrimario = Color(0xFF042235),
                contenedorPrimario = Color(0xFF0C3554),
                sobreContenedorPrimario = Color(0xFFE0F2FE),
                fondo = Color(0xFF060D1A),
                superficie = Color(0xFF0D182E),
                variante = Color(0xFF152544),
                borde = Color(0xFF1F5D8C),
            )
            VERDE -> neonOscuro(
                primario = Color(0xFF34D399),
                sobrePrimario = Color(0xFF03261A),
                contenedorPrimario = Color(0xFF0A3D2B),
                sobreContenedorPrimario = Color(0xFFD1FAE5),
                fondo = Color(0xFF05130E),
                superficie = Color(0xFF0B2118),
                variante = Color(0xFF133325),
                borde = Color(0xFF1E6E4F),
            )
            AMARILLO -> neonOscuro(
                primario = Color(0xFFFACC15),
                sobrePrimario = Color(0xFF2B2002),
                contenedorPrimario = Color(0xFF423206),
                sobreContenedorPrimario = Color(0xFFFEF9C3),
                fondo = Color(0xFF120F05),
                superficie = Color(0xFF1F1909),
                variante = Color(0xFF2E250E),
                borde = Color(0xFF7A6114),
            )
            ROSADO -> neonOscuro(
                primario = Color(0xFFF472B6),
                sobrePrimario = Color(0xFF360620),
                contenedorPrimario = Color(0xFF4D1032),
                sobreContenedorPrimario = Color(0xFFFCE7F3),
                fondo = Color(0xFF140610),
                superficie = Color(0xFF230B1B),
                variante = Color(0xFF341229),
                borde = Color(0xFF8A2861),
            )
            TURQUESA -> neonOscuro(
                primario = Color(0xFF2DD4BF),
                sobrePrimario = Color(0xFF032420),
                contenedorPrimario = Color(0xFF0B3D38),
                sobreContenedorPrimario = Color(0xFFCCFBF1),
                fondo = Color(0xFF051214),
                superficie = Color(0xFF0B1F22),
                variante = Color(0xFF123034),
                borde = Color(0xFF1D6B68),
            )
            MONOCROMO -> darkColorScheme(
                primary = Color(0xFFFFFFFF),
                onPrimary = Color(0xFF0A0A0A),
                primaryContainer = Color(0xFF262626),
                onPrimaryContainer = Color(0xFFFFFFFF),
                secondary = Color(0xFFE5E5E5),
                onSecondary = Color(0xFF0A0A0A),
                secondaryContainer = Color(0xFF1E1E1E),
                onSecondaryContainer = Color(0xFFFFFFFF),
                tertiary = Color(0xFFFFFFFF),
                onTertiary = Color(0xFF0A0A0A),
                tertiaryContainer = Color(0xFF262626),
                onTertiaryContainer = Color(0xFFFFFFFF),
                error = Color(0xFFFF8A8A),
                onError = Color(0xFF4A0008),
                errorContainer = Color(0xFF6E0E1A),
                onErrorContainer = Color(0xFFFFDAD6),
                background = Color(0xFF050505),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF121212),
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFF1E1E1E),
                onSurfaceVariant = Color(0xFFBDBDBD),
                outline = Color(0xFFFFFFFF),
                outlineVariant = Color(0xFF404040),
                inverseSurface = Color(0xFFFFFFFF),
                inverseOnSurface = Color(0xFF050505),
                inversePrimary = Color(0xFF111111),
                scrim = Color.Black,
            )
        }
}

private fun pastelClaro(
    primario: Color,
    contenedorPrimario: Color,
    sobreContenedorPrimario: Color,
    secundario: Color,
    fondo: Color,
    superficie: Color,
    variante: Color,
    borde: Color,
): ColorScheme =
    lightColorScheme(
        primary = primario,
        onPrimary = Color.White,
        primaryContainer = contenedorPrimario,
        onPrimaryContainer = sobreContenedorPrimario,
        secondary = secundario,
        onSecondary = Color.White,
        secondaryContainer = variante,
        onSecondaryContainer = sobreContenedorPrimario,
        tertiary = primario,
        onTertiary = Color.White,
        tertiaryContainer = contenedorPrimario,
        onTertiaryContainer = sobreContenedorPrimario,
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        background = fondo,
        onBackground = Color(0xFF181524),
        surface = superficie,
        onSurface = Color(0xFF181524),
        surfaceVariant = variante,
        onSurfaceVariant = Color(0xFF4B465C),
        outline = primario,
        outlineVariant = borde,
        inverseSurface = Color(0xFF181524),
        inverseOnSurface = fondo,
        inversePrimary = primario,
        scrim = Color.Black,
    )

private fun neonOscuro(
    primario: Color,
    sobrePrimario: Color,
    contenedorPrimario: Color,
    sobreContenedorPrimario: Color,
    fondo: Color,
    superficie: Color,
    variante: Color,
    borde: Color,
): ColorScheme =
    darkColorScheme(
        primary = primario,
        onPrimary = sobrePrimario,
        primaryContainer = contenedorPrimario,
        onPrimaryContainer = sobreContenedorPrimario,
        secondary = primario,
        onSecondary = sobrePrimario,
        secondaryContainer = variante,
        onSecondaryContainer = sobreContenedorPrimario,
        tertiary = primario,
        onTertiary = sobrePrimario,
        tertiaryContainer = contenedorPrimario,
        onTertiaryContainer = sobreContenedorPrimario,
        error = Color(0xFFFF8A8A),
        onError = Color(0xFF4A0008),
        errorContainer = Color(0xFF6E0E1A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = fondo,
        onBackground = Color(0xFFF5F3FA),
        surface = superficie,
        onSurface = Color(0xFFF5F3FA),
        surfaceVariant = variante,
        onSurfaceVariant = Color(0xFFC5BDD6),
        outline = primario,
        outlineVariant = borde,
        inverseSurface = Color(0xFFF5F3FA),
        inverseOnSurface = fondo,
        inversePrimary = primario,
        scrim = Color.Black,
    )
