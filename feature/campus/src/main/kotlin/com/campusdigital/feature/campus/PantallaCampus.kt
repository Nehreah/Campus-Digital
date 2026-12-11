package com.campusdigital.feature.campus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio

/**
 * Pantalla de campus. Se completa en las fases 11, 12 y 13.
 *
 * Mientras tanto, «Ir al edificio» desde el horario deja el código elegido y
 * esta pantalla confirma la selección en lugar de fallar o abrir una vista
 * inexistente.
 */
@Composable
fun PantallaCampus(
    edificioSeleccionado: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(titulo = "Campus", subtitulo = "Sede Meléndez")
        if (edificioSeleccionado != null) {
            TarjetaDeEdificio(edificioSeleccionado)
        }
        EstadoVacio(
            titulo = "Explora el campus",
            mensaje = "Aquí encontrarás los edificios, zonas y espacios deportivos y culturales.",
        )
    }
}

@Composable
private fun TarjetaDeEdificio(codigo: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier =
            Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "Edificio $codigo",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text("Elegido desde el horario del semestre.")
            Text(
                "La ficha y el mapa del campus llegan en las fases 11 a 13.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
