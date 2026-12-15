package com.campusdigital.feature.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.domain.compartir.TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS
import com.campusdigital.platform.bluetooth.EstadoAnuncioBle

/**
 * Flujo visual del receptor: visibilidad de 60 s, código y vista previa (plan 8.5).
 */
@Composable
internal fun SeccionReceptorBle(
    estado: EstadoPantallaBluetooth,
    alConfirmarCodigo: () -> Unit,
    alGuardarTarjeta: (DatosDeTarjeta) -> Unit,
    alReintentar: () -> Unit,
    alCancelar: () -> Unit,
) {
    when (val receptor = estado.estadoReceptor) {
        EstadoAnuncioBle.Inactivo ->
            TarjetaVisibilidadBle(TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS, alCancelar)

        is EstadoAnuncioBle.Anunciando ->
            TarjetaVisibilidadBle(receptor.segundosRestantes, alCancelar)

        is EstadoAnuncioBle.EsperandoConfirmacion ->
            TarjetaCodigoConfirmacion(
                codigo = receptor.codigo,
                pregunta = "¿Ves este mismo código en el teléfono que te envía la tarjeta?",
                textoConfirmar = "Confirmar código",
                alConfirmar = alConfirmarCodigo,
                alCancelar = alCancelar,
            )

        EstadoAnuncioBle.Confirmado ->
            TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
                Text("Recibiendo tarjeta...", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Descifrando y validando los datos recibidos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

        is EstadoAnuncioBle.Recibido ->
            VistaPreviaTarjetaRecibida(
                datos = receptor.datos,
                guardado = estado.contactoGuardado,
                mensaje = estado.mensajeEstado,
                alGuardar = { alGuardarTarjeta(receptor.datos) },
                alDescartar = alCancelar,
            )

        is EstadoAnuncioBle.Error ->
            TarjetaErrorBle(
                mensaje = receptor.detalle.mensaje,
                alReintentar = alReintentar,
                alCancelar = alCancelar,
            )
    }
}

@Composable
private fun TarjetaVisibilidadBle(
    segundosRestantes: Int,
    alCancelar: () -> Unit,
) {
    val progreso =
        (segundosRestantes.toFloat() / TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS.toFloat())
            .coerceIn(0f, 1f)
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Listo para recibir", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Visible por Bluetooth durante $segundosRestantes s. El otro teléfono debe elegir «Enviar».",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        LinearProgressIndicator(progress = { progreso }, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))
        BotonCampus(texto = "Detener", onClick = alCancelar, tipo = TipoBoton.SECUNDARIO)
    }
}

@Composable
private fun VistaPreviaTarjetaRecibida(
    datos: DatosDeTarjeta,
    guardado: Boolean,
    mensaje: String?,
    alGuardar: () -> Unit,
    alDescartar: () -> Unit,
) {
    val nombreCompleto = listOfNotNull(datos.nombre, datos.apellido).joinToString(" ")
    val campos = camposRecibidos(datos)
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Vista previa recibida", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(nombreCompleto, style = MaterialTheme.typography.headlineSmall)
        datos.carrera?.let { carrera ->
            Text(
                text = carrera,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            campos.forEach { (etiqueta, valor) ->
                Text(text = "$etiqueta: $valor", style = MaterialTheme.typography.bodyMedium)
            }
        }
        mensaje?.let { aviso ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = aviso, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonCampus(
                texto = if (guardado) "Cerrar" else "Descartar",
                onClick = alDescartar,
                modifier = Modifier.weight(1f),
                tipo = TipoBoton.SECUNDARIO,
            )
            BotonCampus(
                texto = "Guardar contacto",
                onClick = alGuardar,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun camposRecibidos(datos: DatosDeTarjeta): List<Pair<String, String>> =
    buildList {
        datos.codigo?.let { add("Código" to it) }
        datos.correo?.let { add("Correo" to it) }
        datos.telefono?.let { add("Teléfono" to it) }
        datos.youtube?.let { add("YouTube" to it) }
        datos.github?.let { add("GitHub" to it) }
        datos.paginaWeb?.let { add("Página web" to it) }
        add("Semestre" to datos.semestre.toString())
    }
