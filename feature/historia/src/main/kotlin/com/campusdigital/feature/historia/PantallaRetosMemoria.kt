package com.campusdigital.feature.historia

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.JuegoMemoriaI
import com.campusdigital.core.domain.memoria.JuegoMemoriaII
import com.campusdigital.core.domain.memoria.MotorConexionesVivas
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.model.memoria.IdMemoria
import com.campusdigital.core.model.memoria.REVISION_TEMPORAL_MEMORIA
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PantallaRetosMemoria(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    progresoLocal: RepositorioProgresoMemoria? = null,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val haptica = LocalHapticFeedback.current
    val repo = repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repo.estado.collectAsState()
    var registro by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var recargar by remember { mutableIntStateOf(0) }
    var errorRegistro by remember { mutableStateOf(false) }
    var verPracticas by rememberSaveable { mutableStateOf(true) }
    var practica by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(repo) { repo.cargar() }
    LaunchedEffect(progresoLocal, recargar) {
        try {
            registro = progresoLocal?.obtener()
            errorRegistro = false
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            registro = null
            errorRegistro = true
        }
    }
    val terminadas = remember(registro) { practicasTerminadas(registro) }
    val catalogo = (estado as? EstadoCatalogoMemoria.Disponible)?.catalogo
    var disponibles by remember(catalogo) { mutableStateOf<Map<String, Int>?>(null) }
    LaunchedEffect(catalogo) {
        disponibles =
            withContext(Dispatchers.Default) {
                catalogo?.let { c ->
                    mapOf(
                        "huellas" to iniciarHuellasMemoria(c, 1).tarjetas.size,
                        "detective" to iniciarDetectiveMemoria(c, 1).tarjetas.size,
                        "conexiones" to MotorConexionesVivas.iniciar(c, 1).tarjetas.size,
                    ) +
                        JuegoMemoriaI.entries.associate {
                            it.name to iniciarJuegoAdicionalMemoria(c, it, 1).sesion.tarjetas.size
                        } +
                        JuegoMemoriaII.entries.associate {
                            it.name to iniciarJuegoCriticoMemoria(c, it, 1).sesion.tarjetas.size
                        }
                }
            }
    }
    val modoPractica = ModoPracticaMemoria.entries.firstOrNull { it.name == practica }
    if (modoPractica != null) {
        androidx.activity.compose.BackHandler { practica = null }
        PantallaPracticaMemoria(modoPractica, progresoLocal, modoPractica in terminadas, { recargar++ }, {
            practica = null
        })
        return
    }
    var reto by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = reto != null) { reto = null }
    when (reto) {
        "huellas" -> PantallaHuellasRetosMemoria({ reto = null }, alAbrirDetalle)
        "detective" -> PantallaDetectiveMemoria({ reto = null }, alAbrirDetalle, repo)
        "conexiones" -> PantallaConexionesMemoria({ reto = null }, alAbrirDetalle, repo)
        in JuegoMemoriaI.entries.map { it.name } ->
            PantallaJuegoAdicionalMemoria(JuegoMemoriaI.valueOf(reto!!), { reto = null }, alAbrirDetalle, repo)
        in JuegoMemoriaII.entries.map { it.name } ->
            PantallaJuegoCriticoMemoria(JuegoMemoriaII.valueOf(reto!!), { reto = null }, alAbrirDetalle, repo)
        else ->
            TemaMemoria {
                val retosActivos = disponibles?.count { it.value > 0 } ?: 0
                val totalPracticas = ModoPracticaMemoria.entries.size
                val progresoBarra by animateFloatAsState(
                    targetValue = if (verPracticas) {
                        terminadas.size.toFloat() / totalPracticas
                    } else {
                        retosActivos.toFloat() / 9f
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "progreso_retos",
                )

                LazyColumn(
                    Modifier.fillMaxSize().testTag("memoria_retos_menu"),
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            VolverMemoria(alVolver)

                            // Hero compacto con Zorrito dinámico según pestaña
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "Retos",
                                                style = MaterialTheme.typography.headlineMedium,
                                                modifier = Modifier.semantics { heading() },
                                            )
                                            Text(
                                                "Aprendizaje sin penalizaciones",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                if (verPracticas) {
                                                    "${terminadas.size} de $totalPracticas prácticas registradas"
                                                } else if (disponibles != null) {
                                                    "$retosActivos de 9 retos con contenido"
                                                } else {
                                                    "Comprobando bancos locales…"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Crossfade(targetState = verPracticas, label = "fox_retos") { enPracticas ->
                                            Image(
                                                painter = painterResource(
                                                    if (enPracticas) {
                                                        R.drawable.memoria_fox_editorial_thinking
                                                    } else {
                                                        R.drawable.memoria_fox_editorial_magnifier
                                                    },
                                                ),
                                                contentDescription = null,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.size(88.dp),
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { progresoBarra },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = verPracticas,
                                    onClick = {
                                        haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        verPracticas = true
                                    },
                                    label = { Text("Práctica") },
                                    leadingIcon = if (verPracticas) {
                                        { Icon(IconosCampus.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("memoria_retos_practica"),
                                )
                                FilterChip(
                                    selected = !verPracticas,
                                    onClick = {
                                        haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        verPracticas = false
                                    },
                                    label = { Text("Historia") },
                                    leadingIcon = if (!verPracticas) {
                                        { Icon(IconosCampus.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else {
                                        null
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("memoria_retos_historia"),
                                )
                            }

                            if (catalogo?.revisionContenido == REVISION_TEMPORAL_MEMORIA) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        "Catálogo y retos históricos temporales: requieren revisión individual.",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                            if (verPracticas) {
                                Text(
                                    "18 ejercicios metodológicos sin conexión. No contienen relatos históricos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (errorRegistro) {
                                    Text(
                                        "Progreso no disponible. Puedes practicar.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            } else {
                                when (estado) {
                                    EstadoCatalogoMemoria.Cargando -> Text(
                                        "Consultando catálogo local…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    is EstadoCatalogoMemoria.Error -> Text(
                                        "Catálogo no disponible. La práctica sigue disponible.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    is EstadoCatalogoMemoria.Disponible -> Text(
                                        disponibles?.let {
                                            "Los modos pendientes requieren revisión editorial."
                                        } ?: "Comprobando los bancos de retos…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (verPracticas) {
                        items(
                            ModoPracticaMemoria.entries.size,
                            key = { "practica_" + ModoPracticaMemoria.entries[it].name },
                        ) { i ->
                            val modo = ModoPracticaMemoria.entries[i]
                            val completa = modo in terminadas
                            TarjetaModoReto(
                                titulo = modo.titulo,
                                descripcion = "2 ejercicios interactivos · sin conexión",
                                icono = iconoParaModo(modo.name),
                                destacado = completa,
                                badgeTexto = if (completa) "Registrada" else "Práctica",
                                accionTexto = "Practicar ${modo.titulo}",
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    practica = modo.name
                                },
                            )
                        }
                    } else {
                        item(key = "reto_huellas") {
                            TarjetaRetoHistorico(
                                titulo = "Huellas del tiempo",
                                descripcion = "Ordena acontecimientos documentados.",
                                icono = iconoParaModo("HUELLAS"),
                                cantidad = disponibles?.get("huellas"),
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reto = "huellas"
                                },
                            )
                        }
                        item(key = "reto_detective") {
                            TarjetaRetoHistorico(
                                titulo = "Detective de archivo",
                                descripcion = "Identifica acontecimientos mediante pistas documentales.",
                                icono = iconoParaModo("DETECTIVE"),
                                cantidad = disponibles?.get("detective"),
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reto = "detective"
                                },
                            )
                        }
                        item(key = "reto_conexiones") {
                            TarjetaRetoHistorico(
                                titulo = "Conexiones vivas",
                                descripcion = "Relaciona conceptos y acontecimientos con evidencia.",
                                icono = iconoParaModo("CONEXIONES"),
                                cantidad = disponibles?.get("conexiones"),
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reto = "conexiones"
                                },
                            )
                        }
                        items(JuegoMemoriaI.entries.size, key = { JuegoMemoriaI.entries[it].name }) { i ->
                            val modo = JuegoMemoriaI.entries[i]
                            TarjetaRetoHistorico(
                                titulo = modo.titulo,
                                descripcion = modo.descripcion,
                                icono = iconoParaModo(modo.name),
                                cantidad = disponibles?.get(modo.name),
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reto = modo.name
                                },
                            )
                        }
                        items(JuegoMemoriaII.entries.size, key = { JuegoMemoriaII.entries[it].name }) { i ->
                            val modo = JuegoMemoriaII.entries[i]
                            TarjetaRetoHistorico(
                                titulo = modo.titulo,
                                descripcion = modo.descripcion,
                                icono = iconoParaModo(modo.name),
                                cantidad = disponibles?.get(modo.name),
                                onClick = {
                                    haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    reto = modo.name
                                },
                            )
                        }
                    }
                }
            }
    }
}

@Composable
private fun TarjetaRetoHistorico(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    cantidad: Int?,
    onClick: () -> Unit,
) {
    val disponible = (cantidad ?: 0) > 0
    val badge = when {
        cantidad == null -> "Sin comprobar"
        cantidad == 0 -> "Pendiente de contenido"
        else -> "Disponible · $cantidad"
    }
    TarjetaModoReto(
        titulo = titulo,
        descripcion = descripcion,
        icono = icono,
        destacado = disponible,
        badgeTexto = badge,
        accionTexto = "Abrir $titulo",
        onClick = onClick,
    )
}

@Composable
private fun TarjetaModoReto(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    destacado: Boolean,
    badgeTexto: String,
    accionTexto: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (destacado) 1.5.dp else 1.dp,
            color = if (destacado) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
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
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            if (destacado) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (destacado && badgeTexto == "Registrada") IconosCampus.CheckCircle else icono,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = if (destacado) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (destacado) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                ) {
                    Text(
                        badgeTexto,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (destacado) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        accionTexto,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp),
                    )
                    Icon(
                        IconosCampus.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

private fun iconoParaModo(clave: String): ImageVector = when (clave) {
    "HUELLAS" -> IconosCampus.History
    "DETECTIVE" -> IconosCampus.Science
    "CONEXIONES" -> IconosCampus.Share
    "FRAGMENTOS" -> IconosCampus.Description
    "EPOCA" -> IconosCampus.Schedule
    "PARALELAS" -> IconosCampus.Map
    "CLASIFICAR" -> IconosCampus.Security
    "FUENTES" -> IconosCampus.Assignment
    "ANATOMIA" -> IconosCampus.Groups
    else -> IconosCampus.History
}
