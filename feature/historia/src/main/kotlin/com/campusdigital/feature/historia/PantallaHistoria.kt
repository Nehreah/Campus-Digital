package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.AlmacenAndroidMemoria
import com.campusdigital.core.data.memoria.EstadoCatalogoMemoria
import com.campusdigital.core.data.memoria.FiltroMemoria
import com.campusdigital.core.data.memoria.RepositorioMemoria
import com.campusdigital.core.data.memoria.buscar
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.TemaMemoria
import com.campusdigital.core.domain.memoria.ClaveContenidoMemoria
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.domain.memoria.TipoContenidoMemoria
import com.campusdigital.core.model.memoria.IdMemoria
import com.campusdigital.core.model.memoria.TerritorioMemoria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Atlas provisional y progreso privado; las pantallas definitivas llegan en M17. */
@Composable
fun PantallaHistoria(
    progresoLocal: RepositorioProgresoMemoria,
    modifier: Modifier = Modifier,
    soloProgreso: Boolean = false,
    alVolver: () -> Unit,
    seleccionInicial: SeleccionAtlas = SeleccionAtlas(),
    desdeCronologia: Boolean = false,
    alAbrirDetalle: (IdMemoria) -> Unit = {},
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    val scope = rememberCoroutineScope()
    var consulta by rememberSaveable { mutableStateOf(seleccionInicial.consulta) }
    var territorioNombre by rememberSaveable { mutableStateOf(seleccionInicial.territorio?.name.orEmpty()) }
    var acontecimientoId by rememberSaveable { mutableStateOf(seleccionInicial.acontecimiento?.valor.orEmpty()) }
    val estadoLista = rememberLazyListState()
    val territorio = TerritorioMemoria.entries.firstOrNull { it.name == territorioNombre }
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var errorProgreso by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    var confirmarBorrado by remember { mutableStateOf(false) }

    fun actualizar(accion: suspend () -> Unit = {}) {
        if (ocupado) return
        ocupado = true
        scope.launch {
            try {
                accion()
                progreso = progresoLocal.obtener()
                errorProgreso = false
            } catch (
                e: CancellationException,
            ) {
                throw e
            } catch (_: Exception) {
                errorProgreso = true
            } finally {
                ocupado = false
            }
        }
    }
    LaunchedEffect(repositorio, soloProgreso) { if (!soloProgreso) repositorio.cargar() }
    LaunchedEffect(progresoLocal) { actualizar() }
    TemaMemoria {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .then(
                        if (soloProgreso) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                    ).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (desdeCronologia) VolverMemoria(alVolver, "Volver a Cronologías") else VolverMemoria(alVolver)
            EncabezadoSeccion(
                titulo = if (soloProgreso) "Pasaporte" else "Atlas histórico",
                subtitulo = if (soloProgreso) "Progreso privado" else "Movimiento estudiantil",
            )
            if (soloProgreso) {
                progreso?.let { p ->
                    Text(
                        "Progreso privado: ${p.exploraciones.size} explorados · ${p.marcadores.size} guardados · ${p.sellos.size} sellos",
                    )
                    BotonCampus(
                        texto = "Borrar progreso de Memoria",
                        onClick = { confirmarBorrado = true },
                        tipo = TipoBoton.TEXTO,
                        habilitado = !ocupado,
                    )
                    Text(
                        "El respaldo cifrado de Perfil incluye este progreso.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (errorProgreso) {
                Text("No se pudo acceder al progreso local.")
                BotonCampus(
                    texto = "Reintentar progreso",
                    onClick = { actualizar() },
                    tipo = TipoBoton.TEXTO,
                    habilitado = !ocupado,
                )
            }
            if (confirmarBorrado) {
                AlertDialog(
                    onDismissRequest = { confirmarBorrado = false },
                    title = { Text("Borrar progreso local") },
                    text = {
                        Text(
                            "Se eliminarán exploraciones, lecturas, marcadores, intentos y sellos. No se borrarán tus datos académicos ni las copias ya exportadas.",
                        )
                    },
                    confirmButton = {
                        BotonCampus(
                            texto = "Borrar",
                            onClick = {
                                confirmarBorrado = false
                                actualizar { progresoLocal.borrar() }
                            },
                            tipo = TipoBoton.TEXTO,
                        )
                    },
                    dismissButton = {
                        BotonCampus(
                            texto = "Cancelar",
                            onClick = { confirmarBorrado = false },
                            tipo = TipoBoton.TEXTO,
                        )
                    },
                )
            }
            if (soloProgreso && progreso == null && !errorProgreso) CircularProgressIndicator()
            if (!soloProgreso) {
                when (val actual = estado) {
                    EstadoCatalogoMemoria.Cargando -> CircularProgressIndicator()
                    is EstadoCatalogoMemoria.Error -> {
                        Text(actual.mensaje)
                        BotonCampus(
                            texto = "Reintentar",
                            onClick = { scope.launch { repositorio.cargar() } },
                        )
                    }
                    is EstadoCatalogoMemoria.Disponible -> {
                        actual.aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        if (territorio != null || acontecimientoId.isNotEmpty()) {
                            Text(
                                if (territorio !=
                                    null
                                ) {
                                    "Territorio: ${nombreTerritorioMemoria(territorio)}"
                                } else {
                                    "Continuar recorrido"
                                },
                            )
                            BotonCampus(
                                texto = "Ver todos los acontecimientos",
                                onClick = {
                                    territorioNombre = ""
                                    acontecimientoId = ""
                                },
                                tipo = TipoBoton.TEXTO,
                            )
                        }
                        OutlinedTextField(
                            value = consulta,
                            onValueChange = {
                                consulta = it.take(256)
                                acontecimientoId = ""
                            },
                            label = {
                                Text("Buscar acontecimientos")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("memoria_consulta_atlas"),
                        )
                        if (actual.catalogo.acontecimientos.isEmpty()) {
                            EstadoVacio(
                                titulo = "Catálogo en revisión",
                                mensaje = "Todavía no hay acontecimientos autorizados para publicación.",
                            )
                        } else {
                            val resultados =
                                remember(actual.catalogo, consulta, territorio, acontecimientoId) {
                                    actual.catalogo
                                        .buscar(FiltroMemoria(texto = consulta, territorio = territorio))
                                        .filter { acontecimientoId.isEmpty() || it.id.valor == acontecimientoId }
                                }
                            if (resultados.isEmpty()) Text("No se encontraron acontecimientos.")
                            LazyColumn(
                                state = estadoLista,
                                modifier = Modifier.weight(1f),
                                contentPadding =
                                    androidx.compose.foundation.layout
                                        .PaddingValues(bottom = 88.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(resultados, key = { it.id.valor }) { evento ->
                                    Column {
                                        Text(evento.fecha.etiqueta, style = MaterialTheme.typography.labelMedium)
                                        Text(evento.titulo, style = MaterialTheme.typography.titleMedium)
                                        val clave =
                                            ClaveContenidoMemoria(evento.id, TipoContenidoMemoria.ACONTECIMIENTO)
                                        val marcado = progreso?.marcadores?.any { it.contenido == clave } == true
                                        val explorado = progreso?.exploraciones?.any { it.contenido == clave } == true
                                        BotonCampus(
                                            texto = if (marcado) "Quitar de favoritos" else "Guardar en favoritos",
                                            onClick = {
                                                actualizar {
                                                    progresoLocal.marcar(
                                                        clave,
                                                        !marcado,
                                                        System.currentTimeMillis(),
                                                    )
                                                }
                                            },
                                            tipo = TipoBoton.TEXTO,
                                            habilitado = progreso != null && !ocupado,
                                        )
                                        BotonCampus(
                                            texto = if (explorado) "Explorado" else "Marcar como explorado",
                                            onClick = {
                                                actualizar { progresoLocal.explorar(clave, System.currentTimeMillis()) }
                                            },
                                            tipo = TipoBoton.TEXTO,
                                            habilitado = progreso != null && !ocupado && !explorado,
                                        )
                                        BotonCampus(
                                            texto = "Ver detalle histórico",
                                            onClick = { alAbrirDetalle(evento.id) },
                                            modifier =
                                                Modifier.fillMaxWidth().testTag(
                                                    "memoria_abrir_detalle_${evento.id.valor}",
                                                ),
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
