package com.campusdigital.core.designsystem.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Tipografía base de Material 3 con ajustes de legibilidad.
 *
 * No se fijan tamaños absolutos en las pantallas: Compose respeta la escala de
 * texto del sistema (accesibilidad) y estas variantes solo definen jerarquía.
 */
val Tipografia =
    Typography(
        displaySmall =
            Typography().displaySmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
            ),
        headlineMedium =
            Typography().headlineMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
            ),
        headlineSmall =
            Typography().headlineSmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
            ),
        titleLarge =
            Typography().titleLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.SemiBold,
            ),
        titleMedium =
            Typography().titleMedium.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
            ),
        bodyLarge =
            Typography().bodyLarge.copy(
                fontFamily = FontFamily.SansSerif,
                lineHeight = 24.sp,
            ),
        bodyMedium =
            Typography().bodyMedium.copy(
                fontFamily = FontFamily.SansSerif,
                lineHeight = 20.sp,
            ),
        labelLarge =
            Typography().labelLarge.copy(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Medium,
            ),
    )
