package com.campusdigital.navegacion

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.campusdigital.core.common.registro.RegistroSeguro
import com.campusdigital.core.designsystem.componentes.FabImportarDatos
import com.campusdigital.core.designsystem.componentes.rememberEstadoFab
import com.campusdigital.estado.EstadoImportacion
import com.campusdigital.feature.asuntos.PantallaAsuntos
import com.campusdigital.feature.campus.PantallaCampus
import com.campusdigital.feature.carrera.PantallaCarrera
import com.campusdigital.feature.historia.PantallaHistoria
import com.campusdigital.feature.perfil.PantallaPerfil
import com.campusdigital.registro.DestinoDeRegistroLogcat
import kotlinx.coroutines.launch

/** Mensaje mientras el importador del SIRA no exista (fase 4). */
private const val MENSAJE_IMPORTADOR_PENDIENTE =
    "Próximamente podrás importar el tabulado del SIRA."

/**
 * Estructura global: barra inferior de cinco destinos, botón flotante
 * «Importar datos» y un grafo de navegación que conserva el estado de cada
 * sección al cambiar de pestaña (fases 1.3 y 1.4).
 */
@Composable
fun NavegacionPrincipal(modifier: Modifier = Modifier) {
    val controlador = rememberNavController()
    val entradaActual by controlador.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    val estadoImportacion =
        remember {
            EstadoImportacion(RegistroSeguro(DestinoDeRegistroLogcat()))
        }
    val estadoFab = rememberEstadoFab()
    val hayImportacion by estadoImportacion.hayImportacion.collectAsState()
    val mensajes = remember { SnackbarHostState() }
    val ambitoCorrutinas = rememberCoroutineScope()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = mensajes) },
        floatingActionButton = {
            FabImportarDatos(
                visible = EstadoImportacion.debeMostrarFab(hayImportacion),
                contraido = estadoFab.contraido,
                onClick = {
                    ambitoCorrutinas.launch {
                        mensajes.showSnackbar(MENSAJE_IMPORTADOR_PENDIENTE)
                    }
                },
            )
        },
        bottomBar = {
            BarraInferior(controlador = controlador, rutaActual = rutaActual)
        },
    ) { relleno ->
        NavHost(
            navController = controlador,
            startDestination = Destino.PERFIL.ruta,
            modifier = Modifier.padding(relleno),
        ) {
            composable(Destino.PERFIL.ruta) { PantallaPerfil() }
            composable(Destino.CARRERA.ruta) { PantallaCarrera() }
            composable(Destino.CAMPUS.ruta) { PantallaCampus() }
            composable(Destino.ASUNTOS.ruta) { PantallaAsuntos() }
            composable(Destino.HISTORIA.ruta) { PantallaHistoria() }
        }
    }
}

/** Barra inferior de cinco destinos; conserva el estado de cada pestaña. */
@Composable
private fun BarraInferior(
    controlador: NavHostController,
    rutaActual: String?,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        Destino.entries.forEach { destino ->
            NavigationBarItem(
                selected = rutaActual == destino.ruta,
                onClick = {
                    controlador.navigate(destino.ruta) {
                        popUpTo(controlador.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = destino.icono,
                        contentDescription = null,
                    )
                },
                label = { Text(destino.etiqueta) },
            )
        }
    }
}
