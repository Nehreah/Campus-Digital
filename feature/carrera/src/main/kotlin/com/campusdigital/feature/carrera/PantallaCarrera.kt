package com.campusdigital.feature.carrera

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
) {
    var mostrarMetricas by rememberSaveable { mutableStateOf(false) }
    val estadoDeSecciones = rememberSaveableStateHolder()
    SecondaryTabRow(selectedTabIndex = if (mostrarMetricas) 1 else 0) {
        Tab(selected = !mostrarMetricas, onClick = { mostrarMetricas = false }, text = { Text("Pensum") })
        Tab(selected = mostrarMetricas, onClick = { mostrarMetricas = true }, text = { Text("Métricas") })
    }
    estadoDeSecciones.SaveableStateProvider(mostrarMetricas) {
        if (mostrarMetricas) {
            PantallaDeMetricas(historial)
        } else {
            CarruselDePensum(historial, cargarHorario, repositorioHorarioManual, alIrAlEdificio, actualizarHorario, descripcionHorario)
        }
    }
}
