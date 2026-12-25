package com.campusdigital.navegacion

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Bandera interna reversible por flujo para activar el tema alternativo (Fase 3–5).
 * Por defecto permanece desactivada hasta completar la validación en dispositivo.
 */
internal class BanderasPilotoTema(
    val carreraYHorario: Boolean = false,
    val campus: Boolean = false,
)

@Composable
internal fun recordarBanderasPilotoTema(): BanderasPilotoTema {
    val ctx = LocalContext.current.applicationContext
    return remember(ctx) {
        val prefs = ctx.getSharedPreferences("piloto_tema", Context.MODE_PRIVATE)
        BanderasPilotoTema(
            carreraYHorario = prefs.getBoolean("carrera_horario", false),
            campus = prefs.getBoolean("campus", false),
        )
    }
}
