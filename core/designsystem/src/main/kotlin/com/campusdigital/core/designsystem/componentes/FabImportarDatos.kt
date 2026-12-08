package com.campusdigital.core.designsystem.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Etiqueta única del botón: la leen el usuario, TalkBack y las pruebas. */
const val ETIQUETA_FAB_IMPORTAR: String = "Importar datos"

/**
 * Botón flotante global «Importar datos» (plan 8.1, fase 1.4).
 *
 * Vive en la estructura de la app, no en cada pantalla: se muestra en todas
 * mientras no exista una importación válida y desaparece al importar. La
 * variante [contraida] es un círculo con icono para las pantallas con
 * acciones propias, donde la etiqueta extendida taparía contenido.
 *
 * @param visible regido por `EstadoImportacion.debeMostrarFab`.
 * @param contraido colapsa la etiqueta; el icono gana descripción accesible.
 */
@Composable
fun FabImportarDatos(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contraido: Boolean = false,
    icono: ImageVector = Icons.Filled.FileDownload,
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0.85f) + fadeIn(),
        exit = scaleOut(targetScale = 0.85f) + fadeOut(),
        modifier = modifier,
    ) {
        if (contraido) {
            // Sin texto visible hace falta descripción para TalkBack.
            FloatingActionButton(
                onClick = onClick,
                modifier = Modifier.semantics { contentDescription = ETIQUETA_FAB_IMPORTAR },
            ) {
                Icon(imageVector = icono, contentDescription = null)
            }
        } else {
            ExtendedFloatingActionButton(
                onClick = onClick,
                // Material 3 limpia la semántica del texto para la animación de
                // colapso, así que la etiqueta accesible se fija aquí. Como es
                // idéntica al texto visible, TalkBack la anuncia una sola vez.
                modifier = Modifier.semantics { contentDescription = ETIQUETA_FAB_IMPORTAR },
                icon = { Icon(imageVector = icono, contentDescription = null) },
                // El texto es sp y sigue la escala del sistema (accesibilidad).
                text = { Text(text = ETIQUETA_FAB_IMPORTAR) },
            )
        }
    }
}
