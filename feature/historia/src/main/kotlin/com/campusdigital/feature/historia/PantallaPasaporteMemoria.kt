package com.campusdigital.feature.historia

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaPasaporteMemoria(
    progresoLocal: RepositorioProgresoMemoria,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    alAbrirLecturas: () -> Unit,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val haptica = LocalHapticFeedback.current
    val repo = repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repo.estado.collectAsState()
    val catalogo = (estado as? EstadoCatalogoMemoria.Disponible)?.catalogo
    val disponibles = remember(catalogo) { piezasDisponiblesArchivo(catalogo) }
    val scope = rememberCoroutineScope()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    var mostrarInfo by remember { mutableStateOf(false) }
    var selloDetalle by remember { mutableStateOf<EstadoSelloArchivo?>(null) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var recienEstampado by remember { mutableStateOf<IdMemoria?>(null) }

    fun actualizar(accion: suspend () -> Unit = {}) {
        if (ocupado) return
        ocupado = true
        aviso = null
        scope.launch {
            try {
                accion()
                progreso = progresoLocal.obtener()
                error = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                progreso = null
                error = true
            } finally {
                ocupado = false
            }
        }
    }

    LaunchedEffect(repo) { repo.cargar() }
    LaunchedEffect(progresoLocal) { actualizar() }
    LaunchedEffect(recienEstampado) {
        if (recienEstampado != null) {
            delay(1800)
            recienEstampado = null
        }
    }

    TemaMemoria {
        val archivo = progreso?.let { construirArchivoVivo(disponibles, it) }
        val practicas = remember(progreso) { practicasTerminadas(progreso) }
        val sellosObtenidos = archivo?.sellos?.count { it.obtenido } ?: 0
        val sellosTotal = archivo?.sellos?.size ?: CriterioSelloArchivo.entries.size
        val eventosRegistrados = archivo?.piezas?.count { it.pieza.clave.tipo == TipoContenidoMemoria.ACONTECIMIENTO && it.hallazgo } ?: 0
        val lecturasRegistradas = archivo?.piezas?.count { it.pieza.clave.tipo == TipoContenidoMemoria.LECTURA && it.hallazgo } ?: 0
        val tieneCelebracion = recienEstampado != null || sellosObtenidos > 0

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("memoria_pasaporte_lista"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "inicio") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VolverMemoria(alVolver)
                        IconButton(
                            onClick = { mostrarInfo = true },
                            modifier = Modifier.semantics { contentDescription = "Cómo funciona el Pasaporte" },
                        ) {
                            Icon(
                                IconosCampus.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Hero visual del Pasaporte
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "Pasaporte",
                                        style = MaterialTheme.typography.headlineMedium,
                                        modifier = Modifier.semantics { heading() },
                                    )
                                    Text(
                                        "Archivo vivo · Progreso privado",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (sellosObtenidos > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    IconosCampus.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                                Text(
                                                    "$sellosObtenidos de $sellosTotal sellos",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                )
                                            }
                                        }
                                    }
                                }
                                Crossfade(targetState = tieneCelebracion, label = "fox_pasaporte") { celebrar ->
                                    Image(
                                        painter = painterResource(
                                            if (celebrar) {
                                                R.drawable.memoria_fox_editorial_celebration
                                            } else {
                                                R.drawable.memoria_fox_editorial_explorer
                                            },
                                        ),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(104.dp),
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MetricaPasaporte(
                                    etiqueta = "Hallazgos",
                                    valor = eventosRegistrados.toString(),
                                    icono = IconosCampus.History,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricaPasaporte(
                                    etiqueta = "Lecturas",
                                    valor = lecturasRegistradas.toString(),
                                    icono = IconosCampus.Description,
                                    modifier = Modifier.weight(1f),
                                )
                                MetricaPasaporte(
                                    etiqueta = "Prácticas",
                                    valor = "${practicas.size}/9",
                                    icono = IconosCampus.School,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = aviso != null,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                    ) {
                        aviso?.let { texto ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        IconosCampus.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        texto,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                    }

                    if (estado is EstadoCatalogoMemoria.Cargando) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Consultando el catálogo local…", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (estado is EstadoCatalogoMemoria.Error) {
                        TarjetaMemoria {
                            Text(
                                "El catálogo no está disponible. Las piezas históricas no se muestran; puedes consultar las lecturas y borrar tu progreso.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            BotonCampus(
                                texto = "Reintentar catálogo",
                                onClick = { scope.launch { repo.cargar() } },
                                tipo = TipoBoton.TEXTO,
                            )
                        }
                    }
                    if (error) {
                        TarjetaMemoria {
                            Text("No se pudo acceder al progreso local.", style = MaterialTheme.typography.bodyMedium)
                            BotonCampus(
                                texto = "Reintentar progreso",
                                onClick = { actualizar() },
                                tipo = TipoBoton.TEXTO,
                                habilitado = !ocupado,
                            )
                        }
                    } else if (ocupado && progreso == null) {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }

            if (archivo != null) {
                item(key = "sellos_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Sellos opcionales",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() },
                        )
                        val progresoSellos by animateFloatAsState(
                            targetValue = if (sellosTotal > 0) sellosObtenidos.toFloat() / sellosTotal else 0f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "progreso_sellos",
                        )
                        LinearProgressIndicator(
                            progress = { progresoSellos },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        )
                        Text(
                            "Toca un sello disponible para estamparlo en tu colección.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "sellos_grid") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        archivo.sellos.forEach { sello ->
                            TarjetaSelloPasaporte(
                                sello = sello,
                                recienEstampado = recienEstampado == sello.criterio.id,
                                habilitado = !ocupado,
                                onClick = {
                                    if (sello.elegible) {
                                        haptica.performHapticFeedback(HapticFeedbackType.LongPress)
                                        actualizar {
                                            val ok = reclamarSelloArchivo(
                                                progresoLocal,
                                                disponibles,
                                                sello.criterio.id,
                                                System.currentTimeMillis(),
                                            )
                                            aviso = if (ok) {
                                                recienEstampado = sello.criterio.id
                                                "Sello registrado: ${sello.criterio.titulo}."
                                            } else {
                                                "No hay un sello nuevo disponible."
                                            }
                                        }
                                    } else {
                                        haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selloDetalle = sello
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("memoria_sello_${sello.criterio.id.valor}"),
                            )
                        }
                    }
                }
            }

            if (progreso != null) {
                item(key = "practicas") {
                    val totalPracticas = ModoPracticaMemoria.entries.size
                    val fraccion by animateFloatAsState(
                        targetValue = practicas.size.toFloat() / totalPracticas,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "progreso_practicas",
                    )
                    TarjetaMemoria {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Prácticas metodológicas", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${practicas.size} / $totalPracticas",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraccion },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ModoPracticaMemoria.entries.forEach { modo ->
                                val completa = modo in practicas
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (completa) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                            },
                                        ),
                                )
                            }
                        }
                        if (practicas.isEmpty()) {
                            Text(
                                "Completa una práctica en Retos para encender tu primer bloque.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Text(
                                "${practicas.size} de $totalPracticas finalizaciones registradas: " +
                                    practicas.joinToString(" · ") { it.titulo },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "accion_lecturas") {
                AccionMemoria("Ir a Lecturas", alAbrirLecturas, Modifier.fillMaxWidth())
            }

            if (archivo != null) {
                for (tipo in TipoContenidoMemoria.entries) {
                    val piezas = archivo.piezas.filter { it.pieza.clave.tipo == tipo }
                    item(key = "grupo_${tipo.name}") {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (tipo == TipoContenidoMemoria.ACONTECIMIENTO) "Acontecimientos" else "Lecturas",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.semantics { heading() },
                            )
                            Text(
                                "${piezas.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (piezas.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            ) {
                                Text(
                                    "Todavía no hay piezas registradas de este tipo.",
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(piezas, key = { "pieza_${tipo.name}_${it.pieza.clave.id.valor}" }) { pieza ->
                        val accionAbrir = {
                            if (tipo == TipoContenidoMemoria.LECTURA) {
                                alAbrirLecturas()
                            } else {
                                alAbrirDetalle(pieza.pieza.clave.id)
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(role = Role.Button) { accionAbrir() },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (tipo == TipoContenidoMemoria.LECTURA) {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (tipo == TipoContenidoMemoria.LECTURA) IconosCampus.Description else IconosCampus.History,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                        tint = if (tipo == TipoContenidoMemoria.LECTURA) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                    )
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        pieza.pieza.titulo,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        pieza.pieza.contexto,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (pieza.hallazgo) {
                                            EtiquetaMemoria(
                                                if (tipo == TipoContenidoMemoria.LECTURA) "Lectura" else "Hallazgo",
                                                TipoEtiquetaMemoria.COLECCION,
                                            )
                                        }
                                        if (pieza.favorita) {
                                            EtiquetaMemoria("Favorito", TipoEtiquetaMemoria.SELECCION)
                                        }
                                    }
                                }
                                Icon(
                                    IconosCampus.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "borrar") {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    BotonCampus(
                        texto = "Borrar progreso de Memoria",
                        onClick = { confirmar = true },
                        tipo = TipoBoton.TEXTO,
                        habilitado = !ocupado && progreso != null,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("memoria_pasaporte_borrar"),
                    )
                }
            }
        }

        if (mostrarInfo) {
            ModalBottomSheet(onDismissRequest = { mostrarInfo = false }) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Cómo funciona el Pasaporte", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Los hallazgos se registran únicamente al marcar un acontecimiento como explorado o un capítulo como leído. Los favoritos no cuentan como hallazgos. Todo el contenido sigue libre, sin sellos ni requisitos.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "No se guardan respuestas ni se comparan resultados. También puedes registrar voluntariamente la finalización de prácticas. El respaldo cifrado de Perfil incluye este progreso.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BotonCampus(
                        texto = "Entendido",
                        onClick = { mostrarInfo = false },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        selloDetalle?.let { sello ->
            ModalBottomSheet(onDismissRequest = { selloDetalle = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .padding(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(
                            if (sello.obtenido) {
                                R.drawable.memoria_fox_editorial_celebration
                            } else {
                                R.drawable.memoria_fox_editorial_thinking
                            },
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(120.dp),
                    )
                    Text(sello.criterio.titulo, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    EtiquetaMemoria(
                        if (sello.obtenido) "Registrado" else "Sin registrar",
                        if (sello.obtenido) TipoEtiquetaMemoria.COLECCION else TipoEtiquetaMemoria.TERRITORIO,
                    )
                    Text(
                        sello.criterio.descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BotonCampus(
                        texto = "Cerrar",
                        onClick = { selloDetalle = null },
                        tipo = TipoBoton.SECUNDARIO,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        if (confirmar) {
            AlertDialog(
                onDismissRequest = { confirmar = false },
                title = { Text("Borrar progreso local") },
                text = {
                    Text(
                        "Se eliminarán exploraciones, lecturas, favoritos, intentos y sellos. No se borrarán tus datos académicos ni las copias ya exportadas.",
                    )
                },
                confirmButton = {
                    BotonCampus(
                        texto = "Borrar",
                        onClick = {
                            confirmar = false
                            actualizar {
                                progresoLocal.borrar()
                                aviso = "Progreso eliminado."
                            }
                        },
                        tipo = TipoBoton.TEXTO,
                        habilitado = !ocupado,
                    )
                },
                dismissButton = {
                    BotonCampus(
                        texto = "Cancelar",
                        onClick = { confirmar = false },
                        tipo = TipoBoton.TEXTO,
                    )
                },
            )
        }
    }
}

@Composable
private fun MetricaPasaporte(
    etiqueta: String,
    valor: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(valor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TarjetaSelloPasaporte(
    sello: EstadoSelloArchivo,
    recienEstampado: Boolean,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val escala by animateFloatAsState(
        targetValue = if (recienEstampado) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "escala_sello",
    )
    val icono = when (sello.criterio) {
        CriterioSelloArchivo.ARCHIVO -> IconosCampus.History
        CriterioSelloArchivo.LECTURA -> IconosCampus.Description
        CriterioSelloArchivo.CRUCE -> IconosCampus.Share
    }
    val fondo = when {
        sello.obtenido -> MaterialTheme.colorScheme.secondaryContainer
        sello.elegible -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val borde = when {
        sello.elegible -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        sello.obtenido -> BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f))
        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
    val alfa = if (sello.obtenido || sello.elegible) 1f else 0.68f
    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = habilitado, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = fondo,
        border = borde,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp)
                .alpha(alfa),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            sello.obtenido -> MaterialTheme.colorScheme.secondary
                            sello.elegible -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (sello.obtenido) IconosCampus.CheckCircle else icono,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = when {
                        sello.obtenido -> MaterialTheme.colorScheme.onSecondary
                        sello.elegible -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(
                sello.criterio.titulo,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    sello.obtenido -> "Registrado"
                    sello.elegible -> "Registrar sello"
                    else -> "Sin registrar"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (sello.elegible) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                fontWeight = if (sello.elegible) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}
