package com.campusdigital.navegacion

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.campusdigital.actualizaciones.BannerActualizacionApp
import com.campusdigital.arranque.ArranqueDePerfil
import com.campusdigital.arranque.CargadorDePerfil
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.database.campus.LectorDeCampusSqlite
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.FabImportarDatos
import com.campusdigital.core.designsystem.componentes.FondoEstelarVioleta
import com.campusdigital.core.designsystem.componentes.rememberEstadoFab
import com.campusdigital.core.designsystem.tema.PaletaCampus
import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.di.ComponenteApp
import com.campusdigital.estado.EstadoImportacion
import com.campusdigital.feature.asuntos.PantallaAsuntos
import com.campusdigital.feature.asuntos.SeccionAsuntos
import com.campusdigital.feature.campus.PantallaCampus
import com.campusdigital.feature.carrera.PantallaCarrera
import com.campusdigital.feature.perfil.PantallaPerfil
import com.campusdigital.feature.perfil.onboarding.PantallaOnboarding
import com.campusdigital.feature.tasks.PantallaAsignatura
import com.campusdigital.feature.tasks.PantallaTarea
import com.campusdigital.feature.tasks.PantallaTareas
import com.campusdigital.notificaciones.reprogramarRecordatorio
import com.campusdigital.notificaciones.recordarAvisosDeModeracion
import com.campusdigital.notificaciones.solicitarPermisoDeRecordatorios
import com.campusdigital.platform.pdf.LectorPdf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Arranque de la app (fases 3.2 y 1.3).
 *
 * Si no hay perfil guardado se muestra el onboarding; si ya existe, se abre la
 * navegación habitual. Todo ocurre contra la base local, sin red.
 */
@Composable
fun NavegacionPrincipal(
    componente: ComponenteApp,
    modifier: Modifier = Modifier,
    paletaActual: PaletaCampus = PaletaCampus.ROJO,
    modoOscuro: Boolean = false,
    alCambiarPaleta: (PaletaCampus) -> Unit = {},
    alCambiarModoOscuro: (Boolean) -> Unit = {},
) {
    val repositorioDePerfil = componente.repositorioDePerfil
    var arranque by remember(repositorioDePerfil) {
        mutableStateOf<ArranqueDePerfil>(ArranqueDePerfil.Cargando)
    }

    var respaldoAbierto by remember { mutableStateOf(false) }
    var revisionRespaldo by remember { mutableIntStateOf(0) }
    LaunchedEffect(repositorioDePerfil, revisionRespaldo) {
        arranque = CargadorDePerfil(repositorioDePerfil).cargar()
    }

    if (respaldoAbierto) {
        com.campusdigital.respaldo.PantallaRespaldo(
            componente = componente,
            alCerrar = { respaldoAbierto = false },
            alRestaurar = {
                arranque = ArranqueDePerfil.Cargando
                revisionRespaldo++
                respaldoAbierto = false
            },
        )
        return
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
                componente = componente,
                alAbrirRespaldo = { respaldoAbierto = true },
                alActualizarPerfil = { actualizado ->
                    arranque = ArranqueDePerfil.Listo(actualizado)
                },
                paletaActual = paletaActual,
                modoOscuro = modoOscuro,
                alCambiarPaleta = alCambiarPaleta,
                alCambiarModoOscuro = alCambiarModoOscuro,
                modifier = modifier,
            )
    }
}

/** Espera breve mientras se consulta el perfil local. */
@Composable
internal fun PantallaDeCarga(
    modifier: Modifier = Modifier,
    descripcion: String = "Cargando tu perfil",
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.semantics { contentDescription = descripcion },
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
    componente: ComponenteApp,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    paletaActual: PaletaCampus,
    modoOscuro: Boolean,
    alCambiarPaleta: (PaletaCampus) -> Unit,
    alCambiarModoOscuro: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val controlador = rememberNavController()
    val entradaActual by controlador.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route
    val importacion: ImportacionPendiente = viewModel()
    val enVistaPrevia = rutaActual == RutasExtra.VISTA_PREVIA_IMPORTACION
    val ocultarFab = enVistaPrevia || rutaActual == RutasExtra.COMPARTIR_BLUETOOTH
    val mensajes = remember { SnackbarHostState() }
    val ambitoCorrutinas = rememberCoroutineScope()
    val actividad = LocalActivity.current
    val gestorActualizaciones = componente.coordinadorActualizacion.gestor
    var estadoActualizacion by remember { mutableStateOf<EstadoActualizacion>(EstadoActualizacion.SinComprobar) }

    LaunchedEffect(gestorActualizaciones) {
        estadoActualizacion = gestorActualizaciones.comprobar(System.currentTimeMillis())
    }

    EfectosDeImportacion(importacion, componente, controlador, mensajes)

    val rutasActuales = entradaActual?.destination?.hierarchy?.mapNotNull { it.route }?.toSet().orEmpty()
    val enCampus = Destino.CAMPUS.ruta in rutasActuales

    FondoEstelarVioleta {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = mensajes) },
            floatingActionButton = { FabDelTabulado(importacion, componente.lectorPdf, ocultarFab) },
            bottomBar = { if (!enVistaPrevia) BarraInferior(controlador = controlador, rutasActuales = rutasActuales, estiloAtlas = enCampus) },
        ) { relleno ->
            val layoutDir = androidx.compose.ui.platform.LocalLayoutDirection.current
            Box(
                modifier = if (enCampus) {
                    Modifier.padding(
                        start = relleno.calculateLeftPadding(layoutDir),
                        end = relleno.calculateRightPadding(layoutDir),
                    )
                } else {
                    Modifier.padding(relleno)
                },
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    BannerActualizacionApp(
                        estado = estadoActualizacion,
                        alRecordarMasTarde = { codigo ->
                            estadoActualizacion = EstadoActualizacion.AlDia
                            ambitoCorrutinas.launch {
                                gestorActualizaciones.recordarMasTarde(codigo, System.currentTimeMillis())
                            }
                        },
                        alCompletarInstalacion = {
                            actividad?.let { componente.coordinadorActualizacion.iniciarActualizacion(it) }
                        },
                    )
                    GrafoPrincipal(
                        controlador = controlador,
                        componente = componente,
                        perfil = perfil,
                        importacion = importacion,
                        mensajes = mensajes,
                        alActualizarPerfil = alActualizarPerfil,
                        alAbrirRespaldo = alAbrirRespaldo,
                        paletaActual = paletaActual,
                        modoOscuro = modoOscuro,
                        alCambiarPaleta = alCambiarPaleta,
                        alCambiarModoOscuro = alCambiarModoOscuro,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (importacion.leyendo) {
                    PantallaDeCarga(descripcion = "Leyendo el tabulado")
                }
            }
        }
    }
}

@Composable
private fun GrafoPrincipal(
    controlador: NavHostController,
    componente: ComponenteApp,
    perfil: Perfil,
    importacion: ImportacionPendiente,
    mensajes: SnackbarHostState,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    paletaActual: PaletaCampus,
    modoOscuro: Boolean,
    alCambiarPaleta: (PaletaCampus) -> Unit,
    alCambiarModoOscuro: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambitoCorrutinas = rememberCoroutineScope()
    val clavePerfil = perfil.codigo.ifBlank { "${perfil.nombre}|${perfil.apellido}" }
    var edificioSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var navegarAlAmpliar by rememberSaveable { mutableStateOf(false) }
    var abrirHorarioCarrera by rememberSaveable { mutableStateOf(false) }
    var codigoDetalleCampus by rememberSaveable { mutableStateOf<String?>(null) }
    var recargaTareas by remember { mutableIntStateOf(0) }
    val abrirEdificio: (String) -> Unit = { edificio ->
        edificioSeleccionado = edificio
        navegarAlAmpliar = false
        codigoDetalleCampus = null
        controlador.navigate(Destino.CAMPUS.ruta) { launchSingleTop = true }
    }

    NavHost(
        navController = controlador,
        startDestination = Destino.PERFIL.ruta,
        modifier = modifier,
    ) {
        grafoPerfil(
            componente = componente,
            perfil = perfil,
            importacion = importacion,
            controlador = controlador,
            ambito = ambitoCorrutinas,
            mensajes = mensajes,
            alActualizarPerfil = alActualizarPerfil,
            alAbrirRespaldo = alAbrirRespaldo,
            alAbrirHorario = {
                abrirHorarioCarrera = true
                controlador.navigate(Destino.CARRERA.ruta) { launchSingleTop = true }
            },
            paletaActual = paletaActual,
            modoOscuro = modoOscuro,
            alCambiarPaleta = alCambiarPaleta,
            alCambiarModoOscuro = alCambiarModoOscuro,
        )
        grafoCarreraYTareas(
            componente = componente,
            importacion = importacion,
            controlador = controlador,
            recargaTareas = recargaTareas,
            iniciarEnHorario = abrirHorarioCarrera,
            alConsumirHorarioInicial = { abrirHorarioCarrera = false },
            alRecargarTareas = { recargaTareas++ },
            alIrAlEdificio = abrirEdificio,
        )
        grafoCampusYAsuntos(
            componente = componente,
            clavePerfil = clavePerfil,
            importacion = importacion,
            edificioSeleccionado = edificioSeleccionado,
            codigoDetalleCampus = codigoDetalleCampus,
            navegarAlAmpliar = navegarAlAmpliar,
            alLimpiarSeleccion = {
                edificioSeleccionado = null
                navegarAlAmpliar = false
            },
            alCambiarDetalleCampus = { codigoDetalleCampus = it },
        )
        grafoMemoria(controlador, componente.progresoMemoria, componente.repositorioMemoria)
    }
}

@Composable
private fun EfectosDeImportacion(
    importacion: ImportacionPendiente,
    componente: ComponenteApp,
    controlador: NavHostController,
    mensajes: SnackbarHostState,
) {
    LaunchedEffect(componente) {
        importacion.hayImportacion = componente.repositorioAcademico.hayImportacion()
    }
    LaunchedEffect(importacion.tabulado) {
        val ruta = controlador.currentDestination?.route
        if (importacion.tabulado != null && ruta != RutasExtra.VISTA_PREVIA_IMPORTACION) {
            controlador.navigate(RutasExtra.VISTA_PREVIA_IMPORTACION)
        }
    }
    MostrarErrorDeImportacion(importacion, mensajes)
}

@Composable
private fun MostrarErrorDeImportacion(
    importacion: ImportacionPendiente,
    mensajes: SnackbarHostState,
) {
    LaunchedEffect(importacion.error) {
        importacion.error?.let {
            mensajes.showSnackbar(it)
            importacion.error = null
        }
    }
}

@Composable
private fun FabDelTabulado(
    importacion: ImportacionPendiente,
    lector: LectorPdf,
    enVistaPrevia: Boolean,
) {
    val estadoFab = rememberEstadoFab()
    val contenido = LocalContext.current.applicationContext.contentResolver
    val selector =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            importacion.seleccionando = false
            if (uri != null) importacion.leer(contenido, uri, lector)
        }
    val faltaImportar = importacion.hayImportacion?.let(EstadoImportacion::debeMostrarFab) == true
    FabImportarDatos(
        visible = !enVistaPrevia && !importacion.leyendo && faltaImportar,
        contraido = estadoFab.contraido,
        onClick = alPulsar@{
            if (importacion.seleccionando || importacion.leyendo) return@alPulsar
            importacion.seleccionando = true
            try {
                selector.launch(arrayOf("application/pdf"))
            } catch (_: ActivityNotFoundException) {
                importacion.seleccionando = false
                importacion.error = "No hay un selector de documentos disponible."
            }
        },
    )
}

/** Barra inferior flotante compacta adaptada al tema claro/oscuro o a la paleta Atlas en Campus. */
@Composable
internal fun BarraInferior(
    controlador: NavHostController,
    rutasActuales: Set<String>,
    modifier: Modifier = Modifier,
    estiloAtlas: Boolean = false,
) {
    val esquema = MaterialTheme.colorScheme
    val fondoBarra = if (estiloAtlas) Color(0xF0202719) else esquema.surface.copy(alpha = 0.94f)
    val bordeBarra = if (estiloAtlas) Color(0x99B99A58) else esquema.outlineVariant
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(24.dp),
        color = fondoBarra,
        border = BorderStroke(1.dp, bordeBarra),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Destino.entries.forEach { destino ->
                val seleccionado = destino.ruta in rutasActuales
                val formaItem = RoundedCornerShape(18.dp)
                val modificadorFondo =
                    if (seleccionado) {
                        if (estiloAtlas) {
                            Modifier.background(Color(0xFFEAD5A5), formaItem)
                        } else {
                            Modifier.background(
                                Brush.verticalGradient(
                                    listOf(esquema.primary, esquema.primary.copy(alpha = 0.82f)),
                                ),
                                formaItem,
                            )
                        }
                    } else {
                        Modifier
                    }
                val colorContenido = when {
                    estiloAtlas && seleccionado -> Color(0xFF202719)
                    estiloAtlas -> Color(0xFFD5C49B)
                    seleccionado -> esquema.onPrimary
                    else -> esquema.onSurfaceVariant
                }
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .clip(formaItem)
                            .then(modificadorFondo)
                            .clickable {
                                if (destino != Destino.HISTORIA || destino.ruta !in rutasActuales) {
                                    controlador.navigate(destino.ruta) {
                                        popUpTo(controlador.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                            .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = destino.icono,
                        contentDescription = null,
                        tint = colorContenido,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = destino.etiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (seleccionado) FontWeight.SemiBold else FontWeight.Normal,
                        color = colorContenido,
                    )
                }
            }
        }
    }
}
