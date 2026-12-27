package com.campusdigital.feature.historia

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.model.memoria.CatalogoMemoria
import com.campusdigital.core.model.memoria.TerritorioMemoria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InicioMemoria(
    progresoLocal: RepositorioProgresoMemoria,
    alAbrir: (SeccionMemoria, SeleccionAtlas) -> Unit,
    modifier: Modifier = Modifier,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var errorProgreso by remember(progresoLocal) { mutableStateOf(false) }
    var recarga by remember { mutableIntStateOf(0) }
    var consulta by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    LaunchedEffect(progresoLocal, recarga) {
        try {
            progreso = progresoLocal.obtener()
            errorProgreso = false
        } catch (
            e: CancellationException,
        ) {
            throw e
        } catch (_: Exception) {
            progreso = null
            errorProgreso = true
        }
    }
    val almacenRevision = remember(contexto) { AlmacenAndroidMemoria(contexto) }
    var revisionTemporal by remember { mutableStateOf<CatalogoMemoria?>(null) }
    var excluidos by remember { mutableStateOf(emptySet<String>()) }
    var mostrarRevision by rememberSaveable { mutableStateOf(false) }
    var errorRevision by remember { mutableStateOf(false) }
    var guardandoRevision by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(almacenRevision, recarga) {
        try {
            val datos =
                withContext(Dispatchers.IO) {
                    almacenRevision.catalogoTemporal() to
                        almacenRevision.excluidosTemporales()
                }
            revisionTemporal = datos.first
            excluidos = datos.second
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            errorRevision = true
        }
    }
    val disponible = estado as? EstadoCatalogoMemoria.Disponible
    val publicos = remember(disponible) { disponible?.catalogo?.buscar().orEmpty() }
    val conteos = remember(publicos) { conteosTerritoriosMemoria(publicos) }
    val ultimo = remember(publicos, progreso) { ultimoAcontecimientoMemoria(publicos, progreso) }
    TemaMemoria {
        LazyColumn(
            modifier = modifier.fillMaxSize().testTag("memoria_indice"),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "portada") {
                TarjetaMemoria {
                    EncabezadoMemoria("Memoria", "Historia del movimiento estudiantil")
                    Text(
                        "Explora las luchas, ideas y experiencias que han transformado la universidad en Cali, Colombia y América Latina.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Image(
                        painter = painterResource(R.drawable.memoria_fox_editorial_explorer),
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(156.dp),
                    )
                    AccionMemoria(
                        "Explorar la memoria",
                        { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas()) },
                        Modifier.fillMaxWidth().testTag("memoria_abrir_atlas"),
                    )
                    BotonCampus(
                        texto = "Retos y prácticas",
                        onClick = { alAbrir(SeccionMemoria.RETOS, SeleccionAtlas()) },
                        tipo = TipoBoton.SECUNDARIO,
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_abrir_retos"),
                    )
                    ultimo?.let { evento ->
                        BotonCampus(
                            texto = "Continuar: ${evento.titulo}",
                            onClick = { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(acontecimiento = evento.id)) },
                            tipo = TipoBoton.SECUNDARIO,
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_continuar"),
                        )
                    }
                    if (errorProgreso) {
                        Text(
                            "El progreso local no está disponible. Puedes explorar sin él.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            revisionTemporal?.let { temporal ->
                val vigentes = temporal.acontecimientos.map { it.id.valor }.toSet()
                val ocultosVigentes = excluidos.intersect(vigentes)
                item(key = "revision_temporal") {
                    TarjetaMemoria {
                        Text("Revisión editorial temporal", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Solo esta compilación de prueba. Los cambios se guardan en este dispositivo y no modifican el catálogo definitivo.",
                        )
                        Text(
                            "${temporal.acontecimientos.size - ocultosVigentes.size} visibles · ${ocultosVigentes.size} ocultos",
                        )
                        BotonCampus(
                            texto = if (mostrarRevision) "Cerrar revisión" else "Revisar acontecimientos",
                            onClick = { mostrarRevision = !mostrarRevision },
                            tipo = TipoBoton.SECUNDARIO,
                        )
                        if (ocultosVigentes.isNotEmpty()) {
                            BotonCampus(
                                texto = "Copiar IDs ocultos",
                                onClick = {
                                    val clipboard =
                                        contexto.getSystemService(
                                            android.content.Context.CLIPBOARD_SERVICE,
                                        ) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(
                                        android.content.ClipData.newPlainText(
                                            "IDs ocultos en Memoria",
                                            ocultosVigentes.sorted().joinToString("\n"),
                                        ),
                                    )
                                },
                                tipo = TipoBoton.TEXTO,
                            )
                        }
                        if (errorRevision) Text("No se pudo completar la operación local.")
                    }
                }
                if (mostrarRevision) {
                    items(temporal.acontecimientos, key = { "revision_${it.id.valor}" }) { evento ->
                        TarjetaMemoria {
                            Text(evento.titulo, style = MaterialTheme.typography.titleMedium)
                            Text(evento.fecha.etiqueta)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (evento.id.valor in excluidos) "Oculto" else "Visible", Modifier.weight(1f))
                                Switch(
                                    checked = evento.id.valor !in excluidos,
                                    enabled = !guardandoRevision,
                                    onCheckedChange = { visible ->
                                        guardandoRevision = true
                                        scope.launch {
                                            try {
                                                val ok =
                                                    withContext(
                                                        Dispatchers.IO,
                                                    ) { almacenRevision.ocultarTemporal(evento.id, !visible) }
                                                errorRevision = !ok
                                                if (ok) {
                                                    excluidos = almacenRevision.excluidosTemporales()
                                                    repositorio.cargar()
                                                    recarga++
                                                }
                                            } catch (
                                                e: CancellationException,
                                            ) {
                                                throw e
                                            } catch (
                                                _: Exception,
                                            ) {
                                                errorRevision = true
                                            } finally {
                                                guardandoRevision = false
                                            }
                                        }
                                    },
                                )
                            }
                            if (evento.id.valor !in excluidos) {
                                BotonCampus(
                                    texto = "Consultar ficha y fuentes",
                                    onClick = {
                                        alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(acontecimiento = evento.id))
                                    },
                                    tipo = TipoBoton.TEXTO,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "busqueda") {
                TarjetaMemoria {
                    Text(
                        "Buscar en Memoria",
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    OutlinedTextField(
                        value = consulta,
                        onValueChange = { consulta = it.take(256) },
                        singleLine = true,
                        label = { Text("Acontecimiento, año o tema") },
                        modifier = Modifier.fillMaxWidth().testTag("memoria_busqueda_inicio"),
                    )
                    AccionMemoria(
                        "Buscar acontecimientos",
                        { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(consulta = consulta.trim())) },
                        Modifier.fillMaxWidth().testTag("memoria_buscar"),
                        habilitada = consulta.isNotBlank(),
                    )
                }
            }
            item(key = "estado") {
                when (val actual = estado) {
                    EstadoCatalogoMemoria.Cargando ->
                        AvisoMemoria(
                            EstadoVisualMemoria.CARGANDO,
                            "Consultando el catálogo local.",
                        )
                    is EstadoCatalogoMemoria.Error ->
                        AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = {
                            recarga++
                        })
                    is EstadoCatalogoMemoria.Disponible -> {
                        if (publicos.isEmpty()) {
                            AvisoMemoria(
                                EstadoVisualMemoria.VACIO,
                                "El catálogo está en revisión editorial. Aún no hay acontecimientos autorizados para publicación.",
                            )
                        } else {
                            Text(
                                "${publicos.size} acontecimientos disponibles sin conexión",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        actual.aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item(key = "territorios_titulo") {
                Text(
                    "Explorar por territorio",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            items(
                listOf(
                    TerritorioMemoria.CALI_UNIVALLE,
                    TerritorioMemoria.COLOMBIA,
                    TerritorioMemoria.AMERICA_LATINA,
                ),
                key = {
                    "territorio_${it.name}"
                },
            ) { territorio ->
                TarjetaMemoria {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(IconosCampus.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(Modifier.weight(1f)) {
                            Text(nombreTerritorioMemoria(territorio), style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (disponible ==
                                    null
                                ) {
                                    "Catálogo local por consultar"
                                } else {
                                    "${conteos.getValue(territorio)} acontecimientos disponibles"
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    BotonCampus(
                        texto = "Explorar ${nombreTerritorioMemoria(territorio)}",
                        onClick = { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(territorio = territorio)) },
                        tipo = TipoBoton.SECUNDARIO,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .sizeIn(
                                    minHeight = 48.dp,
                                ).testTag("memoria_territorio_${territorio.name.lowercase()}"),
                    )
                }
            }
            item(key = "accesos_titulo") {
                Text("Tu recorrido", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            }
            item(key = "pasaporte_resumen") {
                val practicasHechas = remember(progreso) { practicasTerminadas(progreso).size }
                val hallazgos = progreso?.exploraciones?.size ?: 0
                val sellos = progreso?.sellos?.size ?: 0
                val tieneAvance = practicasHechas > 0 || hallazgos > 0 || sellos > 0
                Surface(
                    onClick = { alAbrir(SeccionMemoria.PASAPORTE, SeleccionAtlas()) },
                    modifier = Modifier.fillMaxWidth().testTag("memoria_abrir_pasaporte"),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Image(
                                painter = painterResource(
                                    if (tieneAvance) {
                                        R.drawable.memoria_fox_editorial_bust_satisfecho
                                    } else {
                                        R.drawable.memoria_fox_editorial_bust_amable
                                    },
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(56.dp),
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Pasaporte", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$hallazgos hallazgos · $sellos sellos · $practicasHechas/9 prácticas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                IconosCampus.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { practicasHechas.toFloat() / ModoPracticaMemoria.entries.size },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                        )
                    }
                }
            }
            items(
                SeccionMemoria.accesos
                    .filter { it != SeccionMemoria.ATLAS }
                    .filterNot { it == SeccionMemoria.RETOS || it == SeccionMemoria.PASAPORTE },
                key = { it.ruta },
            ) { seccion ->
                TarjetaMemoria {
                    BotonCampus(
                        texto = seccion.titulo,
                        onClick = { alAbrir(seccion, SeleccionAtlas()) },
                        tipo = TipoBoton.TEXTO,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .sizeIn(
                                    minHeight = 48.dp,
                                ).testTag("memoria_abrir_${seccion.name.lowercase()}"),
                    )
                    Text(
                        if (seccion.disponible) "Acceso local" else "En preparación",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
