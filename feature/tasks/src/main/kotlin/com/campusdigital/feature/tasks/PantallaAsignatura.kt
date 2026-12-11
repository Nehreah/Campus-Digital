package com.campusdigital.feature.tasks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.academico.horario.EmparejadorDeHorario
import com.campusdigital.core.domain.academico.horario.ProximaClase
import com.campusdigital.core.domain.academico.tareas.ResumenDeTareas
import com.campusdigital.core.domain.academico.tareas.TareasDelSemestre
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.tiempo.MomentoLocal

/**
 * Pantalla de una asignatura dentro de Tareas (plan 6.10).
 *
 * Muestra la información de la matrícula, sus bloques de horario con el atajo
 * «Ir al edificio» y las tareas agrupadas en activas y entregadas. Una
 * asignatura sin bloques en la fuente y una práctica de día completo tienen
 * mensajes propios para que no parezcan errores.
 */
@Suppress("LongParameterList") // Una pantalla de detalle agrupa datos y callbacks del mismo nivel.
@Composable
fun PantallaAsignatura(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    cargarTareas: suspend (PeriodoAcademico, String, String, String) -> Resultado<List<Tarea>>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    reloj: Reloj,
    alIrAlEdificio: (String) -> Unit,
    alCrearTarea: () -> Unit,
    alAbrirTarea: (Tarea) -> Unit,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var intento by remember(asignatura.codigo, asignatura.grupo) { mutableIntStateOf(0) }
    var tareas by remember(asignatura, intento) {
        mutableStateOf<Resultado<List<Tarea>>?>(null)
    }
    var horario by remember(asignatura, intento) {
        mutableStateOf<Resultado<List<BloqueHorario>>?>(null)
    }
    val ahora = remember(reloj, intento) { reloj.ahora() }

    LaunchedEffect(asignatura, intento) {
        tareas =
            cargarTareas(matricula.periodo, matricula.programa.codigo, asignatura.codigo, asignatura.grupo)
        horario = cargarHorario(matricula.periodo)
    }

    Column(modifier.fillMaxSize()) {
        EncabezadoSeccion(
            titulo = asignatura.nombre,
            subtitulo = "${asignatura.codigo} · Grupo ${asignatura.grupo}",
            accion = {
                IconButton(onClick = alVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Tareas")
                }
            },
        )
        when (val resultado = tareas) {
            null -> Cargando("Cargando la asignatura", Modifier.weight(1f))
            is Resultado.Fallo ->
                EstadoVacio(
                    titulo = "Asignatura no disponible",
                    mensaje = resultado.error.mensaje,
                    modifier = Modifier.weight(1f),
                    textoAccion = "Reintentar",
                    onAccion = { intento++ },
                )
            is Resultado.Exito ->
                ContenidoDeLaAsignatura(
                    matricula = matricula,
                    asignatura = asignatura,
                    tareas = resultado.valor,
                    horario = horario,
                    ahora = ahora,
                    alIrAlEdificio = alIrAlEdificio,
                    alCrearTarea = alCrearTarea,
                    alAbrirTarea = alAbrirTarea,
                    modifier = Modifier.weight(1f),
                )
        }
    }
}

/** Cuerpo desplazable; se separa para poder probarlo con datos fijos. */
@Suppress("LongParameterList") // Datos y callbacks de la asignatura.
@Composable
internal fun ContenidoDeLaAsignatura(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    tareas: List<Tarea>,
    horario: Resultado<List<BloqueHorario>>?,
    ahora: MomentoLocal,
    alIrAlEdificio: (String) -> Unit,
    alCrearTarea: () -> Unit,
    alAbrirTarea: (Tarea) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resumen =
        remember(tareas, matricula, ahora) {
            TareasDelSemestre.resumen(tareas, matricula, ahora.fechaHora)
        }
    val activas = remember(resumen, asignatura) { resumen.activasDeAsignatura(asignatura) }
    val entregadas = remember(resumen, asignatura) { resumen.entregadasDeAsignatura(asignatura) }
    val vencidas = remember(resumen) { resumen.vencidas.map(Tarea::id).toSet() }
    val cancelada = asignatura.estado == EstadoAsignatura.CANCELADA

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { TarjetaDeInformacion(matricula, asignatura) }
        item { TituloDeSeccion("Horario") }
        item {
            SeccionDeHorario(
                matricula = matricula,
                asignatura = asignatura,
                resultado = horario,
                ahora = ahora,
                alIrAlEdificio = alIrAlEdificio,
            )
        }
        item { EncabezadoDeTareas(activas.size, entregadas.size) }
        if (cancelada) {
            item {
                Text(
                    "La asignatura está cancelada: sus tareas quedan en solo lectura.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        } else {
            item {
                BotonCampus(
                    texto = "Nueva tarea",
                    onClick = alCrearTarea,
                    tipo = TipoBoton.SECUNDARIO,
                    icono = Icons.Filled.Add,
                )
            }
            item { TituloDeSeccion("Activas · ${activas.size}") }
            if (activas.isEmpty()) {
                item { Text("Sin tareas activas.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(activas, key = Tarea::id) { tarea ->
                    FilaDeTarea(tarea, vencida = tarea.id in vencidas, alAbrir = { alAbrirTarea(tarea) })
                }
            }
            item { TituloDeSeccion("Entregadas · ${entregadas.size}") }
            if (entregadas.isEmpty()) {
                item { Text("Sin tareas entregadas.", style = MaterialTheme.typography.bodyMedium) }
            } else {
                items(entregadas, key = Tarea::id) { tarea ->
                    FilaDeTarea(tarea, vencida = false, alAbrir = { alAbrirTarea(tarea) })
                }
            }
        }
    }
}

@Composable
private fun TarjetaDeInformacion(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("Información", style = MaterialTheme.typography.titleSmall)
            Text(
                "Periodo: ${matricula.periodo.clave} · ${matricula.periodo.descripcion}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text("Programa: ${matricula.programa.nombre}", style = MaterialTheme.typography.bodyMedium)
            Text("Créditos: ${asignatura.creditos}", style = MaterialTheme.typography.bodyMedium)
            Text(
                if (asignatura.estado == EstadoAsignatura.CANCELADA) "Estado: cancelada" else "Estado: cursada",
                style = MaterialTheme.typography.bodyMedium,
                color =
                    if (asignatura.estado == EstadoAsignatura.CANCELADA) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
            asignatura.nota?.let { nota ->
                Text("Nota: $nota", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SeccionDeHorario(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    resultado: Resultado<List<BloqueHorario>>?,
    ahora: MomentoLocal,
    alIrAlEdificio: (String) -> Unit,
) {
    val bloques =
        remember(resultado, matricula, asignatura) {
            (resultado as? Resultado.Exito)?.valor?.let { bloquesDe(matricula, asignatura, it) }.orEmpty()
        }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (resultado) {
            null -> Text("Cargando el horario…", style = MaterialTheme.typography.bodyMedium)
            is Resultado.Fallo ->
                Text("No se pudo cargar el horario del periodo.", style = MaterialTheme.typography.bodyMedium)
            is Resultado.Exito -> CuerpoDelHorario(bloques, ahora, alIrAlEdificio)
        }
    }
}

@Composable
private fun CuerpoDelHorario(
    bloques: List<BloqueHorario>,
    ahora: MomentoLocal,
    alIrAlEdificio: (String) -> Unit,
) {
    val conHora =
        remember(bloques) {
            bloques
                .filter { it.dia != null && it.inicio != null && it.fin != null }
                .sortedWith(compareBy({ it.dia }, { it.inicio }))
        }
    when {
        bloques.isEmpty() ->
            Text(
                "La asignatura no aparece en el horario de este periodo.",
                style = MaterialTheme.typography.bodyMedium,
            )
        conHora.isEmpty() ->
            Text(
                "La fuente no trae un horario fijo para esta asignatura.",
                style = MaterialTheme.typography.bodyMedium,
            )
        else -> {
            val proxima = remember(conHora, ahora) { ProximaClase.de(conHora, ahora) }
            proxima?.let {
                Text("Próxima clase: ${textoDeClase(it)}", style = MaterialTheme.typography.labelLarge)
            }
            conHora.forEach { bloque -> FilaDeBloque(bloque, alIrAlEdificio) }
        }
    }
}

@Composable
private fun FilaDeBloque(
    bloque: BloqueHorario,
    alIrAlEdificio: (String) -> Unit,
) {
    val esPractica =
        bloque.tipo == TipoDeBloqueHorario.PRACTICA &&
            requireNotNull(bloque.fin) - requireNotNull(bloque.inicio) >= 8
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    "${nombreDia(bloque.dia)} · ${horaDe(bloque.inicio)}–${horaDe(bloque.fin)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    espacioDe(bloque).ifBlank { "Sin espacio (por asignar)" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (esPractica) {
                    Text(
                        "Práctica de día completo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            val edificio = bloque.edificio
            if (!edificio.isNullOrBlank()) {
                TextButton(
                    onClick = { alIrAlEdificio(edificio) },
                    modifier = Modifier.semantics { contentDescription = "Ir al edificio $edificio" },
                ) {
                    Text("Ir al edificio")
                }
            }
        }
    }
}

@Composable
private fun EncabezadoDeTareas(
    activas: Int,
    entregadas: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        TituloDeSeccion("Tareas")
        Text(
            "$activas activa(s) · $entregadas entregada(s)",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FilaDeTarea(
    tarea: Tarea,
    vencida: Boolean,
    alAbrir: () -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = alAbrir),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(tarea.titulo, style = MaterialTheme.typography.titleSmall)
            Text(
                if (tarea.estaEntregada) {
                    "Entregada: ${fechaCorta(tarea.fechaEntregaReal ?: tarea.fechaEntrega)}"
                } else {
                    "Entrega: ${fechaCorta(tarea.fechaEntrega)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(etiquetaTipo(tarea.tipo), style = MaterialTheme.typography.labelSmall)
                Text(etiquetaPrioridad(tarea.prioridad), style = MaterialTheme.typography.labelSmall)
                if (tarea.companeros.isNotEmpty()) {
                    Text(textoDeCompaneros(tarea.companeros.size), style = MaterialTheme.typography.labelSmall)
                }
                if (tarea.anexos.isNotEmpty()) {
                    Icon(
                        Icons.Default.AttachFile,
                        contentDescription = "Con anexos",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (vencida) {
                    Text(
                        "Vencida",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun TituloDeSeccion(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Cargando(
    descripcion: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            Modifier.semantics { contentDescription = descripcion },
        )
    }
}

private fun bloquesDe(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    bloques: List<BloqueHorario>,
): List<BloqueHorario> {
    val emparejado =
        (EmparejadorDeHorario.emparejar(matricula, bloques) as? Resultado.Exito)?.valor
            ?: return emptyList()
    return emparejado.asignaturas
        .firstOrNull { it.asignatura.codigo == asignatura.codigo && it.asignatura.grupo == asignatura.grupo }
        ?.bloques
        .orEmpty()
}

private fun ResumenDeTareas.activasDeAsignatura(asignatura: AsignaturaCursada): List<Tarea> =
    activas.filter { it.codigo == asignatura.codigo && it.grupo == asignatura.grupo }

private fun ResumenDeTareas.entregadasDeAsignatura(asignatura: AsignaturaCursada): List<Tarea> =
    entregadas.filter { it.codigo == asignatura.codigo && it.grupo == asignatura.grupo }
