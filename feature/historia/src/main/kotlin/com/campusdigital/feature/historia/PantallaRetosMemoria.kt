package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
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
        } catch (
            e: CancellationException,
        ) {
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
                            it.name to
                                iniciarJuegoAdicionalMemoria(
                                    c,
                                    it,
                                    1,
                                ).sesion.tarjetas.size
                        } +
                        JuegoMemoriaII.entries.associate {
                            it.name to
                                iniciarJuegoCriticoMemoria(
                                    c,
                                    it,
                                    1,
                                ).sesion.tarjetas.size
                        }
                }
            }
    }
    val modoPractica = ModoPracticaMemoria.entries.firstOrNull { it.name == practica }
    if (modoPractica != null) {
        androidx.activity.compose.BackHandler { practica = null }
        PantallaPracticaMemoria(modoPractica, progresoLocal, modoPractica in terminadas, { recargar++ }, {
            practica =
                null
        })
        return
    }
    var reto by androidx.compose.runtime.saveable
        .rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = reto != null) { reto = null }
    when (reto) {
        "huellas" -> PantallaHuellasRetosMemoria({ reto = null }, alAbrirDetalle)
        "detective" -> PantallaDetectiveMemoria({ reto = null }, alAbrirDetalle, repo)
        "conexiones" -> PantallaConexionesMemoria({ reto = null }, alAbrirDetalle, repo)
        in JuegoMemoriaI.entries.map { it.name } ->
            PantallaJuegoAdicionalMemoria(JuegoMemoriaI.valueOf(reto!!), {
                reto =
                    null
            }, alAbrirDetalle, repo)
        in JuegoMemoriaII.entries.map { it.name } ->
            PantallaJuegoCriticoMemoria(JuegoMemoriaII.valueOf(reto!!), {
                reto =
                    null
            }, alAbrirDetalle, repo)
        else ->
            TemaMemoria {
                LazyColumn(
                    Modifier.fillMaxSize().testTag("memoria_retos_menu"),
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        VolverMemoria(alVolver)
                        EncabezadoMemoria("Retos", "Aprendizaje sin penalizaciones")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                verPracticas,
                                {
                                    verPracticas = true
                                },
                                label = {
                                    Text("Práctica")
                                },
                                colors =
                                    FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                modifier = Modifier.testTag("memoria_retos_practica"),
                            )
                            FilterChip(
                                !verPracticas,
                                {
                                    verPracticas = false
                                },
                                label = {
                                    Text("Historia")
                                },
                                colors =
                                    FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                modifier = Modifier.testTag("memoria_retos_historia"),
                            )
                        }
                        if (catalogo?.revisionContenido ==
                            REVISION_TEMPORAL_MEMORIA
                        ) {
                            Text("Catálogo y retos históricos temporales: requieren revisión individual.")
                        }
                        if (verPracticas) {
                            Text("18 ejercicios metodológicos sin conexión. No contienen relatos históricos.")
                            if (registro != null) Text("${terminadas.size} de 9 prácticas registradas en tu Pasaporte.")
                            if (errorRegistro) Text("Progreso no disponible. Puedes practicar.")
                        } else {
                            when (estado) {
                                EstadoCatalogoMemoria.Cargando -> Text("Consultando catálogo local…")
                                is EstadoCatalogoMemoria.Error ->
                                    Text(
                                        "Catálogo no disponible. La práctica sigue disponible.",
                                    )
                                is EstadoCatalogoMemoria.Disponible ->
                                    Text(
                                        disponibles?.let {
                                            "${it.count { entrada ->
                                                entrada.value > 0
                                            }} de 9 retos históricos con contenido. Los demás requieren revisión editorial."
                                        }
                                            ?: "Comprobando los bancos de retos…",
                                    )
                            }
                        }
                    }
                    if (verPracticas) {
                        items(
                            ModoPracticaMemoria.entries.size,
                            key = { "practica_" + ModoPracticaMemoria.entries[it].name },
                        ) { i ->
                            val modo = ModoPracticaMemoria.entries[i]
                            TarjetaMemoria {
                                Text(modo.titulo)
                                if (modo in terminadas) Text("Finalización registrada")
                                AccionMemoria(
                                    "Practicar ${modo.titulo}",
                                    { practica = modo.name },
                                    Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        item {
                            TarjetaMemoria {
                                Text("Huellas del tiempo")
                                Text("Ordena acontecimientos documentados.")
                                EstadoRetoHistorico(disponibles?.get("huellas"))
                                AccionMemoria("Abrir Huellas del tiempo", {
                                    reto =
                                        "huellas"
                                }, Modifier.fillMaxWidth())
                            }
                        }
                        item {
                            TarjetaMemoria {
                                Text("Detective de archivo")
                                Text("Identifica acontecimientos mediante pistas documentales.")
                                EstadoRetoHistorico(disponibles?.get("detective"))
                                AccionMemoria("Abrir Detective de archivo", {
                                    reto =
                                        "detective"
                                }, Modifier.fillMaxWidth())
                            }
                        }
                        item {
                            TarjetaMemoria {
                                Text("Conexiones vivas")
                                Text("Relaciona conceptos y acontecimientos con evidencia.")
                                EstadoRetoHistorico(disponibles?.get("conexiones"))
                                AccionMemoria("Abrir Conexiones vivas", {
                                    reto =
                                        "conexiones"
                                }, Modifier.fillMaxWidth())
                            }
                        }
                        items(JuegoMemoriaI.entries.size, key = { JuegoMemoriaI.entries[it].name }) { i ->
                            val modo = JuegoMemoriaI.entries[i]
                            TarjetaMemoria {
                                Text(modo.titulo)
                                Text(modo.descripcion)
                                EstadoRetoHistorico(disponibles?.get(modo.name))
                                AccionMemoria("Abrir ${modo.titulo}", {
                                    reto =
                                        modo.name
                                }, Modifier.fillMaxWidth())
                            }
                        }
                        items(JuegoMemoriaII.entries.size, key = { JuegoMemoriaII.entries[it].name }) { i ->
                            val modo = JuegoMemoriaII.entries[i]
                            TarjetaMemoria {
                                Text(modo.titulo)
                                Text(modo.descripcion)
                                EstadoRetoHistorico(disponibles?.get(modo.name))
                                AccionMemoria("Abrir ${modo.titulo}", {
                                    reto =
                                        modo.name
                                }, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun EstadoRetoHistorico(cantidad: Int?) {
    Text(
        when {
            cantidad == null -> "Sin comprobar"
            cantidad == 0 -> "Pendiente de contenido autorizado"
            else -> "Disponible sin conexión"
        },
    )
}
