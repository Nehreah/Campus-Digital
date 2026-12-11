package com.campusdigital.feature.tasks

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.domain.academico.carrera.SemestreActual
import com.campusdigital.core.domain.academico.horario.EmparejadorDeHorario
import com.campusdigital.core.domain.academico.horario.HorarioEmparejado
import com.campusdigital.core.domain.academico.horario.ProximaClase
import com.campusdigital.core.domain.academico.tareas.ResumenDeTareas
import com.campusdigital.core.domain.academico.tareas.TareasDelSemestre
import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.tiempo.MomentoLocal

/**
 * Pantalla de tareas del semestre actual (plan 6.9).
 *
 * Carga el historial, toma el último periodo y muestra cuántas materias
 * matriculadas y tareas activas hay. La lista usa una tarjeta por asignatura
 * con su próxima clase y su próximo vencimiento. Si no hay matrícula o la
 * consulta falla, ofrece un estado vacío con reintento.
 */
@Suppress("LongParameterList") // Fuentes y destinos de navegación de la pantalla.
@Composable
fun PantallaTareas(
    cargarHistorial: suspend () -> Resultado<List<MatriculaSemestre>>,
    cargarTareas: suspend (PeriodoAcademico, String) -> Resultado<List<Tarea>>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    reloj: Reloj,
    alAbrirAsignatura: (MatriculaSemestre, AsignaturaCursada) -> Unit,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
    alAbrirArchivo: (() -> Unit)? = null,
) {
    var intento by remember { mutableIntStateOf(0) }
    var historial by remember(cargarHistorial, intento) {
        mutableStateOf<Resultado<List<MatriculaSemestre>>?>(null)
    }
    LaunchedEffect(cargarHistorial, intento) {
        historial = cargarHistorial()
    }
    val momento = remember(reloj, intento) { reloj.ahora() }

    Column(modifier = modifier.fillMaxSize()) {
        EncabezadoSeccion(
            titulo = "Tareas",
            subtitulo =
                if (momento.mes == MesAcademico.ENERO || momento.mes == MesAcademico.JULIO) {
                    "Receso · se mantiene el semestre anterior"
                } else {
                    "Pendientes del semestre"
                },
            accion = {
                IconButton(onClick = alVolver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Carrera")
                }
            },
        )
        alAbrirArchivo?.let { TextButton(onClick = it) { Text("Archivo de tareas") } }
        when (val resultado = historial) {
            null -> Cargando("Cargando tus tareas", Modifier.weight(1f))
            is Resultado.Fallo ->
                EstadoVacio(
                    titulo = "Tareas no disponibles",
                    mensaje = resultado.error.mensaje,
                    modifier = Modifier.weight(1f),
                    textoAccion = "Reintentar",
                    onAccion = { intento++ },
                )
            is Resultado.Exito ->
                if (resultado.valor.isEmpty()) {
                    EstadoVacio(
                        titulo = "Sin matrícula todavía",
                        mensaje = "Importa el tabulado del SIRA para consultar tus tareas.",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    ContenidoDeTareas(
                        historial = resultado.valor,
                        cargarTareas = cargarTareas,
                        cargarHorario = cargarHorario,
                        ahora = momento,
                        alAbrirAsignatura = alAbrirAsignatura,
                        modifier = Modifier.weight(1f),
                    )
                }
        }
    }
}

/** Cuerpo con el último periodo del historial; se prueba por separado. */
@Composable
internal fun ContenidoDeTareas(
    historial: List<MatriculaSemestre>,
    cargarTareas: suspend (PeriodoAcademico, String) -> Resultado<List<Tarea>>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    ahora: MomentoLocal,
    alAbrirAsignatura: (MatriculaSemestre, AsignaturaCursada) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clave = SemestreActual.claveEn(ahora.anio, ahora.mes)
    val matricula = historial.lastOrNull { it.periodo.clave == clave }
    if (matricula == null) {
        EstadoVacio(
            titulo = "Sin matrícula del semestre actual",
            mensaje = "Importa el tabulado de $clave. Los semestres anteriores están en Archivo.",
            modifier = modifier,
        )
        return
    }
    var intento by remember(matricula) { mutableIntStateOf(0) }
    var tareas by remember(matricula, intento) {
        mutableStateOf<Resultado<List<Tarea>>?>(null)
    }
    var horario by remember(matricula) { mutableStateOf<HorarioEmparejado?>(null) }
    LaunchedEffect(matricula, intento) {
        val cargadas = cargarTareas(matricula.periodo, matricula.programa.codigo)
        tareas = cargadas
        horario =
            if (cargadas is Resultado.Exito) {
                emparejar(matricula, cargarHorario(matricula.periodo))
            } else {
                null
            }
    }

    when (val resultado = tareas) {
        null -> Cargando("Cargando las tareas del semestre", modifier)
        is Resultado.Fallo ->
            EstadoVacio(
                titulo = "No se pudieron cargar las tareas",
                mensaje = resultado.error.mensaje,
                textoAccion = "Reintentar",
                onAccion = { intento++ },
            )
        is Resultado.Exito ->
            ListaDeTareas(
                matricula = matricula,
                periodos = historial.map(MatriculaSemestre::periodo),
                tareas = resultado.valor,
                horario = horario,
                ahora = ahora,
                alAbrirAsignatura = alAbrirAsignatura,
                modifier = modifier,
            )
    }
}

private fun emparejar(
    matricula: MatriculaSemestre,
    bloques: Resultado<List<BloqueHorario>>,
): HorarioEmparejado? =
    when (bloques) {
        is Resultado.Fallo -> null
        is Resultado.Exito -> (EmparejadorDeHorario.emparejar(matricula, bloques.valor) as? Resultado.Exito)?.valor
    }

@Composable
private fun ListaDeTareas(
    matricula: MatriculaSemestre,
    periodos: List<PeriodoAcademico>,
    tareas: List<Tarea>,
    horario: HorarioEmparejado?,
    ahora: MomentoLocal,
    alAbrirAsignatura: (MatriculaSemestre, AsignaturaCursada) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resumen = remember(tareas, matricula, ahora) { TareasDelSemestre.resumen(tareas, matricula, ahora.fechaHora) }
    val materias =
        remember(matricula) {
            matricula.asignaturas.filter { it.estado == EstadoAsignatura.CURSADA && it.presenteParaTareas }
        }
    Column(modifier.fillMaxSize()) {
        PanelDelSemestre(
            matricula = matricula,
            periodos = periodos,
            materias = materias.size,
            resumen = resumen,
            ahora = ahora,
        )
        if (materias.isEmpty()) {
            EstadoVacio(
                titulo = "Sin materias matriculadas",
                mensaje = "El periodo ${matricula.periodo.clave} no tiene asignaturas activas.",
            )
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .weight(1f)
                        .testTag("lista-de-asignaturas"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(materias, key = { "${it.codigo}:${it.grupo}" }) { asignatura ->
                    TarjetaDeAsignatura(
                        asignatura = asignatura,
                        bloques = bloquesDe(horario, asignatura),
                        tareas = resumen.activasDe(asignatura),
                        ahora = ahora,
                        alAbrir = { alAbrirAsignatura(matricula, asignatura) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PanelDelSemestre(
    matricula: MatriculaSemestre,
    periodos: List<PeriodoAcademico>,
    materias: Int,
    resumen: ResumenDeTareas,
    ahora: MomentoLocal,
) {
    val semestre = remember(periodos, ahora) { SemestreActual.calcular(periodos, ahora.anio, ahora.mes) }
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            "${matricula.periodo.clave} · ${matricula.periodo.descripcion}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            buildString {
                semestre?.let { append("Semestre $it · ") }
                append(matricula.programa.nombre)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador(
                valor = materias,
                etiqueta = "Materias matriculadas",
                modifier = Modifier.weight(1f),
            )
            Indicador(
                valor = resumen.totalActivas,
                etiqueta = "Tareas activas",
                modifier = Modifier.weight(1f),
            )
        }
        if (resumen.totalVencidas > 0) {
            Text(
                "${resumen.totalVencidas} tarea(s) vencida(s) sin entregar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        if (resumen.deAsignaturaCancelada.any { !it.estaEntregada }) {
            Text(
                "Hay tareas de asignaturas canceladas. Puedes revisarlas en Archivo de tareas.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Indicador(
    valor: Int,
    etiqueta: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier) {
        Column(Modifier.padding(12.dp)) {
            Text("$valor", style = MaterialTheme.typography.headlineMedium)
            Text(
                etiqueta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TarjetaDeAsignatura(
    asignatura: AsignaturaCursada,
    bloques: List<BloqueHorario>,
    tareas: List<Tarea>,
    ahora: MomentoLocal,
    alAbrir: () -> Unit,
) {
    val proxima = remember(bloques, ahora) { ProximaClase.de(bloques, ahora) }
    val proximaTarea = tareas.firstOrNull()
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = alAbrir)
                .semantics(mergeDescendants = true) {},
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    asignatura.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tareas.isNotEmpty()) {
                    Text(
                        if (tareas.size == 1) "1 activa" else "${tareas.size} activas",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "${asignatura.codigo} · Grupo ${asignatura.grupo}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                proxima?.let(::textoDeClase) ?: "Sin próxima clase en el horario",
                style = MaterialTheme.typography.labelLarge,
            )
            if (proximaTarea == null) {
                Text(
                    "Sin tareas pendientes",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val vencida = proximaTarea.fechaEntrega < ahora.fechaHora
                val colorTarea =
                    if (vencida) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                Text(
                    (if (vencida) "Venció: " else "Próxima: ") +
                        "${proximaTarea.titulo} · ${fechaCorta(proximaTarea.fechaEntrega)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorTarea,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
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

private fun ResumenDeTareas.activasDe(asignatura: AsignaturaCursada): List<Tarea> =
    activas.filter { it.codigo == asignatura.codigo && it.grupo == asignatura.grupo }

private fun bloquesDe(
    horario: HorarioEmparejado?,
    asignatura: AsignaturaCursada,
): List<BloqueHorario> =
    horario
        ?.asignaturas
        ?.firstOrNull { it.asignatura.codigo == asignatura.codigo && it.asignatura.grupo == asignatura.grupo }
        ?.bloquesConHora
        .orEmpty()
