package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                VolverMemoria(alVolver, "Volver a Retos")
                EncabezadoMemoria(modo.titulo, "Práctica metodológica")
                Text(
                    "Ejercicios originales con ejemplos ficticios. No representan acontecimientos ni documentos históricos de Univalle.",
                )
                if (!completo) Text("Ejercicio ${indice + 1} de ${ejercicios.size}")
            }
            if (!completo) {
                item(key = "ejercicio_$indice") {
                    key(indice) {
                        ContenidoPractica(ejercicios[indice]) {
                            if (indice == ejercicios.lastIndex) completo = true else indice++
                        }
                    }
                }
            } else {
                item {
                    TarjetaMemoria {
                        Text("Práctica finalizada", style = MaterialTheme.typography.titleLarge)
                        Text("Puedes repetirla sin restricciones. No se guardan tus respuestas ni calificaciones.")
                        if (guardado) {
                            Text("Finalización registrada en el Pasaporte.")
                        } else if (progresoLocal != null) {
                            BotonCampus(
                                texto = if (error) "Reintentar registro" else "Registrar finalización",
                                onClick = {
                                    if (!guardando) {
                                        guardando = true
                                        error = false
                                        scope.launch {
                                            try {
                                                progresoLocal.otorgar(
                                                    SelloMemoria(modo.sello, System.currentTimeMillis()),
                                                )
                                                guardado = true
                                                alRegistrar()
                                            } catch (
                                                e: CancellationException,
                                            ) {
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

@Composable
private fun ContenidoPractica(
    ejercicio: EjercicioPracticaMemoria,
    siguiente: () -> Unit,
) {
    var revisado by remember(ejercicio) { mutableStateOf(false) }
    var seleccion by remember(ejercicio) { mutableStateOf<Int?>(null) }
    var vistas by remember(ejercicio) { mutableStateOf(emptySet<Int>()) }
    TarjetaMemoria {
        Text(ejercicio.contexto)
        Text(ejercicio.consigna, style = MaterialTheme.typography.titleMedium)
        when (ejercicio) {
            is EjercicioPracticaMemoria.Orden -> {
                var orden by remember(ejercicio) { mutableStateOf(ejercicio.tarjetas.indices.toList()) }
                orden.forEachIndexed { i, tarjeta ->
                    Text("${i + 1}. ${ejercicio.tarjetas[tarjeta]}")
                    Row {
                        BotonCampus(
                            texto = "Subir",
                            onClick = {
                                orden = moverTarjetaPractica(orden, i, -1)
                                revisado = false
                            },
                            tipo = TipoBoton.TEXTO,
                            habilitado = i > 0,
                        )
                        BotonCampus(
                            texto = "Bajar",
                            onClick = {
                                orden = moverTarjetaPractica(orden, i, 1)
                                revisado = false
                            },
                            tipo = TipoBoton.TEXTO,
                            habilitado = i < orden.lastIndex,
                        )
                    }
                }
                BotonCampus(
                    texto = "Comprobar orden",
                    onClick = { revisado = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (revisado) {
                    Text(
                        if (orden == ejercicio.solucion) {
                            "Orden correcto"
                        } else {
                            "Orden de referencia: " +
                                ejercicio.solucion.joinToString(" → ") { ejercicio.tarjetas[it] }
                        },
                    )
                    Text(ejercicio.explicacion)
                }
            }
            is EjercicioPracticaMemoria.Seleccion -> {
                ejercicio.opciones.forEachIndexed { i, opcion ->
                    BotonCampus(
                        texto = opcion,
                        onClick = {
                            seleccion = i
                            revisado = true
                        },
                        tipo = TipoBoton.SECUNDARIO,
                        habilitado = !revisado,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    )
                }
                if (revisado) {
                    Text(
                        if (seleccion?.let { it in ejercicio.correctas } ==
                            true
                        ) {
                            "Respuesta adecuada"
                        } else {
                            "Respuesta de referencia: " +
                                ejercicio.correctas.sorted().joinToString(" / ") { ejercicio.opciones[it] }
                        },
                    )
                    Text(ejercicio.explicacion)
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
            is EjercicioPracticaMemoria.Lectura -> {
                ejercicio.perspectivas.forEachIndexed { i, (titulo, texto) ->
                    BotonCampus(
                        texto = titulo,
                        onClick = { vistas = vistas + i },
                        tipo = TipoBoton.SECUNDARIO,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (i in vistas) Text(texto)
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
