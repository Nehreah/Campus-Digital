package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.carrera.PantallaCarrera
import com.campusdigital.feature.tasks.PantallaAsignatura
import com.campusdigital.feature.tasks.PantallaTarea
import com.campusdigital.feature.tasks.PantallaTareas
import com.campusdigital.notificaciones.reprogramarRecordatorio
import com.campusdigital.notificaciones.solicitarPermisoDeRecordatorios

/** Subgrafo de Carrera, Horario, Asignaturas y Tareas. */
internal fun NavGraphBuilder.grafoCarreraYTareas(
    componente: ComponenteApp,
    importacion: ImportacionPendiente,
    controlador: NavHostController,
    recargaTareas: Int,
    iniciarEnHorario: Boolean,
    alConsumirHorarioInicial: () -> Unit,
    alRecargarTareas: () -> Unit,
    alIrAlEdificio: (String) -> Unit,
) {
    composable(Destino.CARRERA.ruta) {
        val banderas = recordarBanderasPilotoTema()
        TemaCampusDigital(temaAlternativo = banderas.carreraYHorario) {
            RutaDeCarrera(componente, importacion, controlador, iniciarEnHorario, alConsumirHorarioInicial, alIrAlEdificio)
        }
    }
    composable(RutasExtra.TAREAS) { RutaDeTareas(componente, controlador) }
    composable(RutasExtra.ARCHIVO_TAREAS) { RutaDeArchivo(componente) { controlador.popBackStack() } }
    composable("${RutasExtra.ASIGNATURA_TAREAS}/{periodo}/{programa}/{codigo}/{grupo}") { entrada ->
        RutaDeAsignatura(
            componente = componente,
            controlador = controlador,
            claves = clavesDe(entrada),
            recarga = recargaTareas,
            alIrAlEdificio = alIrAlEdificio,
        )
    }
    rutasDeTarea(componente, controlador) {
        controlador.popBackStack()
        alRecargarTareas()
    }
}

@Composable
private fun RutaDeCarrera(
    componente: ComponenteApp,
    importacion: ImportacionPendiente,
    controlador: NavHostController,
    iniciarEnHorario: Boolean,
    alConsumirHorarioInicial: () -> Unit,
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
        iniciarEnHorario = iniciarEnHorario,
        alConsumirHorarioInicial = alConsumirHorarioInicial,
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
private fun ResolverAsignatura(
    componente: ComponenteApp,
    controlador: NavHostController,
    claves: ClavesDeAsignatura,
    recarga: Int = 0,
    mensajeCarga: String,
    tituloError: String,
    contenido: @Composable (MatriculaSemestre, AsignaturaCursada) -> Unit,
) {
    var historial by remember(componente) {
        mutableStateOf<Resultado<List<MatriculaSemestre>>?>(null)
    }
    LaunchedEffect(componente, recarga) {
        historial = componente.repositorioAcademico.historial()
    }
    when (val estado = historial) {
        null -> PantallaDeCarga(Modifier, mensajeCarga)
        is Resultado.Fallo ->
            EstadoVacio(
                titulo = tituloError,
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
                contenido(matricula, asignatura)
            }
        }
    }
}

@Composable
private fun RutaDeAsignatura(
    componente: ComponenteApp,
    controlador: NavHostController,
    claves: ClavesDeAsignatura,
    recarga: Int,
    alIrAlEdificio: (String) -> Unit,
) {
    ResolverAsignatura(
        componente = componente,
        controlador = controlador,
        claves = claves,
        recarga = recarga,
        mensajeCarga = "Abriendo la asignatura",
        tituloError = "No se pudo abrir la asignatura",
    ) { matricula, asignatura ->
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
    ResolverAsignatura(
        componente = componente,
        controlador = controlador,
        claves = claves,
        mensajeCarga = "Abriendo la tarea",
        tituloError = "No se pudo abrir la tarea",
    ) { matricula, asignatura ->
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
