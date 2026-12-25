package com.campusdigital.feature.perfil.edicion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.Perfil

/**
 * Tarjeta estudiantil con los datos que el usuario decidió mostrar (plan 3.3).
 *
 * El nombre siempre aparece; el resto depende de [Perfil.tarjeta]. Teléfono y
 * correo están apagados por defecto. El semestre se muestra siempre porque lo
 * calcula el calendario académico y no se edita a mano.
 */
@Composable
fun TarjetaEstudiante(
    perfil: Perfil,
    modifier: Modifier = Modifier,
) {
    val preferencias = perfil.tarjeta
    val carrera =
        perfil.carrera.takeIf { preferencias.mostrarCarrera && it.isNotBlank() }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = nombreVisible(perfil),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!carrera.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = carrera.uppercase(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val datos = datosVisibles(perfil)
        val codigo = datos.firstOrNull { it.first == "Código" }
        val semestre = datos.firstOrNull { it.first == "Semestre" }
        val extras = datos.filterNot { it.first == "Código" || it.first == "Semestre" }

        if (codigo != null || semestre != null) {
            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                codigo?.let { (etiqueta, valor) ->
                    ColumnaDatoDestacado(
                        icono = IconosCampus.Badge,
                        etiqueta = etiqueta,
                        valor = valor,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (codigo != null && semestre != null) {
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    )
                }
                semestre?.let { (etiqueta, valor) ->
                    ColumnaDatoDestacado(
                        icono = IconosCampus.CalendarMonth,
                        etiqueta = etiqueta,
                        valor = valor,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        if (extras.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            extras.forEach { (etiqueta, valor) ->
                DatoDeTarjeta(etiqueta = etiqueta, valor = valor)
            }
        }
    }
}

@Composable
private fun ColumnaDatoDestacado(
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column {
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DatoDeTarjeta(
    etiqueta: String,
    valor: String,
) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(
            text = etiqueta,
            modifier = Modifier.weight(0.38f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = valor,
            modifier = Modifier.weight(0.62f),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
