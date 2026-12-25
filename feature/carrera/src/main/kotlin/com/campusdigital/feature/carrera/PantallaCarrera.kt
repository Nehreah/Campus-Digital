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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.academico.BloqueHorario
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                ),
                            ),
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = IconosCampus.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Carrera",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Historial académico",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                onClick = alAbrirTareas,
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = IconosCampus.Assignment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tareas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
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

@Composable
private fun SeccionesDeCarrera(
    historial: List<MatriculaSemestre>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)?,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)?,
    iniciarEnHorario: Boolean,
    alConsumirHorarioInicial: () -> Unit,
) {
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
    val estadoDeSecciones = rememberSaveableStateHolder()
    val pestanas = listOf("Pensum", "Horario", "Métricas")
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
                            .padding(top = 12.dp),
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
                    Spacer(modifier = Modifier.height(10.dp))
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
    estadoDeSecciones.SaveableStateProvider(pestana) {
        when (pestana) {
            1 -> {
                val matricula = historial[indiceSeguro]
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PaddingValues(16.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(matricula.periodo.descripcion, style = MaterialTheme.typography.titleLarge)
                    ModuloDeHorario(
                        matricula = matricula,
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
                alCambiarPagina = { periodoIndice = it },
            )
        }
    }
}
