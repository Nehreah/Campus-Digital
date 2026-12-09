package com.campusdigital.feature.perfil.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil

/**
 * Pantalla de creación inicial del perfil (plan 3.2).
 *
 * Se muestra solo cuando todavía no hay un perfil guardado. Al terminar,
 * entrega el perfil creado para que la app continúe sin volver a consultar la
 * base.
 */
@Composable
fun PantallaOnboarding(
    repositorio: RepositorioDePerfil,
    alTerminar: (Perfil) -> Unit,
    modifier: Modifier = Modifier,
) {
    val modelo: ViewModelOnboarding =
        viewModel(key = "onboarding") { ViewModelOnboarding(repositorio) }
    val estado by modelo.estado.collectAsStateWithLifecycle()

    LaunchedEffect(modelo) {
        modelo.eventos.collect { evento ->
            when (evento) {
                is EventoOnboarding.Guardado -> alTerminar(evento.perfil)
            }
        }
    }

    ContenidoOnboarding(
        estado = estado,
        alCambiarNombre = modelo::cambiarNombre,
        alGuardar = modelo::guardar,
        modifier = modifier,
    )
}

/**
 * Contenido sin estado para vistas previas y pruebas de interfaz.
 *
 * El campo de nombre es el único obligatorio; el texto de apoyo lo recuerda y
 * también anuncia el error con la región viva de accesibilidad.
 */
@Composable
fun ContenidoOnboarding(
    estado: EstadoOnboarding,
    alCambiarNombre: (String) -> Unit,
    alGuardar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Bienvenido a CampusDigital",
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text =
                "Crea tu perfil para empezar. Solo el nombre es obligatorio; " +
                    "el resto lo puedes añadir cuando quieras.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = alCambiarNombre,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        if (estado.errorNombre != null) {
                            liveRegion = LiveRegionMode.Polite
                        }
                    },
            enabled = !estado.guardando,
            singleLine = true,
            isError = estado.errorNombre != null,
            label = { Text(text = "Nombre") },
            placeholder = { Text(text = "Cómo quieres que te llamemos") },
            supportingText = {
                Text(text = estado.errorNombre?.mensaje ?: "Solo el nombre es obligatorio.")
            },
            keyboardOptions =
                KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
            keyboardActions =
                KeyboardActions(
                    onDone = {
                        if (estado.puedeGuardar) {
                            alGuardar()
                        }
                    },
                ),
        )
        Text(
            text =
                "Tus datos se guardan cifrados en este dispositivo. " +
                    "No necesitas conexión para crear tu perfil.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        estado.errorGeneral?.let { error ->
            Text(
                text = error.mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        BotonCampus(
            texto = "Guardar y continuar",
            onClick = alGuardar,
            modifier = Modifier.fillMaxWidth(),
            habilitado = estado.puedeGuardar,
            cargando = estado.guardando,
        )
    }
}

@Suppress("UnusedPrivateMember") // La usa la vista previa de Android Studio.
@Preview(showBackground = true)
@Composable
private fun VistaPreviaOnboarding() {
    TemaCampusDigital {
        ContenidoOnboarding(
            estado = EstadoOnboarding(),
            alCambiarNombre = {},
            alGuardar = {},
        )
    }
}
