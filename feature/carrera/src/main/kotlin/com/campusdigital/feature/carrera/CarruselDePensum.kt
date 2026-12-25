package com.campusdigital.feature.carrera

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.domain.academico.carrera.calcularMetricas
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import com.campusdigital.feature.horario.ModuloDeHorario
import java.text.NumberFormat
import kotlinx.coroutines.launch

@Composable
internal fun CarruselDePensum(
    historial: List<MatriculaSemestre>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)?,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)?,
    paginaInicial: Int = historial.lastIndex,
    alCambiarPagina: (Int) -> Unit = {},
) {
    val paginas = rememberPagerState(initialPage = paginaInicial.coerceIn(0, historial.lastIndex)) { historial.size }
    LaunchedEffect(paginas.currentPage) { alCambiarPagina(paginas.currentPage) }
    val ambito = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        if (historial.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { ambito.launch { paginas.animateScrollToPage(paginas.currentPage - 1) } },
                    enabled = paginas.canScrollBackward,
                ) {
                    Icon(IconosCampus.KeyboardArrowLeft, contentDescription = "Periodo anterior")
                }
                Text(
                    "Periodo ${paginas.currentPage + 1} de ${historial.size}",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                IconButton(
                    onClick = { ambito.launch { paginas.animateScrollToPage(paginas.currentPage + 1) } },
                    enabled = paginas.canScrollForward,
                ) {
                    Icon(IconosCampus.KeyboardArrowRight, contentDescription = "Periodo siguiente")
                }
            }
        }
        HorizontalPager(
            state = paginas,
            modifier = Modifier.weight(1f),
            key = { indice -> historial[indice].let { "${it.periodo.clave}:${it.programa.codigo}" } },
        ) { indice ->
            PaginaDelPeriodo(historial[indice], cargarHorario, repositorioHorarioManual, alIrAlEdificio, actualizarHorario, descripcionHorario)
        }
    }
}

@Composable
private fun PaginaDelPeriodo(
    matricula: MatriculaSemestre,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)?,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { EncabezadoDelPeriodo(matricula) }
        items(matricula.asignaturas, key = { "${it.codigo}:${it.grupo}" }) { asignatura ->
            TarjetaDeAsignatura(asignatura)
        }
        item { ModuloDeHorario(matricula, cargarHorario, repositorioHorarioManual, alIrAlEdificio, actualizarHorario = actualizarHorario, descripcionHorario = descripcionHorario) }
    }
}

@Composable
private fun EncabezadoDelPeriodo(matricula: MatriculaSemestre) {
    val asignaturas = matricula.asignaturas
    val metricas = remember(asignaturas) { calcularMetricas(asignaturas) }
    val matriculadas = remember(asignaturas) { asignaturas.count { it.estado == EstadoAsignatura.CURSADA } }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            matricula.periodo.descripcion,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(matricula.programa.nombre)
        Text("Asignaturas matriculadas: $matriculadas · Créditos: ${metricas.creditosMatriculados}")
        Text("Promedio semestral: ${metricas.promedioPonderado?.let { formatearNota(it, 2) } ?: "Sin calificar"}")
        matricula.estimuloPuesto?.let { puesto ->
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(
                    "Estímulo académico · Puesto $puesto",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun TarjetaDeAsignatura(asignatura: AsignaturaCursada) {
    val estado =
        if (asignatura.estado == EstadoAsignatura.CANCELADA) {
            "Cancelada"
        } else {
            asignatura.nota?.let { "Nota: ${formatearNota(it)}" } ?: "Sin calificar"
        }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(asignatura.nombre, style = MaterialTheme.typography.titleMedium)
            Text("${asignatura.codigo} · Grupo ${asignatura.grupo} · Créditos: ${asignatura.creditos}")
            Text(estado, style = MaterialTheme.typography.labelLarge)
        }
    }
}

internal fun formatearNota(
    valor: Double,
    decimales: Int = 0,
): String {
    val formato = NumberFormat.getNumberInstance()
    formato.minimumFractionDigits = decimales
    return formato.format(valor)
}
