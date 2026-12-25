package com.campusdigital.navegacion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.Perfil
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.perfil.PantallaPerfil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Subgrafo de Perfil, Bluetooth, respaldo e importación SIRA. */
internal fun NavGraphBuilder.grafoPerfil(
    componente: ComponenteApp,
    perfil: Perfil,
    importacion: ImportacionPendiente,
    controlador: NavHostController,
    ambito: CoroutineScope,
    mensajes: SnackbarHostState,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    alAbrirHorario: () -> Unit,
) {
    composable(Destino.PERFIL.ruta) {
        RutaDePerfil(componente, perfil, importacion.hayImportacion == true, controlador, alActualizarPerfil, alAbrirRespaldo, alAbrirHorario)
    }
    composable(RutasExtra.COMPARTIR_BLUETOOTH) {
        RutaDeBluetooth(componente, perfil) { controlador.popBackStack() }
    }
    composable(RutasExtra.VISTA_PREVIA_IMPORTACION) {
        RutaDeVistaPrevia(
            importacion = importacion,
            componente = componente,
            controlador = controlador,
            ambito = ambito,
            mensajes = mensajes,
            alActualizarPerfil = alActualizarPerfil,
        )
    }
}

@Composable
private fun RutaDePerfil(
    componente: ComponenteApp,
    perfil: Perfil,
    conMatricula: Boolean,
    controlador: NavHostController,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    alAbrirHorario: () -> Unit,
) {
    PantallaPerfil(
        repositorio = componente.repositorioDePerfil,
        perfilInicial = perfil,
        alGuardar = alActualizarPerfil,
        alAbrirBluetooth = {
            controlador.navigate(RutasExtra.COMPARTIR_BLUETOOTH) { launchSingleTop = true }
        },
        moduloNoticias = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (conMatricula) {
                    FilaAccionPerfil(
                        icono = IconosCampus.Schedule,
                        texto = "Ver horario del día",
                        onClick = alAbrirHorario,
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                    )
                }
                FilaAccionPerfil(
                    icono = IconosCampus.Security,
                    texto = "Copias de seguridad",
                    onClick = alAbrirRespaldo,
                )
                Spacer(modifier = Modifier.height(10.dp))
                ModuloNoticiasDesdeApp(componente)
            }
        },
    )
}

@Composable
private fun FilaAccionPerfil(
    icono: ImageVector,
    texto: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = texto,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Icon(
            imageVector = IconosCampus.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RutaDeVistaPrevia(
    importacion: ImportacionPendiente,
    componente: ComponenteApp,
    controlador: NavHostController,
    ambito: CoroutineScope,
    mensajes: SnackbarHostState,
    alActualizarPerfil: (Perfil) -> Unit,
) {
    val tabulado = importacion.tabulado
    if (tabulado == null) {
        LaunchedEffect(Unit) { controlador.popBackStack() }
        return
    }
    RevisarImportacion(
        tabulado = tabulado,
        repositorio = componente.repositorioAcademico,
        alCancelar = {
            controlador.popBackStack()
            importacion.tabulado = null
        },
        alImportar = { fusion ->
            ambito.launch {
                componente.repositorioDePerfil.obtener()?.let(alActualizarPerfil)
                importacion.hayImportacion = true
                controlador.popBackStack()
                importacion.tabulado = null
                mensajes.showSnackbar(
                    if (fusion.tareasArchivadas > 0) {
                        "Tabulado importado. ${fusion.tareasArchivadas} tarea(s) " +
                            "de asignaturas ausentes pasaron a Archivo."
                    } else {
                        "Tabulado importado."
                    },
                )
            }
        },
    )
}
