package com.campusdigital.feature.historia

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.model.memoria.*

@Composable
fun PantallaBibliotecaMemoria(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    fuenteInicial: IdMemoria? = null,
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
                ContenidoBibliotecaMemoria(
                    actual.catalogo,
                    alVolver,
                    alAbrirDetalle,
                    fuenteInicial,
                    actual.aviso,
                )
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver)
                    EncabezadoMemoria("Biblioteca", "Consulta local")
                    when (actual) {
                        EstadoCatalogoMemoria.Cargando ->
                            AvisoMemoria(
                                EstadoVisualMemoria.CARGANDO,
                                "Consultando las fuentes locales.",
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
fun ContenidoBibliotecaMemoria(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    fuenteInicial: IdMemoria? = null,
    aviso: String? = null,
) {
    val contexto = LocalContext.current
    val portapapeles = LocalClipboardManager.current
    var consulta by rememberSaveable { mutableStateOf("") }
    var autor by rememberSaveable { mutableStateOf("") }
    var anio by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf("") }
    var territorio by rememberSaveable { mutableStateOf("") }
    var fuente by rememberSaveable(fuenteInicial?.valor) { mutableStateOf(fuenteInicial?.valor.orEmpty()) }
    var expandida by rememberSaveable { mutableStateOf(fuenteInicial?.valor.orEmpty()) }
    var mensaje by remember { mutableStateOf("") }
    var enlacePendiente by remember { mutableStateOf<EnlaceBiblioteca?>(null) }
    val lista = rememberLazyListState()
    val indice = remember(catalogo) { catalogo.biblioteca() }
    val filtros =
        FiltroBiblioteca(
            consulta,
            autor,
            anio.toIntOrNull()?.takeIf { it in 1..9999 },
            anio == "sin_anio",
            TipoFuente.entries.firstOrNull { it.name == tipo },
            TerritorioMemoria.entries.firstOrNull {
                it.name ==
                    territorio
            },
            fuente.takeIf { it.isNotBlank() }?.let { runCatching { IdMemoria(it) }.getOrNull() },
        )
    val resultados = remember(indice, filtros) { indice.filtrarBiblioteca(filtros) }
    val anios =
        remember(indice) {
            listOf("") +
                indice
                    .mapNotNull { it.fuente.anio }
                    .distinct()
                    .sortedDescending()
                    .map(Int::toString) +
                if (indice.any { it.fuente.anio == null }) listOf("sin_anio") else emptyList()
        }
    LazyColumn(
        state = lista,
        modifier = Modifier.fillMaxSize().testTag("memoria_biblioteca_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "inicio") {
            VolverMemoria(alVolver, "Volver")
            EncabezadoMemoria("Biblioteca", "Fuentes, referencias y vínculos documentales")
            aviso?.let { Text(it) }
        }
        item(key = "filtros") {
            TarjetaMemoria {
                Text("Buscar y filtrar", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(consulta, {
                    consulta = it.take(256)
                    fuente = ""
                }, modifier = Modifier.fillMaxWidth().testTag("memoria_biblioteca_busqueda"), label = {
                    Text("Título, referencia o acontecimiento")
                }, singleLine = true)
                OutlinedTextField(
                    autor,
                    {
                        autor = it.take(128)
                        fuente = ""
                    },
                    modifier =
                        Modifier.fillMaxWidth().testTag(
                            "memoria_biblioteca_autor",
                        ),
                    label = { Text("Autor") },
                    singleLine = true,
                )
                SelectorBiblioteca("Año", anio, anios, {
                    when (it) {
                        "" -> "Todos"
                        "sin_anio" -> "Sin año registrado"
                        else -> it
                    }
                }, {
                    anio =
                        it
                    ; fuente = ""
                }, "anio")
                SelectorBiblioteca("Tipo", tipo, listOf("") + TipoFuente.entries.map { it.name }, { t ->
                    TipoFuente.entries
                        .firstOrNull {
                            it.name ==
                                t
                        }?.let(::etiquetaTipoFuente)
                        ?: "Todos"
                }, {
                    tipo = it
                    fuente = ""
                }, "tipo")
                SelectorBiblioteca(
                    "Territorio",
                    territorio,
                    listOf(
                        "",
                    ) + TerritorioMemoria.entries.map { it.name },
                    { t ->
                        TerritorioMemoria.entries
                            .firstOrNull {
                                it.name ==
                                    t
                            }?.let(::nombreTerritorioMemoria)
                            ?: "Todos"
                    },
                    {
                        territorio = it
                        fuente = ""
                    },
                    "territorio",
                )
                Text(
                    "El territorio corresponde a los acontecimientos vinculados, no al lugar de publicación.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (fuente.isNotEmpty()) Text("Referencia seleccionada desde el detalle histórico")
                BotonCampus(
                    texto = "Limpiar filtros",
                    onClick = {
                        consulta = ""
                        autor = ""
                        anio = ""
                        tipo = ""
                        territorio = ""
                        fuente = ""
                        expandida = ""
                        mensaje =
                            ""
                    },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_biblioteca_limpiar"),
                )
            }
        }
        item(key = "estado") {
            Text(
                "${resultados.size} de ${indice.size} fuentes",
                Modifier
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                    }.testTag("memoria_biblioteca_total"),
            )
            if (mensaje.isNotEmpty()) Text(mensaje, Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            if (indice.isEmpty()) {
                AvisoMemoria(EstadoVisualMemoria.VACIO, "Todavía no hay fuentes autorizadas para publicación.")
            } else if (resultados.isEmpty()) {
                AvisoMemoria(EstadoVisualMemoria.SIN_RESULTADOS, "Ninguna fuente coincide con los filtros.")
            }
        }
        items(resultados, key = { "fuente_${it.fuente.id.valor}" }) { ficha ->
            TarjetaMemoria {
                val s = ficha.fuente
                Text(s.titulo, style = MaterialTheme.typography.titleLarge)
                Text(s.autores.joinToString("; ").ifBlank { "Autoría no registrada" })
                Text("${etiquetaTipoFuente(s.tipo)} · ${s.anio?.toString() ?: "Sin año registrado"}")
                s.publicacion?.let { Text(it) }
                Text(s.referenciaApa)
                BotonCampus(
                    texto = "Copiar referencia APA",
                    onClick = {
                        portapapeles.setText(AnnotatedString(s.referenciaApa))
                        mensaje = "Referencia APA copiada."
                    },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_biblioteca_copiar_${s.id.valor}"),
                )
                s.doi?.let { Text("DOI: $it") }
                if (s.notaAcceso.isNotBlank()) Text(s.notaAcceso)
                val enlace = enlaceBiblioteca(s)
                if (enlace != null) {
                    Text("Dominio original: ${enlace.dominio} · HTTPS", style = MaterialTheme.typography.bodySmall)
                    AccionMemoria("Abrir fuente original", {
                        enlacePendiente = enlace
                    }, Modifier.fillMaxWidth().testTag("memoria_biblioteca_enlace_${s.id.valor}"))
                } else {
                    Text("Sin enlace HTTPS original disponible.", style = MaterialTheme.typography.bodySmall)
                }
                val abierta = expandida == s.id.valor
                FiltroMemoria(
                    if (abierta) "Ocultar vínculos documentales" else "Ver vínculos documentales",
                    abierta,
                    { expandida = if (abierta) "" else s.id.valor },
                    Modifier.testTag("memoria_biblioteca_expandir_${s.id.valor}"),
                )
                if (abierta) {
                    Text(
                        "Afirmaciones del catálogo vinculadas a esta fuente",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "No son una síntesis integral de la publicación ni una transcripción del original.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (ficha.vinculos.isEmpty()) Text("No hay afirmaciones públicas vinculadas.")
                    ficha.vinculos.groupBy { it.evento.id }.values.forEach { vinculos ->
                        val evento = vinculos.first().evento
                        Text(evento.titulo, style = MaterialTheme.typography.titleSmall)
                        EtiquetaMemoria(nombreTerritorioMemoria(evento.territorio), TipoEtiquetaMemoria.TERRITORIO)
                        vinculos.forEach { v ->
                            Text(etiquetaAfirmacion(v.afirmacion.tipo), style = MaterialTheme.typography.labelMedium)
                            Text(v.afirmacion.texto)
                            Text(
                                "${etiquetaEvidencia(v.evidencia.papel)} · ${v.evidencia.localizador}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        AccionMemoria(
                            "Abrir acontecimiento",
                            {
                                alAbrirDetalle(evento.id)
                            },
                            Modifier.fillMaxWidth().testTag(
                                "memoria_biblioteca_evento_${s.id.valor}_${evento.id.valor}",
                            ),
                        )
                    }
                }
            }
        }
    }
    enlacePendiente?.let { enlace ->
        AlertDialog(
            onDismissRequest = { enlacePendiente = null },
            title = { Text("Abrir fuente externa") },
            text = {
                Text(
                    "Se abrirá ${enlace.dominio} mediante una aplicación externa. Puede requerir conexión y tener sus propias condiciones de acceso.",
                )
            },
            confirmButton = {
                BotonCampus(
                    texto = "Abrir",
                    onClick = {
                        enlacePendiente = null
                        try {
                            contexto.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(enlace.url),
                                ).addCategory(Intent.CATEGORY_BROWSABLE),
                            )
                        } catch (
                            _: ActivityNotFoundException,
                        ) {
                            mensaje = "No hay una aplicación disponible para abrir el enlace."
                        } catch (
                            _: SecurityException,
                        ) {
                            mensaje = "No se pudo abrir el enlace."
                        }
                    },
                    tipo = TipoBoton.TEXTO,
                )
            },
            dismissButton = {
                BotonCampus(
                    texto = "Cancelar",
                    onClick = { enlacePendiente = null },
                    tipo = TipoBoton.TEXTO,
                )
            },
        )
    }
}

@Composable
private fun SelectorBiblioteca(
    titulo: String,
    actual: String,
    opciones: List<String>,
    etiqueta: (String) -> String,
    elegir: (String) -> Unit,
    tag: String,
) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        BotonCampus(
            texto = "$titulo: ${etiqueta(actual)}",
            onClick = { abierto = true },
            tipo = TipoBoton.SECUNDARIO,
            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_biblioteca_$tag"),
        )
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEachIndexed { i, opcion ->
                DropdownMenuItem(text = { Text(etiqueta(opcion)) }, onClick = {
                    elegir(opcion)
                    abierto =
                        false
                }, modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_biblioteca_${tag}_$i"))
            }
        }
    }
}
