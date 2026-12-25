package com.campusdigital.navegacion

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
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
    alAmpliarMapa: (String?, Boolean) -> Unit,
    alAbrirHorario: () -> Unit,
) {
    composable(Destino.PERFIL.ruta) {
        RutaDePerfil(componente, perfil, importacion.hayImportacion == true, controlador, alActualizarPerfil, alAbrirRespaldo, alAmpliarMapa, alAbrirHorario)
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
    ampliar: (String?, Boolean) -> Unit,
    alAbrirHorario: () -> Unit,
) {
    val clavePerfil = perfil.codigo.ifBlank { "${perfil.nombre}|${perfil.apellido}" }
    PantallaPerfil(
        repositorio = componente.repositorioDePerfil,
        perfilInicial = perfil,
        alGuardar = alActualizarPerfil,
        alAbrirBluetooth = {
            controlador.navigate(RutasExtra.COMPARTIR_BLUETOOTH) { launchSingleTop = true }
        },
        minimapa = {
            MinimapaPerfil(componente, clavePerfil, perfil, ampliar)
            if (conMatricula) {
                TextButton(onClick = alAbrirHorario) { Text("Ver horario del día") }
            }
        },
        moduloNoticias = {
            TextButton(onClick = alAbrirRespaldo) { Text("Copias de seguridad") }
            ModuloNoticiasDesdeApp(componente)
        },
    )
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
