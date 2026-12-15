package com.campusdigital.feature.share

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.model.Perfil
import com.campusdigital.platform.bluetooth.CanalBluetoothTarjeta
import com.campusdigital.platform.bluetooth.EstadoDisponibilidadBle

/**
 * Pantalla de intercambio de tarjeta estudiantil por Bluetooth (plan 8.5 y 8.9).
 */
@Composable
fun PantallaBluetooth(
    perfil: Perfil,
    canal: CanalBluetoothTarjeta,
    alGuardarContacto: suspend (DatosDeTarjeta) -> Resultado<Unit>,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambito = rememberCoroutineScope()
    val controlador =
        remember(canal, alGuardarContacto) {
            ControladorBluetooth(canal = canal, ambito = ambito, alGuardarTarjeta = alGuardarContacto)
        }
    val estado by controlador.estado.collectAsStateWithLifecycle()
    var modoPendientePermiso by remember { mutableStateOf(ModoBluetooth.SELECCION) }

    val lanzadorPermisos =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            controlador.alResponderPermisos(modoPendientePermiso)
        }

    DisposableEffect(controlador) {
        onDispose { controlador.detener() }
    }

    val iniciarModo: (ModoBluetooth) -> Unit = { modo ->
        modoPendientePermiso = modo
        if (modo == ModoBluetooth.ENVIAR) {
            controlador.iniciarEnviar()
        } else {
            controlador.iniciarRecibir()
        }
    }

    ContenidoBluetooth(
        estado = estado,
        alElegirEnviar = { iniciarModo(ModoBluetooth.ENVIAR) },
        alElegirRecibir = { iniciarModo(ModoBluetooth.RECIBIR) },
        alPedirPermisos = {
            val permisos = controlador.permisosPara(estado.modo)
            if (permisos.isNotEmpty()) {
                modoPendientePermiso = estado.modo
                lanzadorPermisos.launch(permisos.toTypedArray())
            }
        },
        alReintentar = { iniciarModo(estado.modo) },
        alConectar = controlador::conectarA,
        alConfirmarYEnviar = { controlador.confirmarYEnviar(perfil) },
        alConfirmarCodigoReceptor = controlador::confirmarCodigoReceptor,
        alGuardarTarjeta = controlador::guardarTarjetaRecibida,
        alCancelarModo = controlador::volverASeleccion,
        alVolver = {
            controlador.detener()
            alVolver()
        },
        modifier = modifier,
    )
}

/** Contenido sin estado de la pantalla Bluetooth para pruebas y vistas previas. */
@Suppress("LongParameterList")
@Composable
fun ContenidoBluetooth(
    estado: EstadoPantallaBluetooth,
    alElegirEnviar: () -> Unit,
    alElegirRecibir: () -> Unit,
    alPedirPermisos: () -> Unit,
    alReintentar: () -> Unit,
    alConectar: (com.campusdigital.platform.bluetooth.DispositivoBleEncontrado) -> Unit,
    alConfirmarYEnviar: () -> Unit,
    alConfirmarCodigoReceptor: () -> Unit,
    alGuardarTarjeta: (DatosDeTarjeta) -> Unit,
    alCancelarModo: () -> Unit,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        EncabezadoSeccion(
            titulo = "Compartir por Bluetooth",
            subtitulo = "Intercambio cifrado entre teléfonos cercanos",
            accion = {
                BotonCampus(texto = "Volver", onClick = alVolver, tipo = TipoBoton.TEXTO)
            },
        )
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (estado.modo == ModoBluetooth.SELECCION) {
                SelectorDeModoBle(alElegirEnviar, alElegirRecibir)
            } else if (estado.disponibilidad != EstadoDisponibilidadBle.DISPONIBLE) {
                TarjetaDisponibilidadBle(
                    disponibilidad = estado.disponibilidad,
                    alPedirPermisos = alPedirPermisos,
                    alReintentar = alReintentar,
                )
            } else if (estado.modo == ModoBluetooth.ENVIAR) {
                SeccionEmisorBle(estado, alConectar, alConfirmarYEnviar, alReintentar, alCancelarModo)
            } else {
                SeccionReceptorBle(estado, alConfirmarCodigoReceptor, alGuardarTarjeta, alReintentar, alCancelarModo)
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SelectorDeModoBle(
    alElegirEnviar: () -> Unit,
    alElegirRecibir: () -> Unit,
) {
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Enviar mi tarjeta", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Busca un teléfono en modo recibir, confirma el código de 6 dígitos y envía solo los campos activos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        BotonCampus(texto = "Enviar por Bluetooth", onClick = alElegirEnviar, icono = Icons.Outlined.Bluetooth)
    }
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Recibir una tarjeta", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Queda visible 60 segundos sin emparejamiento previo y revisa los datos antes de guardarlos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        BotonCampus(
            texto = "Recibir por Bluetooth",
            onClick = alElegirRecibir,
            tipo = TipoBoton.SECUNDARIO,
            icono = Icons.Outlined.Download,
        )
    }
}
