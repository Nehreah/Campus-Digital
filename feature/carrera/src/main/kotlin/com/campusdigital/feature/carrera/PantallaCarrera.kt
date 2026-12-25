package com.campusdigital.feature.carrera

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
        EncabezadoSeccion(
            titulo = "Carrera",
            subtitulo = "Historial académico",
            accion = {
                BotonCampus(
                    texto = "Tareas",
                    onClick = alAbrirTareas,
                    tipo = TipoBoton.SECUNDARIO,
                    icono = IconosCampus.Assignment,
                )
            },
        )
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
    SecondaryTabRow(selectedTabIndex = pestana) {
        Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Pensum") })
        Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Horario") })
        Tab(selected = pestana == 2, onClick = { pestana = 2 }, text = { Text("Métricas") })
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
