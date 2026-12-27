package com.campusdigital.feature.historia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.domain.memoria.SelloMemoria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun PantallaPracticaMemoria(
    modo: ModoPracticaMemoria,
    progresoLocal: RepositorioProgresoMemoria?,
    registrada: Boolean,
    alRegistrar: () -> Unit,
    alVolver: () -> Unit,
) {
    val haptica = LocalHapticFeedback.current
    val ejercicios = remember(modo) { ejerciciosPractica(modo) }
    var indice by remember(modo) { mutableIntStateOf(0) }
    var completo by remember(modo) { mutableStateOf(false) }
    var guardando by remember(modo) { mutableStateOf(false) }
    var guardado by remember(modo, registrada) { mutableStateOf(registrada) }
    var error by remember(modo) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    TemaMemoria {
        LazyColumn(
            Modifier.fillMaxSize().testTag("memoria_practica_${modo.name.lowercase()}"),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VolverMemoria(alVolver, "Volver a Retos")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            EncabezadoMemoria(modo.titulo, "Práctica metodológica")
                            if (!completo) {
                                Text(
                                    "Ejercicio ${indice + 1} de ${ejercicios.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Crossfade(targetState = completo, label = "fox_practica") { listo ->
                            Image(
                                painter = painterResource(
                                    if (listo) {
                                        R.drawable.memoria_fox_editorial_celebration
                                    } else {
                                        R.drawable.memoria_fox_editorial_thinking
                                    },
                                ),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(72.dp),
                            )
                        }
                    }
                    BarraProgresoSesion(
                        actual = if (completo) ejercicios.size else indice,
                        total = ejercicios.size,
                    )
                    Text(
                        "Ejercicios originales con ejemplos ficticios. No representan acontecimientos ni documentos históricos de Univalle.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!completo) {
                item(key = "ejercicio_$indice") {
                    key(indice) {
                        ContenidoPractica(ejercicios[indice]) {
                            haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (indice == ejercicios.lastIndex) {
                                haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                                completo = true
                            } else {
                                indice++
                            }
                        }
                    }
                }
            } else {
                item(key = "completado") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(R.drawable.memoria_fox_editorial_celebration),
                                contentDescription = null,
                                modifier = Modifier.size(120.dp),
                            )
                            Text("Práctica finalizada", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                            Text(
                                "Puedes repetirla sin restricciones. No se guardan tus respuestas ni calificaciones.",
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (guardado) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondary,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            IconosCampus.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                        )
                                        Text(
                                            "Finalización registrada en el Pasaporte.",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                        )
                                    }
                                }
                            } else if (progresoLocal != null) {
                                BotonCampus(
                                    texto = if (error) "Reintentar registro" else "Registrar finalización",
                                    onClick = {
                                        if (!guardando) {
                                            guardando = true
                                            error = false
                                            haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                                            scope.launch {
                                                try {
                                                    progresoLocal.otorgar(
                                                        SelloMemoria(modo.sello, System.currentTimeMillis()),
                                                    )
                                                    guardado = true
                                                    alRegistrar()
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (_: Exception) {
                                                    error = true
                                                } finally {
                                                    guardando = false
                                                }
                                            }
                                        }
                                    },
                                    habilitado = !guardando,
                                    modifier = Modifier.fillMaxWidth().testTag("memoria_practica_guardar"),
                                )
                                if (error) Text("No se pudo guardar. La práctica sigue disponible.")
                            }
                            BotonCampus(
                                texto = "Repetir práctica",
                                onClick = {
                                    indice = 0
                                    completo = false
                                },
                                tipo = TipoBoton.TEXTO,
                                habilitado = !guardando,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContenidoPractica(
    ejercicio: EjercicioPracticaMemoria,
    siguiente: () -> Unit,
) {
    val haptica = LocalHapticFeedback.current
    var revisado by remember(ejercicio) { mutableStateOf(false) }
    var seleccion by remember(ejercicio) { mutableStateOf<Int?>(null) }
    var vistas by remember(ejercicio) { mutableStateOf(emptySet<Int>()) }

    TarjetaMemoria {
        Text(
            ejercicio.contexto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(ejercicio.consigna, style = MaterialTheme.typography.titleMedium)

        when (ejercicio) {
            is EjercicioPracticaMemoria.Orden -> {
                var orden by remember(ejercicio) { mutableStateOf(ejercicio.tarjetas.indices.toList()) }
                val correcto = revisado && orden == ejercicio.solucion
                orden.forEachIndexed { i, tarjeta ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (correcto) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${i + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                ejercicio.tarjetas[tarjeta],
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            IconButton(
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    orden = moverTarjetaPractica(orden, i, -1)
                                    revisado = false
                                },
                                enabled = i > 0,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(IconosCampus.ExpandLess, contentDescription = "Subir")
                            }
                            IconButton(
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    orden = moverTarjetaPractica(orden, i, 1)
                                    revisado = false
                                },
                                enabled = i < orden.lastIndex,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(IconosCampus.ExpandMore, contentDescription = "Bajar")
                            }
                        }
                    }
                }
                BotonCampus(
                    texto = "Comprobar orden",
                    onClick = {
                        haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                        revisado = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                AnimatedVisibility(
                    visible = revisado,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (orden == ejercicio.solucion) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (orden == ejercicio.solucion) {
                                    "Orden correcto"
                                } else {
                                    "Orden de referencia: " +
                                        ejercicio.solucion.joinToString(" → ") { ejercicio.tarjetas[it] }
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(ejercicio.explicacion, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            is EjercicioPracticaMemoria.Seleccion -> {
                val acierto = seleccion?.let { it in ejercicio.correctas } == true
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ejercicio.opciones.forEachIndexed { i, opcion ->
                        val estadoOpcion = when {
                            !revisado -> EstadoOpcionJuego.NEUTRO
                            seleccion == i && i in ejercicio.correctas -> EstadoOpcionJuego.SELECCIONADA_CORRECTA
                            seleccion == i && i !in ejercicio.correctas -> EstadoOpcionJuego.SELECCIONADA_REVISAR
                            i in ejercicio.correctas -> EstadoOpcionJuego.CORRECTA_REVELADA
                            else -> EstadoOpcionJuego.DESHABILITADA
                        }
                        OpcionInteractivaMemoria(
                            texto = opcion,
                            estado = estadoOpcion,
                            habilitado = !revisado,
                            onClick = {
                                haptica.performHapticFeedback(
                                    if (i in ejercicio.correctas) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove,
                                )
                                seleccion = i
                                revisado = true
                            },
                        )
                    }
                }
                AnimatedVisibility(
                    visible = revisado,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (acierto) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (acierto) {
                                    "Respuesta adecuada"
                                } else {
                                    "Respuesta de referencia: " +
                                        ejercicio.correctas.sorted().joinToString(" / ") { ejercicio.opciones[it] }
                                },
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(ejercicio.explicacion, style = MaterialTheme.typography.bodySmall)
                            BotonCampus(
                                texto = "Volver a intentar",
                                onClick = {
                                    seleccion = null
                                    revisado = false
                                },
                                tipo = TipoBoton.TEXTO,
                            )
                        }
                    }
                }
            }

            is EjercicioPracticaMemoria.Lectura -> {
                ejercicio.perspectivas.forEachIndexed { i, (titulo, texto) ->
                    val abierta = i in vistas
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = if (abierta) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            BotonCampus(
                                texto = if (abierta) "✓ $titulo" else titulo,
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    vistas = vistas + i
                                },
                                tipo = TipoBoton.SECUNDARIO,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            AnimatedVisibility(visible = abierta) {
                                Text(
                                    texto,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        BotonCampus(
            texto = "Continuar",
            onClick = siguiente,
            habilitado = if (ejercicio is EjercicioPracticaMemoria.Lectura) vistas.size == ejercicio.perspectivas.size else revisado,
            modifier = Modifier.fillMaxWidth().testTag("memoria_practica_siguiente"),
        )
    }
}
