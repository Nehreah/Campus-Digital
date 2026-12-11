package com.campusdigital.feature.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.feature.perfil.edicion.AccionesPerfil
import com.campusdigital.feature.perfil.edicion.EstadoPerfil
import com.campusdigital.feature.perfil.edicion.EventoPerfil
import com.campusdigital.feature.perfil.edicion.FormularioPerfil
import com.campusdigital.feature.perfil.edicion.TarjetaEstudiante
import com.campusdigital.feature.perfil.edicion.ViewModelPerfil

/**
 * Pantalla de perfil conectada al repositorio local (plan 3.3).
 *
 * Muestra la tarjeta con los datos elegidos y permite editar todos los campos.
 * Al guardar avisa a la navegación con el perfil ya persistido.
 */
@Composable
fun PantallaPerfil(
    repositorio: RepositorioDePerfil,
    perfilInicial: Perfil,
    alGuardar: (Perfil) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modelo: ViewModelPerfil =
        viewModel(key = "perfil") { ViewModelPerfil(repositorio, perfilInicial) }
    val estado by modelo.estado.collectAsStateWithLifecycle()

    LaunchedEffect(modelo, perfilInicial) { modelo.recibirPerfil(perfilInicial) }
    LaunchedEffect(modelo) {
        modelo.eventos.collect { evento ->
            when (evento) {
                is EventoPerfil.Guardado -> alGuardar(evento.perfil)
            }
        }
    }

    val acciones =
        remember(modelo) {
            AccionesPerfil(
                editar = modelo::iniciarEdicion,
                cancelar = modelo::cancelarEdicion,
                guardar = modelo::guardar,
                cambiarCampo = modelo::cambiarCampo,
                cambiarPreferencia = modelo::cambiarPreferencia,
            )
        }

    ContenidoPerfil(estado = estado, acciones = acciones, modifier = modifier)
}

/**
 * Contenido sin estado de la pantalla de perfil.
 *
 * En modo lectura enseña la tarjeta; en modo edición añade el formulario y los
 * botones de guardar o cancelar.
 */
@Composable
fun ContenidoPerfil(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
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
            titulo = if (estado.editando) "Editar perfil" else "Perfil",
            subtitulo =
                if (estado.editando) {
                    "Solo el nombre es obligatorio"
                } else {
                    "Tus datos académicos"
                },
            accion =
                if (estado.editando) {
                    null
                } else {
                    {
                        BotonCampus(
                            texto = "Editar",
                            onClick = acciones.editar,
                            tipo = TipoBoton.TEXTO,
                        )
                    }
                },
        )
        TarjetaEstudiante(
            perfil = estado.perfil,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        MensajesDeEstado(estado = estado)
        if (estado.editando) {
            Spacer(modifier = Modifier.height(20.dp))
            FormularioPerfil(estado = estado, acciones = acciones)
            Spacer(modifier = Modifier.height(24.dp))
            BotonesDeEdicion(estado = estado, acciones = acciones)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Tus datos se guardan cifrados en este dispositivo.",
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun MensajesDeEstado(estado: EstadoPerfil) {
    val error = estado.errorGeneral
    val mensaje = error?.mensaje ?: estado.mensaje ?: return
    Text(
        text = mensaje,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color =
            if (error == null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
    )
}

@Composable
private fun BotonesDeEdicion(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BotonCampus(
            texto = "Guardar",
            onClick = acciones.guardar,
            modifier = Modifier.weight(1f),
            habilitado = !estado.guardando,
            cargando = estado.guardando,
        )
        BotonCampus(
            texto = "Cancelar",
            onClick = acciones.cancelar,
            modifier = Modifier.weight(1f),
            tipo = TipoBoton.SECUNDARIO,
            habilitado = !estado.guardando,
        )
    }
}

@Suppress("UnusedPrivateMember") // La usa la vista previa de Android Studio.
@Preview(showBackground = true)
@Composable
private fun VistaPreviaPerfil() {
    val perfil =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            semestre = 4,
        )
    TemaCampusDigital {
        ContenidoPerfil(
            estado = EstadoPerfil(perfil = perfil, original = perfil),
            acciones = AccionesPerfil(),
        )
    }
}
