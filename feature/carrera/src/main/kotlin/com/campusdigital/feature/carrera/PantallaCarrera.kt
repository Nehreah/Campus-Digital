package com.campusdigital.feature.carrera

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.TarjetaCristalVioleta
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.domain.academico.carrera.calcularMetricas
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import com.campusdigital.feature.horario.HorarioNoDisponible
import com.campusdigital.feature.horario.ModuloDeHorario

@Composable
fun PantallaCarrera(
    cargarHistorial: suspend () -> Resultado<List<MatriculaSemestre>>,
    hayImportacion: Boolean?,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    alAbrirTareas: () -> Unit,
    modifier: Modifier = Modifier,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)? = null,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)? = null,
    iniciarEnHorario: Boolean = false,
    alConsumirHorarioInicial: () -> Unit = {},
) {
    var intento by remember { mutableIntStateOf(0) }
    var historial by remember(cargarHistorial, hayImportacion, intento) {
        mutableStateOf<Resultado<List<MatriculaSemestre>>?>(null)
    }
    LaunchedEffect(cargarHistorial, hayImportacion, intento) {
        historial = cargarHistorial()
    }

    Column(modifier = modifier.fillMaxSize()) {
        when (val resultado = historial) {
            null ->
                CircularProgressIndicator(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .semantics { contentDescription = "Cargando el historial" },
                )
            is Resultado.Fallo ->
                EstadoVacio(
                    titulo = "Historial no disponible",
                    mensaje = resultado.error.mensaje,
                    textoAccion = "Reintentar",
                    onAccion = { intento++ },
                )
            is Resultado.Exito -> {
                if (resultado.valor.isEmpty()) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        EstadoVacio(
                            titulo = "Sin historial todavía",
                            mensaje = "Importa el tabulado del SIRA para consultar tus semestres.",
                        )
                        HorarioNoDisponible()
                    }
                } else {
                    SeccionesDeCarrera(
                        historial = resultado.valor,
                        cargarHorario = cargarHorario,
                        repositorioHorarioManual = repositorioHorarioManual,
                        alIrAlEdificio = alIrAlEdificio,
                        alAbrirTareas = alAbrirTareas,
                        actualizarHorario = actualizarHorario,
                        descripcionHorario = descripcionHorario,
                        iniciarEnHorario = iniciarEnHorario,
                        alConsumirHorarioInicial = alConsumirHorarioInicial,
                    )
                }
            }
        }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SeccionesDeCarrera(
    historial: List<MatriculaSemestre>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    alAbrirTareas: () -> Unit,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)?,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)?,
    iniciarEnHorario: Boolean,
    alConsumirHorarioInicial: () -> Unit,
) {
    val contexto = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val prefs = remember(contexto) { contexto.getSharedPreferences("carrera_preferencias", android.content.Context.MODE_PRIVATE) }
    var mostrarCanceladas by rememberSaveable { mutableStateOf(prefs.getBoolean("mostrar_canceladas", false)) }
    var mostrarCreditos by rememberSaveable { mutableStateOf(prefs.getBoolean("mostrar_creditos", true)) }
    var resaltarSinCalificar by rememberSaveable { mutableStateOf(prefs.getBoolean("resaltar_sin_calificar", true)) }
    var mostrarConfig by remember { mutableStateOf(false) }

    var pestana by rememberSaveable { mutableIntStateOf(if (iniciarEnHorario) 1 else 0) }
    var periodoIndice by rememberSaveable { mutableIntStateOf(historial.lastIndex) }
    LaunchedEffect(iniciarEnHorario) {
        if (iniciarEnHorario) {
            pestana = 1
            periodoIndice = historial.lastIndex
            alConsumirHorarioInicial()
        }
    }
    val indiceSeguro = periodoIndice.coerceIn(0, historial.lastIndex)
    val matriculaActual = historial[indiceSeguro]
    val estadoDeSecciones = rememberSaveableStateHolder()
    val pestanas = listOf("Pensum", "Horario", "Métricas")

    Column(modifier = Modifier.fillMaxSize()) {
        HeroDeCarrera(
            matricula = matriculaActual,
            indice = indiceSeguro,
            total = historial.size,
            alAnterior = { if (indiceSeguro > 0) periodoIndice = indiceSeguro - 1 },
            alSiguiente = { if (indiceSeguro < historial.lastIndex) periodoIndice = indiceSeguro + 1 },
            alAbrirTareas = alAbrirTareas,
            alAbrirConfig = { mostrarConfig = true },
        )
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                pestanas.forEachIndexed { idx, titulo ->
                    val seleccionada = pestana == idx
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .clickable { pestana = idx }
                                .padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Normal,
                            color =
                                if (seleccionada) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(
                                        if (seleccionada) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    ),
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.weight(1f)) {
            estadoDeSecciones.SaveableStateProvider(pestana) {
                when (pestana) {
                    1 -> {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp)),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ModuloDeHorario(
                                matricula = matriculaActual,
                                cargarHorario = cargarHorario,
                                repositorioManual = repositorioHorarioManual,
                                alIrAlEdificio = alIrAlEdificio,
                                actualizarHorario = actualizarHorario,
                                descripcionHorario = descripcionHorario,
                            )
                        }
                    }
                    2 -> PantallaDeMetricas(historial)
                    else -> CarruselDePensum(
                        historial = historial,
                        cargarHorario = cargarHorario,
                        repositorioHorarioManual = repositorioHorarioManual,
                        alIrAlEdificio = alIrAlEdificio,
                        actualizarHorario = actualizarHorario,
                        descripcionHorario = descripcionHorario,
                        paginaInicial = indiceSeguro,
                        mostrarCanceladas = mostrarCanceladas,
                        mostrarCreditos = mostrarCreditos,
                        resaltarSinCalificar = resaltarSinCalificar,
                        alCambiarPagina = { periodoIndice = it },
                    )
                }
            }
        }
    }
    if (mostrarConfig) {
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { mostrarConfig = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Configuración de Carrera", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Mostrar asignaturas canceladas", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Incluye materias retiradas en la lista de cada semestre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = mostrarCanceladas,
                        onCheckedChange = {
                            mostrarCanceladas = it
                            prefs.edit().putBoolean("mostrar_canceladas", it).apply()
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Mostrar código, grupo y créditos", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Desactívalo para una vista más compacta.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = mostrarCreditos,
                        onCheckedChange = {
                            mostrarCreditos = it
                            prefs.edit().putBoolean("mostrar_creditos", it).apply()
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Resaltar sin calificar", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Distingue con color las materias pendientes de nota.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = resaltarSinCalificar,
                        onCheckedChange = {
                            resaltarSinCalificar = it
                            prefs.edit().putBoolean("resaltar_sin_calificar", it).apply()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroDeCarrera(
    matricula: MatriculaSemestre,
    indice: Int,
    total: Int,
    alAnterior: () -> Unit,
    alSiguiente: () -> Unit,
    alAbrirTareas: () -> Unit,
    alAbrirConfig: () -> Unit = {},
) {
    val asignaturas = matricula.asignaturas
    val metricas = remember(asignaturas) { calcularMetricas(asignaturas) }
    val cursadas = remember(asignaturas) { asignaturas.count { it.estado == EstadoAsignatura.CURSADA } }
    val promedio = metricas.promedioPonderado?.let { formatearNota(it, 2) } ?: "Sin calificar"
    TarjetaCristalVioleta(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        radio = 18.dp,
        destacada = true,
        paddingContenido = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = matricula.periodo.clave,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            if (total > 1) {
                IconButton(
                    onClick = alAnterior,
                    enabled = indice > 0,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = IconosCampus.KeyboardArrowLeft,
                        contentDescription = "Periodo anterior",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = alSiguiente,
                    enabled = indice < total - 1,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = IconosCampus.KeyboardArrowRight,
                        contentDescription = "Periodo siguiente",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(
                onClick = alAbrirConfig,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = IconosCampus.Settings,
                    contentDescription = "Configuración de Carrera",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Surface(
                onClick = alAbrirTareas,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = IconosCampus.Assignment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Tareas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = matricula.periodo.descripcion,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            DatoDelHeroe("Asignaturas", cursadas.toString(), Modifier.weight(1f))
            DatoDelHeroe("Créditos", metricas.creditosMatriculados.toString(), Modifier.weight(1f))
            DatoDelHeroe("Promedio", promedio, Modifier.weight(1.35f))
        }
        matricula.estimuloPuesto?.let { puesto ->
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Text(
                    "Estímulo académico · Puesto $puesto",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
        }
    }
}

@Composable
private fun DatoDelHeroe(
    etiqueta: String,
    valor: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
