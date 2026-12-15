package com.campusdigital.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TextoTarjeta
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.platform.bluetooth.DispositivoBleEncontrado
import com.campusdigital.platform.bluetooth.EstadoConexionEmisorBle

/**
 * Flujo visual del teléfono que envía su tarjeta por Bluetooth (plan 8.5).
 */
@Composable
internal fun SeccionEmisorBle(
    estado: EstadoPantallaBluetooth,
    alConectar: (DispositivoBleEncontrado) -> Unit,
    alConfirmarYEnviar: () -> Unit,
    alReintentar: () -> Unit,
    alCancelar: () -> Unit,
) {
    when (val emisor = estado.estadoEmisor) {
        EstadoConexionEmisorBle.Inactivo,
        EstadoConexionEmisorBle.Escaneando,
        -> ListaDeDispositivosBle(estado.dispositivos, alConectar, alCancelar)

        is EstadoConexionEmisorBle.Conectando ->
            TarjetaProgresoBle(
                titulo = "Conectando con ${emisor.dispositivo.nombreVisible}",
                detalle = "Estableciendo clave efímera X25519...",
                alCancelar = alCancelar,
            )

        is EstadoConexionEmisorBle.EsperandoConfirmacion ->
            TarjetaCodigoConfirmacion(
                codigo = emisor.codigo,
                pregunta = "Compara este código con el otro teléfono antes de enviar tus datos.",
                textoConfirmar = "Confirmar y enviar",
                alConfirmar = alConfirmarYEnviar,
                alCancelar = alCancelar,
            )

        EstadoConexionEmisorBle.Confirmado ->
            TarjetaProgresoBle(
                titulo = "Enviando tarjeta cifrada",
                detalle = "Se comparten únicamente los campos que activaste.",
                alCancelar = alCancelar,
            )

        EstadoConexionEmisorBle.Enviado -> TarjetaEnvioCompletado(alCancelar)

        is EstadoConexionEmisorBle.Error ->
            TarjetaErrorBle(
                mensaje = emisor.detalle.mensaje,
                alReintentar = alReintentar,
                alCancelar = alCancelar,
            )
    }
}

@Composable
private fun ListaDeDispositivosBle(
    dispositivos: List<DispositivoBleEncontrado>,
    alConectar: (DispositivoBleEncontrado) -> Unit,
    alCancelar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.AutoMirrored.Outlined.BluetoothSearching, contentDescription = null)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Buscando receptores cercanos", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "El otro teléfono debe tocar «Recibir» para quedar visible 60 s.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                CircularProgressIndicator(strokeWidth = 2.dp)
            }
        }
        if (dispositivos.isEmpty()) {
            Text(
                text = "Aún no aparecen dispositivos de CampusDigital.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            dispositivos.forEach { dispositivo ->
                TarjetaCampus(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { alConectar(dispositivo) },
                ) {
                    TextoTarjeta(
                        titulo = dispositivo.nombreVisible,
                        detalle = "Señal ${dispositivo.rssi} dBm · Toca para conectar",
                    )
                }
            }
        }
        BotonCampus(texto = "Cancelar", onClick = alCancelar, tipo = TipoBoton.SECUNDARIO)
    }
}

@Composable
private fun TarjetaProgresoBle(
    titulo: String,
    detalle: String,
    alCancelar: () -> Unit,
) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text(titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))
        CircularProgressIndicator(strokeWidth = 2.dp)
        Spacer(modifier = Modifier.height(12.dp))
        BotonCampus(texto = "Cancelar", onClick = alCancelar, tipo = TipoBoton.TEXTO)
    }
}

@Composable
private fun TarjetaEnvioCompletado(alFinalizar: () -> Unit) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column {
                Text("Tarjeta enviada", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Los datos autorizados viajaron cifrados y autenticados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        BotonCampus(texto = "Listo", onClick = alFinalizar)
    }
}

@Composable
internal fun TarjetaErrorBle(
    mensaje: String,
    alReintentar: () -> Unit,
    alCancelar: () -> Unit,
) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("No se pudo completar", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(mensaje, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonCampus(
                texto = "Volver",
                onClick = alCancelar,
                modifier = Modifier.weight(1f),
                tipo = TipoBoton.SECUNDARIO,
            )
            BotonCampus(
                texto = "Reintentar",
                onClick = alReintentar,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
