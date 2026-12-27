package com.campusdigital.feature.carrera

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.TarjetaCristalVioleta
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import com.campusdigital.feature.horario.ModuloDeHorario
import java.text.NumberFormat

@Composable
internal fun CarruselDePensum(
    historial: List<MatriculaSemestre>,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioHorarioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)?,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)?,
    paginaInicial: Int = historial.lastIndex,
    mostrarCanceladas: Boolean = false,
    mostrarCreditos: Boolean = true,
    resaltarSinCalificar: Boolean = true,
    alCambiarPagina: (Int) -> Unit = {},
) {
    val paginas = rememberPagerState(initialPage = paginaInicial.coerceIn(0, historial.lastIndex)) { historial.size }
    LaunchedEffect(paginaInicial) {
        val destino = paginaInicial.coerceIn(0, historial.lastIndex)
        if (paginas.currentPage != destino) paginas.scrollToPage(destino)
    }
    LaunchedEffect(paginas.currentPage) { alCambiarPagina(paginas.currentPage) }

    HorizontalPager(
        state = paginas,
        modifier = Modifier.fillMaxSize(),
        key = { indice -> historial[indice].let { "${it.periodo.clave}:${it.programa.codigo}" } },
    ) { indice ->
        PaginaDelPeriodo(
            matricula = historial[indice],
            cargarHorario = cargarHorario,
            repositorioHorarioManual = repositorioHorarioManual,
            alIrAlEdificio = alIrAlEdificio,
            actualizarHorario = actualizarHorario,
            descripcionHorario = descripcionHorario,
            mostrarCanceladas = mostrarCanceladas,
            mostrarCreditos = mostrarCreditos,
            resaltarSinCalificar = resaltarSinCalificar,
        )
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
    mostrarCanceladas: Boolean,
    mostrarCreditos: Boolean,
    resaltarSinCalificar: Boolean,
) {
    val visibles = if (mostrarCanceladas) {
        matricula.asignaturas
    } else {
        matricula.asignaturas.filterNot { it.estado == EstadoAsignatura.CANCELADA }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 2.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(visibles, key = { "${it.codigo}:${it.grupo}" }) { asignatura ->
            TarjetaDeAsignatura(
                asignatura = asignatura,
                mostrarCreditos = mostrarCreditos,
                resaltarSinCalificar = resaltarSinCalificar,
            )
        }
        item {
            ModuloDeHorario(
                matricula,
                cargarHorario,
                repositorioHorarioManual,
                alIrAlEdificio,
                actualizarHorario = actualizarHorario,
                descripcionHorario = descripcionHorario,
            )
        }
    }
}

private fun iconoDeAsignatura(nombre: String): ImageVector {
    val n = nombre.lowercase()
    return when {
        "program" in n || "software" in n || "algorit" in n || "dato" in n -> IconosCampus.Code
        "física" in n || "fisica" in n || "quím" in n || "quim" in n || "laboratorio" in n -> IconosCampus.Science
        "ambient" in n || "ecolog" in n || "biolog" in n -> IconosCampus.Eco
        "matem" in n || "cálculo" in n || "calculo" in n || "álgebra" in n || "algebra" in n || "discret" in n -> IconosCampus.Calculate
        else -> IconosCampus.School
    }
}

@Composable
private fun TarjetaDeAsignatura(
    asignatura: AsignaturaCursada,
    mostrarCreditos: Boolean = true,
    resaltarSinCalificar: Boolean = true,
) {
    val cancelada = asignatura.estado == EstadoAsignatura.CANCELADA
    val sinCalificar = !cancelada && asignatura.nota == null
    val estado =
        if (cancelada) {
            "Cancelada"
        } else {
            asignatura.nota?.let { "Nota: ${formatearNota(it)}" } ?: "Sin calificar"
        }
    val iconoEstado =
        when {
            cancelada -> IconosCampus.Block
            asignatura.nota != null -> IconosCampus.CheckCircle
            else -> IconosCampus.Schedule
        }
    val colorEstado = when {
        cancelada -> MaterialTheme.colorScheme.error
        sinCalificar && resaltarSinCalificar -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.primary
    }
    TarjetaCristalVioleta(radio = 16.dp, paddingContenido = 8.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = iconoDeAsignatura(asignatura.nombre),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    asignatura.nombre,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (mostrarCreditos) {
                    Text(
                        "${asignatura.codigo} · G${asignatura.grupo} · ${asignatura.creditos} créd.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = iconoEstado,
                    contentDescription = null,
                    tint = colorEstado,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = estado,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorEstado,
                    maxLines = 1,
                )
            }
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
