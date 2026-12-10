package com.campusdigital.feature.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.academico.AdvertenciaDeImportacion
import com.campusdigital.core.domain.academico.ClaveDeAsignatura
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.tabulado.ResumenDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico

/**
 * Vista previa editable del tabulado (plan 4.8).
 *
 * La tabla ya analizada llega como [tabla]; la pantalla no conoce el PDF ni el
 * lector. Al guardar, el ViewModel usa el repositorio académico con la fusión
 * idempotente de la fase 4.7.
 */
@Composable
fun PantallaVistaPrevia(
    repositorio: RepositorioAcademico,
    programa: ProgramaAcademico,
    tabla: TablaDeTabulado,
    alImportar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modelo: ViewModelVistaPrevia =
        viewModel(key = "vista-previa") { ViewModelVistaPrevia(repositorio) }
    val estado by modelo.estado.collectAsStateWithLifecycle()

    LaunchedEffect(tabla) { modelo.cargar(tabla) }
    LaunchedEffect(modelo) {
        modelo.eventos.collect { alImportar() }
    }

    ContenidoVistaPrevia(
        estado = estado,
        alCambiarNombre = modelo::cambiarNombre,
        alCambiarCreditos = modelo::cambiarCreditos,
        alCambiarNota = modelo::cambiarNota,
        alGuardar = { modelo.guardar(programa) },
        modifier = modifier,
    )
}

/** Contenido sin estado, reutilizable en vistas previas y pruebas de interfaz. */
@Composable
fun ContenidoVistaPrevia(
    estado: EstadoVistaPrevia,
    alCambiarNombre: (ClaveDeAsignatura, String) -> Unit,
    alCambiarCreditos: (ClaveDeAsignatura, String) -> Unit,
    alCambiarNota: (ClaveDeAsignatura, String) -> Unit,
    alGuardar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "Revisa lo importado",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text =
                    "Puedes corregir el nombre, los créditos y la nota. " +
                        "Las advertencias no impiden guardar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (estado.advertencias.isNotEmpty()) {
            item { TarjetaDeAdvertencias(estado.advertencias) }
        }

        estado.periodos.forEach { periodo ->
            item(key = "periodo-${periodo.periodo.clave}") {
                EncabezadoDePeriodo(periodo)
            }
            items(
                items = periodo.filas,
                key = { fila -> "fila-${fila.clave}" },
            ) { fila ->
                TarjetaDeAsignatura(
                    fila = fila,
                    alCambiarNombre = { texto -> alCambiarNombre(fila.clave, texto) },
                    alCambiarCreditos = { texto -> alCambiarCreditos(fila.clave, texto) },
                    alCambiarNota = { texto -> alCambiarNota(fila.clave, texto) },
                )
            }
        }

        estado.errorGeneral?.let { error ->
            item {
                Text(
                    text = error.mensaje,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        item {
            BotonCampus(
                texto = if (estado.guardado) "Importado" else "Guardar importación",
                onClick = alGuardar,
                modifier = Modifier.fillMaxWidth(),
                habilitado = estado.puedeGuardar,
                cargando = estado.guardando,
            )
        }
    }
}

@Composable
private fun TarjetaDeAdvertencias(advertencias: List<AdvertenciaDeImportacion>) {
    Card(
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Revisa estos avisos",
                style = MaterialTheme.typography.titleMedium,
            )
            advertencias.forEach { advertencia ->
                Text(
                    text = "• ${advertencia.mensaje}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun EncabezadoDePeriodo(periodo: PeriodoEditable) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = periodo.periodo.descripcion,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text =
                "${periodo.filas.size} asignaturas · " +
                    "${periodo.resumen.creditosMatriculados} créditos matriculados",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TarjetaDeAsignatura(
    fila: FilaEditable,
    alCambiarNombre: (String) -> Unit,
    alCambiarCreditos: (String) -> Unit,
    alCambiarNota: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${fila.asignatura.codigo} · grupo ${fila.asignatura.grupo}",
                    style = MaterialTheme.typography.labelMedium,
                )
                if (fila.cancelada) {
                    Text(
                        text = "Cancelada",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            OutlinedTextField(
                value = fila.asignatura.nombre,
                onValueChange = alCambiarNombre,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(text = "Asignatura") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fila.creditosTexto,
                    onValueChange = alCambiarCreditos,
                    modifier = Modifier.weight(1f),
                    label = { Text(text = "Créditos") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                OutlinedTextField(
                    value = fila.notaTexto,
                    onValueChange = alCambiarNota,
                    modifier = Modifier.weight(1f),
                    label = { Text(text = "Nota") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        }
    }
}

@Suppress("UnusedPrivateMember") // La usa la vista previa de Android Studio.
@Preview(showBackground = true)
@Composable
private fun VistaPreviaImportacion() {
    val periodo = periodoDeEjemplo()
    val asignatura =
        AsignaturaCursada(
            periodo = periodo,
            codigo = "750001",
            grupo = "01",
            nombre = "PROGRAMACIÓN I",
            creditos = 4,
            nota = 4.5,
        )
    TemaCampusDigital {
        ContenidoVistaPrevia(
            estado =
                EstadoVistaPrevia(
                    periodos =
                        listOf(
                            PeriodoEditable(
                                periodo = periodo,
                                filas = listOf(FilaEditable(asignatura)),
                                resumen = ResumenDePeriodo(creditosMatriculados = 4),
                            ),
                        ),
                    advertencias = listOf(AdvertenciaDeImportacion("nota_invalida", "Nota de ejemplo fuera de rango.")),
                ),
            alCambiarNombre = { _, _ -> },
            alCambiarCreditos = { _, _ -> },
            alCambiarNota = { _, _ -> },
            alGuardar = {},
        )
    }
}

private fun periodoDeEjemplo(): PeriodoAcademico =
    PeriodoAcademico(
        anioInicio = 2025,
        mesInicio = MesAcademico.AGOSTO,
        anioFin = 2025,
        mesFin = MesAcademico.DICIEMBRE,
    )
