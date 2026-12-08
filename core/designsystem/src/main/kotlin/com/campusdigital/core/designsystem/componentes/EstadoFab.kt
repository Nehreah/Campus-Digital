package com.campusdigital.core.designsystem.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll

/** Desplazamiento mínimo (px) que contrae o expande el botón flotante. */
private const val UMBRAL_DESPLAZAMIENTO = 8f

/**
 * Estado compartido del botón flotante: expandido o contraído por
 * desplazamiento (plan 8.1: «se contrae al desplazarse»).
 *
 * Se crea una vez en la estructura global con [rememberEstadoFab] y se pasa a
 * las pantallas con lista mediante [contraerAlDesplazarse].
 */
@Stable
class EstadoFab {
    var contraido by mutableStateOf(false)
        private set

    /** Contrae el botón a un círculo con icono. */
    fun contraer() {
        contraido = true
    }

    /** Devuelve la etiqueta completa. */
    fun expandir() {
        contraido = false
    }
}

/** Recuerda el estado del botón flotante durante la vida de la pantalla. */
@Composable
fun rememberEstadoFab(): EstadoFab = remember { EstadoFab() }

/**
 * Contrae el botón al desplazar hacia abajo y lo expande al volver hacia
 * arriba. Se aplica a la lista de la pantalla (por ejemplo `LazyColumn`); no
 * consume el desplazamiento, solo lo observa.
 */
@Composable
fun Modifier.contraerAlDesplazarse(estado: EstadoFab): Modifier {
    val conexion =
        remember(estado) {
            object : NestedScrollConnection {
                override fun onPreScroll(
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    when {
                        available.y < -UMBRAL_DESPLAZAMIENTO -> estado.contraer()
                        available.y > UMBRAL_DESPLAZAMIENTO -> estado.expandir()
                    }
                    return Offset.Zero
                }
            }
        }
    return nestedScroll(conexion)
}
