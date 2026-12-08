package com.campusdigital.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Botón único de la aplicación. Evita que cada pantalla invente su propio
 * estilo y garantiza estados de carga y accesibilidad coherentes.
 */
@Suppress("LongParameterList")
@Composable
fun BotonCampus(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tipo: TipoBoton = TipoBoton.PRIMARIO,
    icono: ImageVector? = null,
    habilitado: Boolean = true,
    cargando: Boolean = false,
    descripcionAccesible: String? = null,
) {
    val habilitadoReal = habilitado && !cargando
    val modificador =
        if (descripcionAccesible == null) {
            modifier
        } else {
            modifier.semantics { contentDescription = descripcionAccesible }
        }

    val contenido: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            when {
                cargando ->
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                icono != null -> Icon(imageVector = icono, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            if (cargando || icono != null) {
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(text = texto)
        }
    }

    when (tipo) {
        TipoBoton.PRIMARIO ->
            Button(
                onClick = onClick,
                modifier = modificador,
                enabled = habilitadoReal,
            ) { contenido() }

        TipoBoton.SECUNDARIO ->
            OutlinedButton(
                onClick = onClick,
                modifier = modificador,
                enabled = habilitadoReal,
            ) { contenido() }

        TipoBoton.TEXTO ->
            TextButton(
                onClick = onClick,
                modifier = modificador,
                enabled = habilitadoReal,
            ) { contenido() }
    }
}
