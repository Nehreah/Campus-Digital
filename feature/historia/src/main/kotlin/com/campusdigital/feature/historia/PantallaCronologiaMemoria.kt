package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.AlmacenAndroidMemoria
import com.campusdigital.core.data.memoria.EstadoCatalogoMemoria
import com.campusdigital.core.data.memoria.RepositorioMemoria
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.model.memoria.*

@Composable
fun PantallaCronologiaMemoria(
    alVolver: () -> Unit,
    alAbrirAtlas: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var recarga by remember { mutableIntStateOf(0) }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    TemaMemoria {
        when (val actual = estado) {
            is EstadoCatalogoMemoria.Disponible ->
                ContenidoCronologiaMemoria(
                    actual.catalogo,
                    alVolver,
                    alAbrirAtlas,
                    modifier,
                    actual.aviso,
                )
            else ->
                Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver)
                    EncabezadoMemoria("Cronologías", "Recorrido histórico por territorio, década y tema")
                    when (actual) {
                        EstadoCatalogoMemoria.Cargando ->
                            AvisoMemoria(
                                EstadoVisualMemoria.CARGANDO,
                                "Consultando el catálogo local.",
                            )
                        is EstadoCatalogoMemoria.Error ->
                            AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = {
                                recarga++
                            })
                        else -> Unit
                    }
                }
        }
    }
}

/** Entrada de presentación separada para pruebas con catálogo sintético, nunca incluido en el asset. */
@Composable
fun ContenidoCronologiaMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirAtlas: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    aviso: String? = null,
) {
    val modo = rememberSaveable { mutableIntStateOf(0) }
    val estados = rememberSaveableStateHolder()
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Lista", "Comparar", "Constelación").forEachIndexed { indice, nombre ->
                FilterChip(
                    selected = modo.intValue == indice,
                    onClick = {
                        modo.intValue = indice
                    },
                    label = {
                        Text(nombre)
                    },
                    colors =
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    modifier = Modifier.weight(1f).sizeIn(minHeight = 48.dp).testTag("memoria_cronologia_modo_$indice"),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            estados.SaveableStateProvider(modo.intValue) {
                when (modo.intValue) {
                    1 -> ContenidoComparadaMemoria(catalogo, alVolver, alAbrirAtlas, aviso = aviso)
                    2 -> ContenidoConstelacionMemoria(catalogo, alVolver, alAbrirAtlas, aviso = aviso)
                    else -> ContenidoListaCronologiaMemoria(catalogo, alVolver, alAbrirAtlas, aviso = aviso)
                }
            }
        }
    }
}

@Composable
private fun ContenidoListaCronologiaMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirAtlas: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    aviso: String? = null,
) {
    var territorioNombre by rememberSaveable { mutableStateOf("") }
    // -1 todas, -2 desconocida, otros valores inicio de década.
    var periodoCodigo by rememberSaveable { mutableIntStateOf(-1) }
    var temaId by rememberSaveable { mutableStateOf("") }
    var seleccionadoId by rememberSaveable { mutableStateOf("") }
    val lista = rememberLazyListState()
    val periodos = remember(catalogo) { catalogo.periodosCronologia() }
    val temas = remember(catalogo) { catalogo.temasCronologia() }
    val territorio = TerritorioMemoria.entries.firstOrNull { it.name == territorioNombre }
    val periodo =
        when (periodoCodigo) {
            -2 -> PeriodoCronologia.SinFecha
            in 0..9990 ->
                if (periodoCodigo % 10 ==
                    0
                ) {
                    PeriodoCronologia.Decada(periodoCodigo)
                } else {
                    PeriodoCronologia.Todos
                }
            else -> PeriodoCronologia.Todos
        }
    val tema = temaId.takeIf { it.isNotEmpty() }?.let { runCatching { IdMemoria(it) }.getOrNull() }
    val resultados =
        remember(
            catalogo,
            territorio,
            periodo,
            tema,
        ) { catalogo.cronologia(FiltrosCronologia(territorio, periodo, tema)) }
    val total = remember(catalogo) { catalogo.cronologia().size }
    // Un filtro o una nueva revisión puede ocultar la selección; no se reabre automáticamente.
    LaunchedEffect(resultados, seleccionadoId) {
        if (seleccionadoId.isNotEmpty() && resultados.none { it.id.valor == seleccionadoId }) seleccionadoId = ""
    }
    LazyColumn(
        state = lista,
        modifier = modifier.fillMaxSize().testTag("memoria_cronologia_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "volver") { VolverMemoria(alVolver) }
        item(key = "titulo") { EncabezadoMemoria("Cronologías", "Recorrido histórico por territorio, década y tema") }
        item(key = "filtros") {
            TarjetaMemoria {
                Text(
                    "Filtrar acontecimientos",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                SelectorCronologia(
                    "Territorio",
                    territorio?.let(::nombreTerritorioMemoria) ?: "Todos los territorios",
                    listOf<TerritorioMemoria?>(null) + TerritorioMemoria.entries,
                    { it?.let(::nombreTerritorioMemoria) ?: "Todos los territorios" },
                    {
                        territorioNombre =
                            it?.name.orEmpty()
                    },
                    "territorio",
                )
                SelectorCronologia(
                    "Década",
                    etiquetaPeriodoCronologia(
                        periodo,
                    ),
                    periodos,
                    ::etiquetaPeriodoCronologia,
                    {
                        periodoCodigo =
                            when (it) {
                                PeriodoCronologia.Todos -> -1
                                PeriodoCronologia.SinFecha -> -2
                                is PeriodoCronologia.Decada -> it.inicio
                            }
                    },
                    "decada",
                )
                SelectorCronologia(
                    "Tema",
                    temas.firstOrNull { it.id == tema }?.titulo
                        ?: if (tema == null) "Todos los temas" else "Tema ya no disponible",
                    listOf<ConceptoMemoria?>(null) + temas,
                    { it?.titulo ?: "Todos los temas" },
                    {
                        temaId =
                            it?.id?.valor.orEmpty()
                    },
                    "tema",
                )
                BotonCampus(
                    texto = "Limpiar filtros",
                    onClick = {
                        territorioNombre = ""
                        periodoCodigo = -1
                        temaId = ""
                        seleccionadoId = ""
                    },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_cronologia_limpiar"),
                )
            }
        }
        item(key = "estado") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Text(
                    "${resultados.size} de $total acontecimientos",
                    Modifier
                        .semantics {
                            liveRegion =
                                LiveRegionMode.Polite
                        }.testTag("memoria_cronologia_total"),
                )
                if (total ==
                    0
                ) {
                    AvisoMemoria(
                        EstadoVisualMemoria.VACIO,
                        "El catálogo está en revisión editorial. Todavía no hay acontecimientos autorizados para publicación.",
                    )
                } else if (resultados.isEmpty()) {
                    AvisoMemoria(
                        EstadoVisualMemoria.SIN_RESULTADOS,
                        "Ningún acontecimiento coincide con los filtros seleccionados.",
                    )
                }
            }
        }
        items(resultados, key = { "evento_${it.id.valor}" }) { evento ->
            val seleccionado = seleccionadoId == evento.id.valor
            TarjetaMemoria {
                Text(evento.fecha.etiqueta, style = MaterialTheme.typography.titleMedium)
                Text(descripcionPrecisionCronologia(evento.fecha), style = MaterialTheme.typography.bodySmall)
                EtiquetaMemoria(nombreTerritorioMemoria(evento.territorio), TipoEtiquetaMemoria.TERRITORIO)
                Text(evento.titulo, style = MaterialTheme.typography.titleLarge)
                FiltroMemoria(
                    if (seleccionado) "Acontecimiento seleccionado" else "Seleccionar acontecimiento",
                    seleccionado,
                    {
                        seleccionadoId = if (seleccionado) "" else evento.id.valor
                    },
                    Modifier.testTag("memoria_cronologia_evento_${evento.id.valor}"),
                )
                if (seleccionado) {
                    AccionMemoria("Ver en Atlas", {
                        alAbrirAtlas(evento.id)
                    }, Modifier.fillMaxWidth().testTag("memoria_cronologia_atlas"))
                }
            }
        }
    }
}

@Composable
private fun <T> SelectorCronologia(
    titulo: String,
    actual: String,
    opciones: List<T>,
    etiqueta: (T) -> String,
    elegir: (T) -> Unit,
    tag: String,
) {
    var abierto by remember { mutableStateOf(false) }
    Column {
        Text(titulo, style = MaterialTheme.typography.labelLarge)
        Box {
            BotonCampus(
                texto = "$titulo: $actual",
                onClick = { abierto = true },
                tipo = TipoBoton.SECUNDARIO,
                modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_cronologia_$tag"),
            )
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                opciones.forEachIndexed { indice, opcion ->
                    DropdownMenuItem(
                        text = { Text(etiqueta(opcion)) },
                        onClick = {
                            elegir(opcion)
                            abierto = false
                        },
                        modifier =
                            Modifier
                                .sizeIn(
                                    minHeight = 48.dp,
                                ).testTag("memoria_cronologia_${tag}_opcion_$indice"),
                    )
                }
            }
        }
    }
}
