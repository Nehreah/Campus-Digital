package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun PantallaPasaporteMemoria(
    progresoLocal: RepositorioProgresoMemoria,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    alAbrirLecturas: () -> Unit,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repo = repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repo.estado.collectAsState()
    val catalogo = (estado as? EstadoCatalogoMemoria.Disponible)?.catalogo
    val disponibles = remember(catalogo) { piezasDisponiblesArchivo(catalogo) }
    val scope = rememberCoroutineScope()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var confirmar by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }

    fun actualizar(accion: suspend () -> Unit = {}) {
        if (ocupado) return
        ocupado = true
        aviso = null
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
                progreso = null
                error = true
            } finally {
                ocupado = false
            }
        }
    }
    LaunchedEffect(repo) { repo.cargar() }
    LaunchedEffect(progresoLocal) { actualizar() }
    TemaMemoria {
        val archivo = progreso?.let { construirArchivoVivo(disponibles, it) }
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("memoria_pasaporte_lista"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "inicio") {
                VolverMemoria(alVolver)
                EncabezadoMemoria("Pasaporte", "Archivo vivo · Progreso privado")
                Text(
                    "Los hallazgos se registran únicamente al marcar un acontecimiento como explorado o un capítulo como leído. Los favoritos no cuentan como hallazgos. Todo el contenido sigue libre, sin sellos ni requisitos.",
                )
                Text(
                    "No se guardan respuestas ni se comparan resultados. También puedes registrar voluntariamente la finalización de prácticas. El respaldo cifrado de Perfil incluye este progreso.",
                )
                if (estado is EstadoCatalogoMemoria.Cargando) Text("Consultando el catálogo local…")
                if (estado is EstadoCatalogoMemoria.Error) {
                    Text(
                        "El catálogo no está disponible. Las piezas históricas no se muestran; puedes consultar las lecturas y borrar tu progreso.",
                    )
                    BotonCampus(
                        texto = "Reintentar catálogo",
                        onClick = { scope.launch { repo.cargar() } },
                        tipo = TipoBoton.TEXTO,
                    )
                }
                if (error) {
                    Text("No se pudo acceder al progreso local.")
                    BotonCampus(
                        texto = "Reintentar progreso",
                        onClick = { actualizar() },
                        tipo = TipoBoton.TEXTO,
                        habilitado = !ocupado,
                    )
                } else if (ocupado) {
                    CircularProgressIndicator()
                }
                aviso?.let { Text(it) }
                AccionMemoria("Ir a Lecturas", alAbrirLecturas, Modifier.fillMaxWidth())
            }
            if (progreso != null) {
                item(key = "practicas") {
                    val practicas = practicasTerminadas(progreso)
                    TarjetaMemoria {
                        Text("Prácticas metodológicas", style = MaterialTheme.typography.titleLarge)
                        Text("${practicas.size} de 9 finalizaciones registradas")
                        practicas.forEach { Text(it.titulo) }
                        Text("No representan hallazgos históricos ni calificaciones.")
                    }
                }
            }
            if (archivo != null) {
                for (tipo in TipoContenidoMemoria.entries) {
                    val piezas = archivo.piezas.filter { it.pieza.clave.tipo == tipo }
                    item(key = "grupo_${tipo.name}") {
                        Text(
                            if (tipo ==
                                TipoContenidoMemoria.ACONTECIMIENTO
                            ) {
                                "Acontecimientos"
                            } else {
                                "Lecturas"
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (piezas.isEmpty()) Text("Todavía no hay piezas registradas de este tipo.")
                    }
                    items(piezas, key = { "pieza_${tipo.name}_${it.pieza.clave.id.valor}" }) { pieza ->
                        TarjetaMemoria {
                            Text(pieza.pieza.titulo, style = MaterialTheme.typography.titleMedium)
                            Text(pieza.pieza.contexto)
                            if (pieza.hallazgo) {
                                Text(
                                    if (tipo ==
                                        TipoContenidoMemoria.LECTURA
                                    ) {
                                        "Lectura registrada"
                                    } else {
                                        "Hallazgo registrado"
                                    },
                                )
                            }
                            if (pieza.favorita) Text("Favorito")
                            AccionMemoria(
                                if (tipo ==
                                    TipoContenidoMemoria.LECTURA
                                ) {
                                    "Consultar lecturas"
                                } else {
                                    "Consultar acontecimiento"
                                },
                                {
                                    if (tipo ==
                                        TipoContenidoMemoria.LECTURA
                                    ) {
                                        alAbrirLecturas()
                                    } else {
                                        alAbrirDetalle(pieza.pieza.clave.id)
                                    }
                                },
                                Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                item(key = "sellos") {
                    Text("Sellos opcionales", style = MaterialTheme.typography.titleLarge)
                    Text("Recuerdos privados de acciones de consulta, no calificaciones. No desbloquean contenido.")
                }
                items(archivo.sellos, key = { it.criterio.id.valor }) { sello ->
                    TarjetaMemoria {
                        Text(sello.criterio.titulo, style = MaterialTheme.typography.titleMedium)
                        Text(sello.criterio.descripcion)
                        Text(
                            when {
                                sello.obtenido -> "Registrado"
                                sello.elegible -> "Disponible para registrar"
                                else -> "Sin registrar"
                            },
                        )
                        if (sello.elegible) {
                            AccionMemoria("Registrar sello", {
                                actualizar {
                                    aviso =
                                        if (reclamarSelloArchivo(
                                                progresoLocal,
                                                disponibles,
                                                sello.criterio.id,
                                                System.currentTimeMillis(),
                                            )
                                        ) {
                                            "Sello registrado."
                                        } else {
                                            "No hay un sello nuevo disponible."
                                        }
                                }
                            }, Modifier.fillMaxWidth().testTag("memoria_sello_${sello.criterio.id.valor}"), !ocupado)
                        }
                    }
                }
            }
            item(key = "borrar") {
                BotonCampus(
                    texto = "Borrar progreso de Memoria",
                    onClick = { confirmar = true },
                    tipo = TipoBoton.TEXTO,
                    habilitado = !ocupado && progreso != null,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("memoria_pasaporte_borrar"),
                )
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
