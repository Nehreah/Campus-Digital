package com.campusdigital.navegacion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCristalVioleta
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.tema.PaletaCampus
import com.campusdigital.core.model.Perfil
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.perfil.PantallaPerfil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Subgrafo de Perfil, Bluetooth, respaldo e importación SIRA. */
internal fun NavGraphBuilder.grafoPerfil(
    componente: ComponenteApp,
    perfil: Perfil,
    importacion: ImportacionPendiente,
    controlador: NavHostController,
    ambito: CoroutineScope,
    mensajes: SnackbarHostState,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    alAbrirHorario: () -> Unit,
    paletaActual: PaletaCampus = PaletaCampus.ROJO,
    modoOscuro: Boolean = false,
    alCambiarPaleta: (PaletaCampus) -> Unit = {},
    alCambiarModoOscuro: (Boolean) -> Unit = {},
) {
    composable(Destino.PERFIL.ruta) {
        RutaDePerfil(
            componente = componente,
            perfil = perfil,
            conMatricula = importacion.hayImportacion == true,
            controlador = controlador,
            alActualizarPerfil = alActualizarPerfil,
            alAbrirRespaldo = alAbrirRespaldo,
            alAbrirHorario = alAbrirHorario,
            paletaActual = paletaActual,
            modoOscuro = modoOscuro,
            alCambiarPaleta = alCambiarPaleta,
            alCambiarModoOscuro = alCambiarModoOscuro,
        )
    }
    composable(RutasExtra.COMPARTIR_BLUETOOTH) {
        RutaDeBluetooth(componente, perfil) { controlador.popBackStack() }
    }
    composable(RutasExtra.VISTA_PREVIA_IMPORTACION) {
        RutaDeVistaPrevia(
            importacion = importacion,
            componente = componente,
            controlador = controlador,
            ambito = ambito,
            mensajes = mensajes,
            alActualizarPerfil = alActualizarPerfil,
        )
    }
}

@Composable
private fun RutaDePerfil(
    componente: ComponenteApp,
    perfil: Perfil,
    conMatricula: Boolean,
    controlador: NavHostController,
    alActualizarPerfil: (Perfil) -> Unit,
    alAbrirRespaldo: () -> Unit,
    alAbrirHorario: () -> Unit,
    paletaActual: PaletaCampus,
    modoOscuro: Boolean,
    alCambiarPaleta: (PaletaCampus) -> Unit,
    alCambiarModoOscuro: (Boolean) -> Unit,
) {
    val agendaHoy = recordarAgendaMapa(componente, conMatricula)
    PantallaPerfil(
        repositorio = componente.repositorioDePerfil,
        perfilInicial = perfil,
        alGuardar = alActualizarPerfil,
        alAbrirBluetooth = {
            controlador.navigate(RutasExtra.COMPARTIR_BLUETOOTH) { launchSingleTop = true }
        },
        moduloApariencia = {
            SelectorAparienciaPerfil(
                paletaActual = paletaActual,
                modoOscuro = modoOscuro,
                alCambiarPaleta = alCambiarPaleta,
                alCambiarModoOscuro = alCambiarModoOscuro,
            )
        },
        moduloSeguridad = {
            FilaAccionPerfil(
                icono = IconosCampus.Security,
                texto = "Copias de seguridad",
                onClick = alAbrirRespaldo,
            )
        },
        moduloNoticias = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (conMatricula) {
                    ModuloHorarioDelDiaDesplegable(
                        bloques = agendaHoy.bloques,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                ModuloNoticiasDesdeApp(componente)
            }
        },
    )
}

@Composable
private fun ModuloHorarioDelDiaDesplegable(
    bloques: List<com.campusdigital.core.model.academico.BloqueHorario>,
) {
    var desplegado by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(false)
    }
    val diaHoy = when (java.time.LocalDate.now(java.time.ZoneId.of("America/Bogota")).dayOfWeek) {
        java.time.DayOfWeek.MONDAY -> com.campusdigital.core.model.academico.DiaDeHorario.LUNES
        java.time.DayOfWeek.TUESDAY -> com.campusdigital.core.model.academico.DiaDeHorario.MARTES
        java.time.DayOfWeek.WEDNESDAY -> com.campusdigital.core.model.academico.DiaDeHorario.MIERCOLES
        java.time.DayOfWeek.THURSDAY -> com.campusdigital.core.model.academico.DiaDeHorario.JUEVES
        java.time.DayOfWeek.FRIDAY -> com.campusdigital.core.model.academico.DiaDeHorario.VIERNES
        java.time.DayOfWeek.SATURDAY -> com.campusdigital.core.model.academico.DiaDeHorario.SABADO
        else -> null
    }
    val deHoy = androidx.compose.runtime.remember(bloques, diaHoy) {
        if (diaHoy == null) emptyList()
        else bloques.filter { it.dia == diaHoy }.sortedBy { it.inicio ?: Int.MAX_VALUE }
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TarjetaCampus(
            modifier = Modifier.fillMaxWidth(),
            onClick = { desplegado = !desplegado },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = IconosCampus.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Horario del día",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (deHoy.isEmpty()) "Sin clases hoy" else "${deHoy.size} clase(s) hoy",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (desplegado) IconosCampus.ExpandLess else IconosCampus.ExpandMore,
                    contentDescription = if (desplegado) "Contraer horario" else "Desplegar horario",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = desplegado) {
            TarjetaCristalVioleta(radio = 16.dp, paddingContenido = 12.dp) {
                if (deHoy.isEmpty()) {
                    Text(
                        text = "No tienes clases programadas para hoy.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        deHoy.forEach { bloque ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val horaTexto = if (bloque.inicio != null && bloque.fin != null) {
                                    "${bloque.inicio}:00–${bloque.fin}:00"
                                } else {
                                    "Sin hora"
                                }
                                Text(
                                    text = horaTexto,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = bloque.asignatura,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    val lugar = listOfNotNull(
                                        bloque.edificio?.takeIf { it.isNotBlank() },
                                        bloque.aula?.takeIf { it.isNotBlank() },
                                    ).joinToString(" · ")
                                    if (lugar.isNotBlank()) {
                                        Text(
                                            text = lugar,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectorAparienciaPerfil(
    paletaActual: PaletaCampus,
    modoOscuro: Boolean,
    alCambiarPaleta: (PaletaCampus) -> Unit,
    alCambiarModoOscuro: (Boolean) -> Unit,
) {
    TarjetaCristalVioleta(
        modifier = Modifier.padding(horizontal = 16.dp),
        radio = 18.dp,
        paddingContenido = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Apariencia · ${paletaActual.etiqueta}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (modoOscuro) "Modo oscuro neón" else "Modo claro pastel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = modoOscuro,
                onCheckedChange = alCambiarModoOscuro,
                modifier = Modifier.semantics { contentDescription = "Alternar modo oscuro" },
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PaletaCampus.entries.forEach { p ->
                val activa = p == paletaActual
                val color = if (modoOscuro) p.acentoNeonOscuro else p.acentoNeonClaro
                Box(
                    modifier =
                        Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                BorderStroke(
                                    width = if (activa) 2.5.dp else 1.dp,
                                    color = if (activa) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                shape = CircleShape,
                            )
                            .clickable { alCambiarPaleta(p) }
                            .semantics { contentDescription = "Tema ${p.etiqueta}" },
                )
            }
        }
    }
}

@Composable
private fun FilaAccionPerfil(
    icono: ImageVector,
    texto: String,
    onClick: () -> Unit,
) {
    TarjetaCampus(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = texto,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Icon(
                imageVector = IconosCampus.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun RutaDeVistaPrevia(
    importacion: ImportacionPendiente,
    componente: ComponenteApp,
    controlador: NavHostController,
    ambito: CoroutineScope,
    mensajes: SnackbarHostState,
    alActualizarPerfil: (Perfil) -> Unit,
) {
    val tabulado = importacion.tabulado
    if (tabulado == null) {
        LaunchedEffect(Unit) { controlador.popBackStack() }
        return
    }
    RevisarImportacion(
        tabulado = tabulado,
        repositorio = componente.repositorioAcademico,
        alCancelar = {
            controlador.popBackStack()
            importacion.tabulado = null
        },
        alImportar = { fusion ->
            ambito.launch {
                componente.repositorioDePerfil.obtener()?.let(alActualizarPerfil)
                importacion.hayImportacion = true
                controlador.popBackStack()
                importacion.tabulado = null
                mensajes.showSnackbar(
                    if (fusion.tareasArchivadas > 0) {
                        "Tabulado importado. ${fusion.tareasArchivadas} tarea(s) " +
                            "de asignaturas ausentes pasaron a Archivo."
                    } else {
                        "Tabulado importado."
                    },
                )
            }
        },
    )
}
