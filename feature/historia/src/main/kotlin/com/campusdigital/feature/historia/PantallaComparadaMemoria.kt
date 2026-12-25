package com.campusdigital.feature.historia

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.model.memoria.*
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ContenidoComparadaMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirAtlas: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    aviso: String? = null,
) {
    val modelo = remember(catalogo) { catalogo.comparada() }
    val total = modelo.escala
    var factor by rememberSaveable(catalogo.revisionContenido) { mutableIntStateOf(1) }
    var inicioGuardado by rememberSaveable(catalogo.revisionContenido) { mutableIntStateOf(total?.inicio ?: 0) }
    val ventana =
        total?.let {
            val ancho = maxOf(1, it.amplitud / factor)
            val inicio = inicioGuardado.coerceIn(it.inicio, it.fin - ancho)
            VentanaComparada(inicio, inicio + ancho)
        }
    val visibles = remember(modelo, ventana) { modelo.bandas.filter { ventana?.incluye(it) == true } }
    LazyColumn(
        state = rememberLazyListState(),
        modifier = modifier.fillMaxSize().testTag("memoria_comparada_lista"),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { VolverMemoria(alVolver) }
        item { EncabezadoMemoria("Cronología comparada", "Tres territorios, una escala temporal común") }
        item {
            aviso?.let { Text(it) }
            Text(
                "Las distancias representan días del calendario. Las bandas indican precisión parcial o intervalos; el símbolo de aproximación no expresa un margen conocido. Coincidir en el tiempo no demuestra causalidad.",
            )
        }
        if (total != null && ventana != null) {
            item {
                TarjetaMemoria {
                    Text(
                        "Escala: ${etiquetaEjeComparada(ventana.inicio)} — ${etiquetaEjeComparada(ventana.fin)}",
                        Modifier.semantics {
                            liveRegion =
                                LiveRegionMode.Polite
                        },
                    )
                    Text("Zoom ×$factor · ${visibles.size} acontecimientos en la ventana")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonCampus(
                            texto = "Alejar",
                            onClick = {
                                val nuevo = ventana.zoom(factor / 2, total)
                                factor /= 2
                                inicioGuardado = nuevo.inicio
                            },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = factor > 1,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                        )
                        BotonCampus(
                            texto = "Acercar",
                            onClick = {
                                val nuevo = ventana.zoom(factor * 2, total)
                                factor *= 2
                                inicioGuardado = nuevo.inicio
                            },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = factor < 16 && ventana.amplitud > 1,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("memoria_comparada_zoom"),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonCampus(
                            texto = "Anterior",
                            onClick = { inicioGuardado = ventana.mover(-1, total).inicio },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = ventana.inicio > total.inicio,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                        )
                        BotonCampus(
                            texto = "Siguiente",
                            onClick = { inicioGuardado = ventana.mover(1, total).inicio },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = ventana.fin < total.fin,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                        )
                    }
                    BotonCampus(
                        texto = "Restablecer escala",
                        onClick = {
                            factor = 1
                            inicioGuardado = total.inicio
                        },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.sizeIn(minHeight = 48.dp),
                    )
                    CarrilesComparados(ventana, visibles)
                    Text(
                        "Punto: día exacto. Banda: intervalo o precisión parcial. Marca hueca: fecha aproximada. Las marcas pueden superponerse; la lista conserva todos los acontecimientos.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        } else {
            item {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "No hay fechas publicadas que puedan ubicarse en una escala.",
                )
            }
        }
        TerritorioMemoria.entries.forEach { territorio ->
            item(key = "territorio_${territorio.name}") {
                Text(
                    nombreTerritorioMemoria(territorio),
                    Modifier.semantics {
                        heading()
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val eventos = visibles.filter { it.evento.territorio == territorio }
            if (eventos.isEmpty()) item { Text("Sin acontecimientos en esta ventana.") }
            items(eventos, key = { "comparada_${it.evento.id.valor}" }) { EventoComparada(it.evento, alAbrirAtlas) }
        }
        if (modelo.sinFecha.isNotEmpty()) {
            item {
                Text(
                    "Sin posición temporal determinada",
                    Modifier.semantics {
                        heading()
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(modelo.sinFecha, key = { "sin_fecha_${it.id.valor}" }) { EventoComparada(it, alAbrirAtlas) }
        }
    }
}

@Composable
private fun CarrilesComparados(
    ventana: VentanaComparada,
    bandas: List<BandaComparada>,
) {
    val color = MaterialTheme.colorScheme.primary
    val guia = MaterialTheme.colorScheme.outline
    val fondo = MaterialTheme.colorScheme.surface
    TerritorioMemoria.entries.forEach { territorio ->
        Text(nombreTerritorioMemoria(territorio), style = MaterialTheme.typography.labelMedium)
        val marcas = bandas.filter { it.evento.territorio == territorio }
        Canvas(
            Modifier.fillMaxWidth().height(38.dp).clearAndSetSemantics {
                contentDescription =
                    "${nombreTerritorioMemoria(territorio)}: ${marcas.size} marcas. Lista textual debajo."
            },
        ) {
            val margen = 7.dp.toPx()
            val ancho = (size.width - margen * 2).coerceAtLeast(1f)

            fun x(dia: Int) = margen + ancho * ventana.posicion(dia).coerceIn(0f, 1f)
            val y = size.height / 2
            drawLine(guia, Offset(margen, y), Offset(margen + ancho, y), 1.dp.toPx())
            for (i in 0..4) {
                val px =
                    margen + ancho * i / 4
                drawLine(guia, Offset(px, y - 11.dp.toPx()), Offset(px, y + 11.dp.toPx()), 1.dp.toPx())
            }
            marcas.forEach { b ->
                val izq = x(b.inicio)
                val der = x(b.fin)
                val aproximada = b.evento.fecha.aproximada
                if (b.inicio !=
                    b.fin
                ) {
                    drawLine(
                        color.copy(alpha = if (aproximada) .55f else .85f),
                        Offset(izq, y),
                        Offset(der, y),
                        6.dp.toPx(),
                    )
                }
                val medio = (izq + der) / 2
                if (b.inicio == b.fin || aproximada) drawCircle(color, 4.dp.toPx(), Offset(medio, y))
                if (aproximada) drawCircle(fondo, 2.dp.toPx(), Offset(medio, y))
            }
        }
    }
}

@Composable
private fun EventoComparada(
    evento: AcontecimientoMemoria,
    abrir: (IdMemoria) -> Unit,
) {
    TarjetaMemoria {
        Text(evento.titulo, style = MaterialTheme.typography.titleMedium)
        Text("${nombreTerritorioMemoria(evento.territorio)} · ${evento.fecha.etiqueta}")
        Text(descripcionPrecisionCronologia(evento.fecha), style = MaterialTheme.typography.bodySmall)
        AccionMemoria("Ver en Atlas", {
            abrir(evento.id)
        }, Modifier.fillMaxWidth().testTag("memoria_comparada_${evento.id.valor}"))
    }
}

@Composable
fun ContenidoConstelacionMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirAtlas: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    aviso: String? = null,
) {
    val modelo = remember(catalogo) { catalogo.constelacion() }
    var focoClave by rememberSaveable { mutableStateOf("") }
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    var zoom by rememberSaveable { mutableIntStateOf(1) }
    var consulta by rememberSaveable { mutableStateOf("") }

    fun clave(n: NodoConstelacion) = "${n.tipo.name}:${n.id.valor}"
    val foco = modelo.nodos.firstOrNull { clave(it) == focoClave } ?: modelo.nodos.firstOrNull()
    val aristas = foco?.let(modelo::conexiones).orEmpty()
    val vecinos = aristas.map { if (it.desde == foco) it.hacia else it.desde }.distinct()
    val ultimaPagina = maxOf(0, (vecinos.size - 1) / 8)
    val actual = pagina.coerceIn(0, ultimaPagina)
    val visibles = vecinos.drop(actual * 8).take(8)
    val lista = rememberLazyListState()
    val scope = rememberCoroutineScope()

    fun enfocar(n: NodoConstelacion) {
        focoClave = clave(n)
        pagina = 0
        scope.launch { lista.scrollToItem(0) }
    }
    LazyColumn(
        state = lista,
        modifier = modifier.fillMaxSize().testTag("memoria_constelacion_lista"),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { VolverMemoria(alVolver) }
        item { EncabezadoMemoria("Constelación histórica", "Acontecimientos y conceptos documentados") }
        item {
            aviso?.let { Text(it) }
            Text(
                "La proximidad visual no indica causalidad. Cada conexión tiene tipo, explicación y referencias. El gráfico es opcional: todos los nodos se pueden explorar mediante la lista.",
            )
        }
        if (foco == null) {
            item { AvisoMemoria(EstadoVisualMemoria.VACIO, "Todavía no hay nodos autorizados.") }
        } else {
            item {
                TarjetaMemoria {
                    Text("Nodo central: ${foco.titulo}", style = MaterialTheme.typography.titleMedium)
                    Text(etiquetaNodo(foco))
                    if (foco.tipo ==
                        TipoNodoConstelacion.ACONTECIMIENTO
                    ) {
                        AccionMemoria("Ver en Atlas", { alAbrirAtlas(foco.id) }, Modifier.fillMaxWidth())
                    }
                    Text("${vecinos.size} nodos conectados")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BotonCampus(
                            texto = "Alejar",
                            onClick = { zoom = 1 },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = zoom > 1,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                        )
                        BotonCampus(
                            texto = "Acercar",
                            onClick = { zoom = 2 },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = zoom < 2,
                            modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                        )
                    }
                    DiagramaConstelacion(foco, visibles, zoom)
                    Text(
                        "Círculo: acontecimiento. Cuadrado: concepto. Los números corresponden a la lista de conexiones.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (vecinos.size > 8) {
                        Text("Grupo ${actual + 1} de ${ultimaPagina + 1}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BotonCampus(
                                texto = "Anterior",
                                onClick = { pagina = actual - 1 },
                                tipo = TipoBoton.SECUNDARIO,
                                habilitado = actual > 0,
                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                            )
                            BotonCampus(
                                texto = "Siguiente",
                                onClick = { pagina = actual + 1 },
                                tipo = TipoBoton.SECUNDARIO,
                                habilitado = actual < ultimaPagina,
                                modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp),
                            )
                        }
                    }
                    if (vecinos.isEmpty()) Text("Sin conexiones publicadas para este nodo.")
                }
            }
            items(visibles, key = { clave(it) }) { vecino ->
                TarjetaMemoria {
                    Text(
                        "${visibles.indexOf(vecino) + 1}. ${vecino.titulo}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(etiquetaNodo(vecino))
                    aristas.filter { it.desde == vecino || it.hacia == vecino }.forEach { arista ->
                        Text(arista.tipo, style = MaterialTheme.typography.labelLarge)
                        Text("${arista.desde.titulo} → ${arista.hacia.titulo}")
                        Text(arista.fundamento)
                        arista.fuentes.forEach { Text(it.referenciaApa, style = MaterialTheme.typography.bodySmall) }
                    }
                    AccionMemoria("Explorar conexiones de este nodo", {
                        enfocar(vecino)
                    }, Modifier.fillMaxWidth().testTag("memoria_constelacion_${vecino.tipo.name}_${vecino.id.valor}"))
                    if (vecino.tipo == TipoNodoConstelacion.ACONTECIMIENTO) {
                        BotonCampus(
                            texto = "Ver en Atlas",
                            onClick = { alAbrirAtlas(vecino.id) },
                            tipo = TipoBoton.TEXTO,
                            modifier = Modifier.sizeIn(minHeight = 48.dp),
                        )
                    }
                }
            }
            item {
                Text("Índice de nodos", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = consulta, onValueChange = {
                    consulta = it.take(256)
                }, label = { Text("Buscar nodo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
            items(
                modelo.nodos.filter {
                    it.titulo.contains(consulta, ignoreCase = true)
                },
                key = { "indice_${clave(it)}" },
            ) { nodo ->
                BotonCampus(
                    texto = "${etiquetaNodo(nodo)}: ${nodo.titulo}",
                    onClick = { enfocar(nodo) },
                    tipo = TipoBoton.SECUNDARIO,
                    modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp),
                )
            }
        }
    }
}

private fun etiquetaNodo(nodo: NodoConstelacion) =
    if (nodo.tipo ==
        TipoNodoConstelacion.ACONTECIMIENTO
    ) {
        "Acontecimiento"
    } else {
        "Concepto"
    }

@Composable
private fun DiagramaConstelacion(
    foco: NodoConstelacion,
    vecinos: List<NodoConstelacion>,
    zoom: Int,
) {
    val principal = MaterialTheme.colorScheme.primary
    val secundario = MaterialTheme.colorScheme.tertiary
    val textoPrincipal = MaterialTheme.colorScheme.onPrimary
    val textoSecundario = MaterialTheme.colorScheme.onTertiary
    val guia = MaterialTheme.colorScheme.outline
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val ancho = maxWidth
        Box(Modifier.horizontalScroll(rememberScrollState())) {
            Canvas(
                Modifier.width(ancho * zoom).height(220.dp * zoom).clearAndSetSemantics {
                    contentDescription =
                        "Constelación de ${foco.titulo}, ${vecinos.size} conexiones visibles. Lista textual debajo."
                },
            ) {
                val centro = Offset(size.width / 2, size.height / 2)
                val radio = 15.dp.toPx() * zoom
                val alcance = (minOf(size.width, size.height) / 2 - radio - 6.dp.toPx()).coerceAtLeast(0f)
                val posiciones =
                    vecinos.mapIndexed { i, _ ->
                        val angulo =
                            -Math.PI / 2 + 2 * Math.PI * i / vecinos.size
                        centro +
                            Offset((cos(angulo) * alcance).toFloat(), (sin(angulo) * alcance).toFloat())
                    }
                posiciones.forEach { drawLine(guia, centro, it, 2.dp.toPx()) }

                fun dibujar(
                    nodo: NodoConstelacion,
                    p: Offset,
                    etiqueta: String,
                ) {
                    val evento = nodo.tipo == TipoNodoConstelacion.ACONTECIMIENTO
                    val color = if (evento) principal else secundario
                    if (evento) {
                        drawCircle(color, radio, p)
                    } else {
                        drawRect(
                            color,
                            topLeft = p - Offset(radio, radio),
                            size =
                                androidx.compose.ui.geometry.Size(
                                    radio * 2,
                                    radio * 2,
                                ),
                        )
                    }
                    drawIntoCanvas { canvas ->
                        val paint =
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                this.color =
                                    (if (evento) textoPrincipal else textoSecundario).toArgb()
                                ; textSize = 13.dp.toPx() * zoom
                                textAlign =
                                    Paint.Align.CENTER
                            }
                        canvas.nativeCanvas.drawText(etiqueta, p.x, p.y - (paint.ascent() + paint.descent()) / 2, paint)
                    }
                }
                dibujar(foco, centro, "0")
                vecinos.forEachIndexed { i, nodo -> dibujar(nodo, posiciones[i], "${i + 1}") }
            }
        }
    }
}
