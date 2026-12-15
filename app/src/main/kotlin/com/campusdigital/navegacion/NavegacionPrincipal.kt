package com.campusdigital.navegacion

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.campusdigital.core.designsystem.componentes.rememberEstadoFab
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
                modifier = modifier,
            )
    }
}

/** Espera breve mientras se consulta el perfil local. */
@Composable
private fun PantallaDeCarga(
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = mensajes) },
        floatingActionButton = { FabDelTabulado(importacion, componente.lectorPdf, ocultarFab) },
        bottomBar = { if (!enVistaPrevia) BarraInferior(controlador = controlador, rutasActuales = entradaActual?.destination?.hierarchy?.mapNotNull { it.route }?.toSet().orEmpty()) },
    ) { relleno ->
        Box(modifier = Modifier.padding(relleno)) {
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
                    modifier = Modifier.weight(1f),
                )
            }
            if (importacion.leyendo) {
                PantallaDeCarga(descripcion = "Leyendo el tabulado")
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
    modifier: Modifier = Modifier,
) {
    val ambitoCorrutinas = rememberCoroutineScope()
    var edificioSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var codigoDetalleCampus by rememberSaveable { mutableStateOf<String?>(null) }
    var recargaTareas by remember { mutableIntStateOf(0) }
    val abrirEdificio: (String) -> Unit = { edificio ->
        edificioSeleccionado = edificio
        codigoDetalleCampus = null
        controlador.navigate(Destino.CAMPUS.ruta) { launchSingleTop = true }
    }

    NavHost(
        navController = controlador,
        startDestination = Destino.PERFIL.ruta,
        modifier = modifier,
    ) {
        composable(Destino.PERFIL.ruta) {
            RutaDePerfil(componente, perfil, controlador, alActualizarPerfil, alAbrirRespaldo)
        }
        composable(RutasExtra.COMPARTIR_BLUETOOTH) {
            RutaDeBluetooth(componente, perfil) { controlador.popBackStack() }
        }
        composable(Destino.CARRERA.ruta) {
            RutaDeCarrera(componente, importacion, controlador, abrirEdificio)
        }
        composable(Destino.CAMPUS.ruta) {
            val contexto = LocalContext.current.applicationContext
            val lector = remember(contexto) { LectorDeCampusSqlite(contexto) }
            val cargar: suspend () -> List<EdificioCampus> = remember(lector) { suspend { lector.buscar() } }
            val cargarFotos: suspend (String) -> List<FotoCampus> = remember(lector) { { codigo -> lector.fotografiasPorCodigo(codigo) } }
            val buscar: suspend (String, com.campusdigital.feature.campus.FiltrosCampus) -> List<EdificioCampus> =
                remember(lector) { { texto, filtros ->
                    lector.buscar(consulta = texto, zona = filtros.zona, categoria = filtros.categoria,
                        estado = if (filtros.soloProyectados) com.campusdigital.core.model.campus.EstadoEdificio.PROYECTADO else null,
                        ocultarProyectados = filtros.ocultarProyectados)
                } }
            BackHandler(enabled = codigoDetalleCampus != null) { codigoDetalleCampus = null }
            PantallaCampus(
                cargarCatalogo = cargar,
                edificioSeleccionado = edificioSeleccionado,
                alLimpiarSeleccion = { edificioSeleccionado = null },
                codigoDetalle = codigoDetalleCampus,
                alAbrirDetalle = { codigoDetalleCampus = it },
                alCerrarDetalle = { codigoDetalleCampus = null },
                cargarFotos = cargarFotos,
                buscarCatalogo = buscar,
            )
        }
        composable(RutasExtra.TAREAS) { RutaDeTareas(componente, controlador) }
        composable(RutasExtra.ARCHIVO_TAREAS) { RutaDeArchivo(componente) { controlador.popBackStack() } }
        composable("${RutasExtra.ASIGNATURA_TAREAS}/{periodo}/{programa}/{codigo}/{grupo}") { entrada ->
            RutaDeAsignatura(
                componente = componente,
                controlador = controlador,
                claves = clavesDe(entrada),
                recarga = recargaTareas,
                alIrAlEdificio = abrirEdificio,
            )
        }
        rutasDeTarea(componente, controlador) {
            controlador.popBackStack()
            recargaTareas++
        }
        composable(Destino.ASUNTOS.ruta) {
            var idSeccion by rememberSaveable { mutableStateOf(SeccionAsuntos.INICIO.id) }
            val seccion = SeccionAsuntos.desdeId(idSeccion)
            val padre = seccion.padre
            BackHandler(enabled = padre != null) { padre?.let { idSeccion = it.id } }
            PantallaAsuntos(seccion = seccion, alAbrir = { idSeccion = it.id }, avisos = recordarAvisosDeModeracion(), objetos = componente.accesoObjetos)
        }
        grafoMemoria(controlador, componente.progresoMemoria)
        composable(RutasExtra.VISTA_PREVIA_IMPORTACION) {
            RutaDeVistaPrevia(
                importacion = importacion,
                componente = componente,
                controlador = controlador,
                ambito = ambitoCorrutinas,
                mensajes = mensajes,
                alActualizarPerfil = alActualizarPerfil,
            )
        }
    }
}

@Composable
private fun RutaDePerfil(
    componente: ComponenteApp,
    perfil: Perfil,
    controlador: NavHostController,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
) {
    PantallaPerfil(
        repositorio = componente.repositorioDePerfil,
        perfilInicial = perfil,
        alGuardar = alActualizarPerfil,
        alAbrirBluetooth = {
            controlador.navigate(RutasExtra.COMPARTIR_BLUETOOTH) { launchSingleTop = true }
        },
        moduloNoticias = {
            androidx.compose.material3.TextButton(onClick = alAbrirRespaldo) { Text("Copias de seguridad") }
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

@Composable
private fun RutaDeCarrera(
    componente: ComponenteApp,
    importacion: ImportacionPendiente,
    controlador: NavHostController,
    alIrAlEdificio: (String) -> Unit,
) {
    PantallaCarrera(
        cargarHistorial = componente.repositorioAcademico::historial,
        hayImportacion = importacion.hayImportacion,
        cargarHorario = componente::cargarHorarioConRespaldo,
        repositorioHorarioManual = componente.repositorioDeHorarioManual,
        actualizarHorario = if (componente.sincronizadorHorario.actualizacionDisponible) componente::actualizarHorario else null,
        descripcionHorario = componente::descripcionHorario,
        alIrAlEdificio = alIrAlEdificio,
        alAbrirTareas = { controlador.navigate(RutasExtra.TAREAS) { launchSingleTop = true } },
    )
}

@Composable
private fun RutaDeTareas(
    componente: ComponenteApp,
    controlador: NavHostController,
) {
    PantallaTareas(
        cargarHistorial = componente.repositorioAcademico::historial,
        cargarTareas = componente.repositorioDeTareas::porSemestre,
        cargarHorario = componente::cargarHorarioConRespaldo,
        reloj = componente.reloj,
        alAbrirAsignatura = { matricula, asignatura ->
            controlador.navigate(
                RutasExtra.asignaturaTareas(
                    periodo = matricula.periodo.clave,
                    programa = matricula.programa.codigo,
                    codigo = asignatura.codigo,
                    grupo = asignatura.grupo,
                ),
            ) { launchSingleTop = true }
        },
        alVolver = { controlador.popBackStack() },
        alAbrirArchivo = { controlador.navigate(RutasExtra.ARCHIVO_TAREAS) { launchSingleTop = true } },
    )
}

/** Claves que identifican una asignatura dentro de la matrícula. */
private data class ClavesDeAsignatura(
    val periodo: String,
    val programa: String,
    val codigo: String,
    val grupo: String,
)

private fun clavesDe(entrada: NavBackStackEntry): ClavesDeAsignatura =
    ClavesDeAsignatura(
        periodo = entrada.arguments?.getString("periodo").orEmpty(),
        programa = entrada.arguments?.getString("programa").orEmpty(),
        codigo = entrada.arguments?.getString("codigo").orEmpty(),
        grupo = entrada.arguments?.getString("grupo").orEmpty(),
    )

private fun ClavesDeAsignatura.rutaDeNuevaTarea(): String = RutasExtra.nuevaTarea(periodo, programa, codigo, grupo)

private fun ClavesDeAsignatura.rutaDeEdicion(id: String): String =
    RutasExtra.editarTarea(periodo, programa, codigo, grupo, id)

@Composable
private fun RutaDeAsignatura(
    componente: ComponenteApp,
    controlador: NavHostController,
    claves: ClavesDeAsignatura,
    recarga: Int,
    alIrAlEdificio: (String) -> Unit,
) {
    var historial by remember(componente) {
        mutableStateOf<Resultado<List<MatriculaSemestre>>?>(null)
    }
    LaunchedEffect(componente, recarga) {
        historial = componente.repositorioAcademico.historial()
    }

    when (val estado = historial) {
        null -> PantallaDeCarga(Modifier, "Abriendo la asignatura")
        is Resultado.Fallo ->
            EstadoVacio(
                titulo = "No se pudo abrir la asignatura",
                mensaje = estado.error.mensaje,
                textoAccion = "Volver",
                onAccion = { controlador.popBackStack() },
            )
        is Resultado.Exito -> {
            val matricula =
                estado.valor.firstOrNull {
                    it.periodo.clave == claves.periodo && it.programa.codigo == claves.programa
                }
            val asignatura =
                matricula?.asignaturas?.firstOrNull {
                    it.codigo == claves.codigo && it.grupo == claves.grupo
                }
            if (matricula == null || asignatura == null) {
                EstadoVacio(
                    titulo = "Asignatura no encontrada",
                    mensaje = "La asignatura ya no está en la matrícula de ${claves.periodo}.",
                    textoAccion = "Volver",
                    onAccion = { controlador.popBackStack() },
                )
            } else {
                PantallaAsignatura(
                    matricula = matricula,
                    asignatura = asignatura,
                    cargarTareas = componente.repositorioDeTareas::porAsignatura,
                    cargarHorario = componente::cargarHorarioConRespaldo,
                    reloj = componente.reloj,
                    alIrAlEdificio = alIrAlEdificio,
                    alCrearTarea = {
                        controlador.navigate(claves.rutaDeNuevaTarea()) { launchSingleTop = true }
                    },
                    alAbrirTarea = { tarea ->
                        controlador.navigate(claves.rutaDeEdicion(tarea.id)) {
                            launchSingleTop = true
                        }
                    },
                    alVolver = { controlador.popBackStack() },
                )
            }
        }
    }
}

/**
 * Rutas de alta y edición de tareas (fase 6.11).
 *
 * Ambas comparten el mismo cuerpo: cargan la matrícula y la asignatura de la
 * ruta y, al guardar, avisan al llamador para que la asignatura refresque su
 * lista antes de volver.
 */
private fun NavGraphBuilder.rutasDeTarea(
    componente: ComponenteApp,
    controlador: NavHostController,
    alGuardar: () -> Unit,
) {
    composable("${RutasExtra.NUEVA_TAREA}/{periodo}/{programa}/{codigo}/{grupo}") { entrada ->
        RutaDeTarea(
            componente = componente,
            controlador = controlador,
            claves = clavesDe(entrada),
            idTarea = null,
            alGuardar = alGuardar,
        )
    }
    composable("${RutasExtra.EDITAR_TAREA}/{periodo}/{programa}/{codigo}/{grupo}/{id}") { entrada ->
        RutaDeTarea(
            componente = componente,
            controlador = controlador,
            claves = clavesDe(entrada),
            idTarea = entrada.arguments?.getString("id").orEmpty(),
            alGuardar = alGuardar,
        )
    }
}

@Composable
private fun RutaDeTarea(
    componente: ComponenteApp,
    controlador: NavHostController,
    claves: ClavesDeAsignatura,
    idTarea: String?,
    alGuardar: () -> Unit,
) {
    var historial by remember(componente) {
        mutableStateOf<Resultado<List<MatriculaSemestre>>?>(null)
    }
    LaunchedEffect(componente) {
        historial = componente.repositorioAcademico.historial()
    }

    when (val estado = historial) {
        null -> PantallaDeCarga(Modifier, "Abriendo la tarea")
        is Resultado.Fallo ->
            EstadoVacio(
                titulo = "No se pudo abrir la tarea",
                mensaje = estado.error.mensaje,
                textoAccion = "Volver",
                onAccion = { controlador.popBackStack() },
            )
        is Resultado.Exito -> {
            val matricula =
                estado.valor.firstOrNull {
                    it.periodo.clave == claves.periodo && it.programa.codigo == claves.programa
                }
            val asignatura =
                matricula?.asignaturas?.firstOrNull {
                    it.codigo == claves.codigo && it.grupo == claves.grupo
                }
            if (matricula == null || asignatura == null) {
                EstadoVacio(
                    titulo = "Asignatura no encontrada",
                    mensaje = "La asignatura ya no está en la matrícula de ${claves.periodo}.",
                    textoAccion = "Volver",
                    onAccion = { controlador.popBackStack() },
                )
            } else {
                ContenidoDeLaRutaDeTarea(
                    componente = componente,
                    controlador = controlador,
                    matricula = matricula,
                    asignatura = asignatura,
                    idTarea = idTarea,
                    alGuardar = alGuardar,
                )
            }
        }
    }
}

@Composable
private fun ContenidoDeLaRutaDeTarea(
    componente: ComponenteApp,
    controlador: NavHostController,
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    idTarea: String?,
    alGuardar: () -> Unit,
) {
    val pedirPermiso = solicitarPermisoDeRecordatorios()
    var tarea by remember(idTarea) { mutableStateOf<Tarea?>(null) }
    var cargando by remember(idTarea) { mutableStateOf(idTarea != null) }
    var error by remember(idTarea) { mutableStateOf<String?>(null) }
    val archivos = recordarAccesoAAnexos(componente)
    LaunchedEffect(idTarea) {
        if (idTarea != null) {
            when (
                val resultado =
                    componente.repositorioDeTareas.porAsignatura(
                        matricula.periodo,
                        matricula.programa.codigo,
                        asignatura.codigo,
                        asignatura.grupo,
                    )
            ) {
                is Resultado.Exito -> {
                    tarea = resultado.valor.firstOrNull { it.id == idTarea }
                    if (tarea == null) error = "La tarea ya no está en la asignatura."
                }
                is Resultado.Fallo -> error = resultado.error.mensaje
            }
            cargando = false
        }
    }

    when {
        cargando -> PantallaDeCarga(Modifier, "Abriendo la tarea")
        error != null ->
            EstadoVacio(
                titulo = "No se pudo abrir la tarea",
                mensaje = requireNotNull(error),
                textoAccion = "Volver",
                onAccion = { controlador.popBackStack() },
            )
        else ->
            PantallaTarea(
                matricula = matricula,
                asignatura = asignatura,
                tareaInicial = tarea,
                ahora = componente.reloj.ahora(),
                guardar = { nueva ->
                    val resultado = componente.repositorioDeTareas.guardar(nueva, matricula.programa.codigo)
                    if (resultado is Resultado.Exito && componente.reprogramarRecordatorio(nueva.id)) {
                        pedirPermiso()
                    }
                    resultado
                },
                archivos = archivos,
                alVolver = alGuardar,
            )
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

/** Barra inferior de cinco destinos; conserva el estado de cada pestaña. */
@Composable
internal fun BarraInferior(
    controlador: NavHostController,
    rutasActuales: Set<String>,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        Destino.entries.forEach { destino ->
            NavigationBarItem(
                selected = destino.ruta in rutasActuales,
                onClick = {
                    if (destino != Destino.HISTORIA || destino.ruta !in rutasActuales) controlador.navigate(destino.ruta) {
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
