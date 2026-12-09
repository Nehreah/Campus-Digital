package com.campusdigital.feature.perfil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TextoTarjeta
import com.campusdigital.core.model.Perfil

/**
 * Pantalla de perfil con los datos guardados (plan 3.2).
 *
 * Por ahora muestra el resumen que crea el onboarding; la edición completa y
 * la tarjeta estudiantil llegan en la fase 3.3.
 */
@Composable
fun PantallaPerfil(
    perfil: Perfil,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
    ) {
        EncabezadoSeccion(
            titulo = "Perfil",
            subtitulo = "Tus datos académicos",
        )
        TarjetaCampus(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
        ) {
            TextoTarjeta(
                titulo = nombreCompleto(perfil),
                detalle = perfil.carrera.ifBlank { null },
            )
            if (perfil.codigo.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Código: ${perfil.codigo}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = "Tu perfil se guarda cifrado en este dispositivo.",
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun nombreCompleto(perfil: Perfil): String =
    listOf(perfil.nombre, perfil.apellido)
        .filter { it.isNotBlank() }
        .joinToString(" ")
