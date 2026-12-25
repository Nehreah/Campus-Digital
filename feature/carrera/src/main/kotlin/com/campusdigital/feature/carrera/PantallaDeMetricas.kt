package com.campusdigital.feature.carrera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.domain.academico.carrera.MetricasDelHistorial
import com.campusdigital.core.domain.academico.carrera.PromedioDelPeriodo
import com.campusdigital.core.domain.academico.carrera.resumirHistorial
import com.campusdigital.core.model.academico.MatriculaSemestre

private const val NOTA_MAXIMA = 5f

@Composable
internal fun PantallaDeMetricas(historial: List<MatriculaSemestre>) {
    val resumen = remember(historial) { resumirHistorial(historial) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { ResumenDeMetricas(resumen) }
        item {
            Column {
                TituloDeMetricas("Evolución por periodo")
                Text("Escala de 0 a 5", style = MaterialTheme.typography.bodyMedium)
            }
        }
        items(resumen.evolucion) { promedio -> BarraDelPeriodo(promedio) }
    }
}

@Composable
private fun ResumenDeMetricas(resumen: MetricasDelHistorial) {
    val acumulado = resumen.acumulado
    TarjetaCampus(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TituloDeMetricas("Resumen del historial")
            Text("Promedio acumulado: ${textoDelPromedio(acumulado.promedioPonderado)}")
            Text("Créditos matriculados: ${acumulado.creditosMatriculados}")
            Text("Créditos aprobados: ${acumulado.creditosAprobados}")
            Text("Créditos cancelados: ${acumulado.creditosCancelados}")
            Text("Estímulos recibidos: ${resumen.estimulos}")
            resumen.mejor?.let { Text("Mejor semestre: ${etiquetaDelPeriodo(it)} · ${textoDelPromedio(it.promedio)}") }
            resumen.peor?.let { Text("Peor semestre: ${etiquetaDelPeriodo(it)} · ${textoDelPromedio(it.promedio)}") }
        }
    }
}

@Composable
private fun BarraDelPeriodo(periodo: PromedioDelPeriodo) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiquetaDelPeriodo(periodo), style = MaterialTheme.typography.titleSmall)
        Text(textoDelPromedio(periodo.promedio), style = MaterialTheme.typography.bodyMedium)
        periodo.promedio?.let { nota ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(nota.toFloat() / NOTA_MAXIMA)
                        .height(8.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun TituloDeMetricas(titulo: String) {
    Text(titulo, modifier = Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
}

private fun etiquetaDelPeriodo(periodo: PromedioDelPeriodo): String =
    "${periodo.matricula.periodo.clave} · ${periodo.matricula.programa.nombre}"

private fun textoDelPromedio(promedio: Double?): String = promedio?.let { formatearNota(it, 2) } ?: "Sin calificar"
