package com.campusdigital.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.platform.bluetooth.EstadoDisponibilidadBle

/** Muestra el código visual de 6 dígitos y los botones de confirmación o rechazo. */
@Composable
internal fun TarjetaCodigoConfirmacion(
    codigo: String,
    pregunta: String,
    textoConfirmar: String,
    alConfirmar: () -> Unit,
    alCancelar: () -> Unit,
) {
    val codigoEspaciado = if (codigo.length == 6) "${codigo.take(3)} ${codigo.drop(3)}" else codigo
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Código de verificación",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = codigoEspaciado,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier.semantics {
                        contentDescription = "Código de verificación $codigo"
                        liveRegion = LiveRegionMode.Polite
                    },
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = pregunta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BotonCampus(
                    texto = "Cancelar",
                    onClick = alCancelar,
                    modifier = Modifier.weight(1f),
                    tipo = TipoBoton.SECUNDARIO,
                )
                BotonCampus(
                    texto = textoConfirmar,
                    onClick = alConfirmar,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Explica cómo activar Bluetooth, ubicación o permisos cuando faltan. */
@Composable
internal fun TarjetaDisponibilidadBle(
    disponibilidad: EstadoDisponibilidadBle,
    alPedirPermisos: () -> Unit,
    alReintentar: () -> Unit,
) {
    val (titulo, detalle, esPermiso) =
        when (disponibilidad) {
            EstadoDisponibilidadBle.NO_SOPORTADO ->
                Triple(
                    "Bluetooth no compatible",
                    "Este dispositivo no cuenta con Bluetooth de baja energía (BLE). " +
                        "Puedes compartir con código QR o archivo de contacto desde Perfil.",
                    false,
                )
            EstadoDisponibilidadBle.BLUETOOTH_APAGADO ->
                Triple(
                    "Bluetooth apagado",
                    "Enciende el Bluetooth del teléfono y vuelve a intentarlo.",
                    false,
                )
            EstadoDisponibilidadBle.UBICACION_APAGADA ->
                Triple(
                    "Ubicación requerida en esta versión",
                    "En Android 11 o anterior el sistema exige encender la ubicación para detectar teléfonos cercanos.",
                    false,
                )
            EstadoDisponibilidadBle.PERMISOS_FALTANTES ->
                Triple(
                    "Permiso necesario",
                    "Concede el permiso de Bluetooth cercano para descubrir o anunciarte ante otro teléfono.",
                    true,
                )
            EstadoDisponibilidadBle.DISPONIBLE -> return
        }
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text(text = titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = detalle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (esPermiso) {
            BotonCampus(texto = "Conceder permiso", onClick = alPedirPermisos)
        } else if (disponibilidad != EstadoDisponibilidadBle.NO_SOPORTADO) {
            BotonCampus(texto = "Comprobar de nuevo", onClick = alReintentar)
        }
    }
}
