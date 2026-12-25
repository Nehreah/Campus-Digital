package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PantallaRutasMemoria(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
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
                ContenidoRutasMemoria(
                    actual.catalogo,
                    alVolver,
                    alAbrirDetalle,
                    actual.aviso,
                )
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver)
                    EncabezadoMemoria("Rutas temáticas", "Recorridos de consulta libre")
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

@Composable
fun ContenidoRutasMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    aviso: String? = null,
) {
    val rutas = remember(catalogo) { catalogo.rutasTematicas() }
    var seleccion by rememberSaveable { mutableStateOf("") }
    val ruta = rutas.firstOrNull { it.concepto.id.valor == seleccion }
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize().testTag("memoria_rutas_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "inicio") {
            VolverMemoria(alVolver)
            EncabezadoMemoria("Rutas temáticas", "Recorridos de consulta libre")
            Text(
                "Elige cualquier tema y paso. La agrupación no demuestra relaciones causales. No se guarda un historial de tus temas ni se crea un perfil.",
            )
            aviso?.let { Text(it) }
            if (rutas.isEmpty()) {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "No hay rutas históricas con contenido autorizado en esta versión. Los capítulos generales de Lecturas siguen disponibles.",
                )
            }
        }
        items(rutas, key = { "ruta_${it.concepto.id.valor}" }) { dato ->
            TarjetaMemoria {
                Text(dato.concepto.titulo, style = MaterialTheme.typography.titleMedium)
                Text("${dato.pasos.size} pasos documentados")
                AccionMemoria(
                    if (ruta ==
                        dato
                    ) {
                        "Cerrar recorrido"
                    } else {
                        "Abrir recorrido"
                    },
                    {
                        seleccion =
                            if (ruta ==
                                dato
                            ) {
                                ""
                            } else {
                                dato.concepto.id.valor
                            }
                    },
                    Modifier.fillMaxWidth().testTag("memoria_ruta_${dato.concepto.id.valor}"),
                )
                if (ruta == dato) {
                    Text(dato.concepto.definicion)
                    Text(dato.fuente.referenciaApa, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        ruta?.let { abierta ->
            items(abierta.pasos, key = { "paso_${it.evento.id.valor}_${it.afirmacion.afirmacion.id.valor}" }) { paso ->
                TarjetaMemoria {
                    Text(paso.evento.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(paso.evento.fecha.etiqueta)
                    Text("Vínculo temático: ${paso.vinculo.explicacion}")
                    Text(etiquetaAfirmacion(paso.afirmacion.afirmacion.tipo))
                    Text(paso.afirmacion.afirmacion.texto)
                    paso.afirmacion.evidencias.forEach { e ->
                        Text(
                            "${etiquetaEvidencia(
                                e.evidencia.papel,
                            )} · ${e.evidencia.localizador} · ${e.fuente.referenciaApa}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    AccionMemoria(
                        "Consultar acontecimiento",
                        {
                            alAbrirDetalle(paso.evento.id)
                        },
                        Modifier.fillMaxWidth().testTag(
                            "memoria_ruta_evento_${paso.evento.id.valor}_${paso.afirmacion.afirmacion.id.valor}",
                        ),
                    )
                }
            }
            item(key = "reflexion_${abierta.concepto.id.valor}") {
                TarjetaMemoria {
                    ReflexionTemporalMemoria(
                        "¿Qué aporta esta agrupación y qué no permite concluir?",
                        abierta.concepto.id.valor,
                    )
                }
            }
        }
    }
}

@Composable
fun PantallaLecturasMemoria(
    progresoLocal: RepositorioProgresoMemoria,
    alVolver: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var habilitar by remember { mutableStateOf(false) }

    fun actualizar(accion: suspend () -> Unit = {}) {
        if (ocupado) return
        ocupado = true
        scope.launch {
            try {
                accion()
                progreso = progresoLocal.obtener()
                error = false
            } catch (
                e: CancellationException,
            ) {
                throw e
            } catch (_: Exception) {
                error = true
            } finally {
                ocupado = false
            }
        }
    }
    TemaMemoria {
        ContenidoLecturasMemoria(
            alVolver,
            habilitar,
            { activo ->
                habilitar = activo
                if (activo) actualizar()
            },
            progreso
                ?.exploraciones
                .orEmpty()
                .filter {
                    it.contenido.tipo == TipoContenidoMemoria.LECTURA
                }.map { it.contenido.id }
                .toSet(),
            habilitar && progreso != null && !ocupado && !error,
            { id ->
                if (habilitar && capitulosLecturaMemoria.any { it.id == id }) {
                    actualizar {
                        progresoLocal.explorar(
                            ClaveContenidoMemoria(id, TipoContenidoMemoria.LECTURA),
                            System.currentTimeMillis(),
                        )
                    }
                }
            },
            error && habilitar,
            { actualizar() },
        )
    }
}

@Composable
fun ContenidoLecturasMemoria(
    alVolver: () -> Unit,
    habilitar: Boolean = false,
    alHabilitar: (Boolean) -> Unit = {},
    leidos: Set<IdMemoria> = emptySet(),
    permiteMarcar: Boolean = false,
    alMarcar: (IdMemoria) -> Unit = {},
    error: Boolean = false,
    reintentar: () -> Unit = {},
) {
    var seleccion by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize().testTag("memoria_lecturas_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "inicio") {
            VolverMemoria(alVolver)
            EncabezadoMemoria("Lecturas", "Herramientas de lectura crítica")
            Text(
                "Orientaciones generales de estudio. Puedes abrir cualquier capítulo sin completar los anteriores. No son resultados del manuscrito.",
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Progreso opcional", Modifier.weight(1f))
                Switch(
                    checked = habilitar,
                    onCheckedChange = alHabilitar,
                    modifier =
                        Modifier.testTag("memoria_lecturas_progreso").semantics {
                            contentDescription =
                                "Progreso opcional"
                        },
                )
            }
            Text(
                "Activarlo permite marcar capítulos generales como leídos. No guarda respuestas. Desactivarlo no borra marcas anteriores; puedes borrar el progreso en Pasaporte.",
            )
            if (error) {
                Text("No se pudo consultar el progreso local. La lectura sigue disponible.")
                BotonCampus(
                    texto = "Reintentar progreso",
                    onClick = reintentar,
                    tipo = TipoBoton.TEXTO,
                )
            }
        }
        items(capitulosLecturaMemoria, key = { it.id.valor }) { cap ->
            TarjetaMemoria {
                Text(cap.titulo, style = MaterialTheme.typography.titleMedium)
                AccionMemoria(
                    if (seleccion ==
                        cap.id.valor
                    ) {
                        "Cerrar capítulo"
                    } else {
                        "Leer capítulo"
                    },
                    {
                        seleccion =
                            if (seleccion ==
                                cap.id.valor
                            ) {
                                ""
                            } else {
                                cap.id.valor
                            }
                    },
                    Modifier.fillMaxWidth().testTag("memoria_lectura_${cap.id.valor}"),
                )
                if (seleccion == cap.id.valor) {
                    Text(cap.texto)
                    ReflexionTemporalMemoria(cap.pregunta, cap.id.valor)
                    if (habilitar) {
                        AccionMemoria(
                            if (cap.id in
                                leidos
                            ) {
                                "Leído"
                            } else {
                                "Marcar como leído"
                            },
                            { alMarcar(cap.id) },
                            Modifier.fillMaxWidth().testTag("memoria_lectura_marcar_${cap.id.valor}"),
                            permiteMarcar && cap.id !in leidos,
                        )
                    }
                }
            }
        }
    }
}

/** No saveable, no base de datos, no registro ni envío. Se descarta al salir de composición. */
@Composable
private fun ReflexionTemporalMemoria(
    pregunta: String,
    clave: String,
) {
    var nota by remember(clave) { mutableStateOf("") }
    Text("Reflexión opcional", style = MaterialTheme.typography.titleMedium)
    Text(pregunta)
    Text(
        "Puedes reflexionar sin escribir. La nota es temporal y puede perderse al cerrar el capítulo, desplazarte o salir. Evita datos personales; el teclado del dispositivo puede tener sus propias políticas.",
    )
    OutlinedTextField(
        value = nota,
        onValueChange = { nota = it.take(2000) },
        label = { Text("Nota temporal") },
        modifier = Modifier.fillMaxWidth().testTag("memoria_reflexion"),
        minLines = 3,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Text),
    )
    BotonCampus(
        texto = "Borrar nota",
        onClick = { nota = "" },
        tipo = TipoBoton.TEXTO,
        habilitado = nota.isNotEmpty(),
    )
}
