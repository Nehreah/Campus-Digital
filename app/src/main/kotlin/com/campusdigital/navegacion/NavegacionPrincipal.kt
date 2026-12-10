package com.campusdigital.navegacion

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.campusdigital.arranque.ArranqueDePerfil
import com.campusdigital.arranque.CargadorDePerfil
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.common.registro.RegistroSeguro
import com.campusdigital.core.designsystem.componentes.FabImportarDatos
import com.campusdigital.core.designsystem.componentes.rememberEstadoFab
import com.campusdigital.core.domain.academico.ImportarTabulado
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.estado.EstadoImportacion
import com.campusdigital.feature.asuntos.PantallaAsuntos
import com.campusdigital.feature.campus.PantallaCampus
import com.campusdigital.feature.carrera.PantallaCarrera
import com.campusdigital.feature.historia.PantallaHistoria
import com.campusdigital.feature.importer.PantallaVistaPrevia
import com.campusdigital.feature.perfil.PantallaPerfil
import com.campusdigital.feature.perfil.onboarding.PantallaOnboarding
import com.campusdigital.registro.DestinoDeRegistroLogcat
import kotlinx.coroutines.launch

/** Mensaje mientras el importador del SIRA no exista (fase 4). */
private const val MENSAJE_IMPORTADOR_PENDIENTE =
    "Próximamente podrás importar el tabulado del SIRA."

/**
 * Arranque de la app (fases 3.2 y 1.3).
 *
 * Si no hay perfil guardado se muestra el onboarding; si ya existe, se abre la
 * navegación habitual. Todo ocurre contra la base local, sin red.
 */
@Composable
fun NavegacionPrincipal(
    repositorioDePerfil: RepositorioDePerfil,
    importarTabulado: ImportarTabulado,
    repositorioAcademico: RepositorioAcademico,
    modifier: Modifier = Modifier,
) {
    var arranque by remember(repositorioDePerfil) {
        mutableStateOf<ArranqueDePerfil>(ArranqueDePerfil.Cargando)
    }

    LaunchedEffect(repositorioDePerfil) {
        arranque = CargadorDePerfil(repositorioDePerfil).cargar()
    }

    when (val estado = arranque) {
        ArranqueDePerfil.Cargando -> PantallaDeCarga(modifier = modifier)
        ArranqueDePerfil.Onboarding ->
            PantallaOnboarding(
                repositorio = repositorioDePerfil,
                alTerminar = { perfil -> arranque = ArranqueDePerfil.Listo(perfil) },
                modifier = modifier,
            )

        is ArranqueDePerfil.Listo ->
            NavegacionConPerfil(
                perfil = estado.perfil,
                repositorioDePerfil = repositorioDePerfil,
                importarTabulado = importarTabulado,
                repositorioAcademico = repositorioAcademico,
                alActualizarPerfil = { actualizado ->
                    arranque = ArranqueDePerfil.Listo(actualizado)
                },
                modifier = modifier,
            )
    }
}

/** Espera breve mientras se consulta el perfil local. */
@Composable
private fun PantallaDeCarga(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = "Cargando tu perfil" },
        )
    }
}

/**
 * Estructura global: barra inferior de cinco destinos, botón flotante
 * «Importar datos» y un grafo que conserva el estado de cada sección.
 */
@Composable
private fun NavegacionConPerfil(
    perfil: Perfil,
    repositorioDePerfil: RepositorioDePerfil,
    importarTabulado: ImportarTabulado,
    repositorioAcademico: RepositorioAcademico,
    alActualizarPerfil: (Perfil) -> Unit,
    modifier: Modifier = Modifier,
) {
    var perfilActual by remember(perfil) { mutableStateOf(perfil) }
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
                        importarYMostrarVistaPrevia()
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
            composable(Destino.PERFIL.ruta) {
                PantallaPerfil(
                    repositorio = repositorioDePerfil,
                    perfilInicial = perfilActual,
                    alGuardar = { actualizado ->
                        perfilActual = actualizado
                        alActualizarPerfil(actualizado)
                    },
                )
            }
            composable(Destino.CARRERA.ruta) { PantallaCarrera() }
            composable(Destino.CAMPUS.ruta) { PantallaCampus() }
            composable(Destino.ASUNTOS.ruta) { PantallaAsuntos() }
            composable(Destino.HISTORIA.ruta) { PantallaHistoria() }
            composable(RutasExtra.VISTA_PREVIA_IMPORTACION) {
                val tablaJson = controlador.getBackStackEntry(RutasExtra.VISTA_PREVIA_IMPORTACION).getString("tabla_json") ?: ""
                PantallaVistaPrevia(
                    repositorio = repositorioAcademico,
                    programa = perfilActual.programaAcademico(),
                    tabla = TablaDeTabulado.fromJson(tablaJson),
                    alImportar = { estadoImportacion.registrarImportacion() },
                )
            }
        }
    }

    private fun importarYMostrarVistaPrevia() {
        ambitoCorrutinas.launch {
            when (val resultado = importarTabulado()) {
                is Resultado.Exito -> {
                    controlador.navigate(RutasExtra.VISTA_PREVIA_IMPORTACION) {
                        putString("tabla_json", resultado.valor.toJson())
                    }
                }
                is Resultado.Fallo -> {
                    when (resultado.error.codigo) {
                        "usuario_cancelo" -> mensajes.showSnackbar("Selección cancelada.")
                        else -> mensajes.showSnackbar("Error al importar: ${resultado.error.mensaje}")
                    }
                }
            }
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