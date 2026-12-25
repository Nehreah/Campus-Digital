package com.campusdigital.core.designsystem.tema

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Tema único de la aplicación.
 *
 * @param modoOscuro sigue al sistema por defecto; se puede forzar en ajustes.
 * @param colorDinamico usa los colores del fondo de pantalla en Android 12+.
 *   Está apagado por defecto para conservar la identidad visual.
 */
@Composable
fun TemaCampusDigital(
    modoOscuro: Boolean = isSystemInDarkTheme(),
    colorDinamico: Boolean = false,
    temaAlternativo: Boolean = false,
    temaVioleta: Boolean = false,
    paleta: PaletaCampus? = null,
    content: @Composable () -> Unit,
) {
    val contexto = LocalContext.current
    val usaDinamico = colorDinamico && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val esquema =
        when {
            paleta != null -> paleta.esquema(modoOscuro)
            temaVioleta -> PaletaCampus.MORADO.esquema(modoOscuro)
            usaDinamico && modoOscuro -> dynamicDarkColorScheme(contexto)
            usaDinamico -> dynamicLightColorScheme(contexto)
            temaAlternativo && modoOscuro -> EsquemaCampusOscuro
            temaAlternativo -> EsquemaCampusClaro
            modoOscuro -> EsquemaOscuro
            else -> EsquemaClaro
        }

    MaterialTheme(
        colorScheme = esquema,
        typography = Tipografia,
        shapes = Formas,
        content = content,
    )
}
