package com.campusdigital.feature.historia

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.campus.MapaHistoricoCampus
import com.campusdigital.feature.campus.PuntoHistoricoCampus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

@Composable
fun PantallaArchivoVisual(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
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
                ContenidoArchivoVisual(
                    actual.catalogo,
                    alVolver,
                    alAbrirDetalle,
                    modifier,
                    aviso = actual.aviso,
                )
            else ->
                Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver)
                    EncabezadoMemoria("Archivo visual", "Lugares y fotografías documentados")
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
fun ContenidoArchivoVisual(
    catalogo: CatalogoMemoria,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    modifier: Modifier = Modifier,
    pares: List<ParVisualRevisado> = paresVisualesPublicados,
    aviso: String? = null,
) {
    val sitios = remember(catalogo) { catalogo.lugaresHistoricos() }
    val comparaciones = remember(catalogo, pares) { catalogo.comparacionesVisuales(pares) }
    var territorio by rememberSaveable { mutableStateOf("") }
    var seleccionado by rememberSaveable { mutableStateOf("") }
    var mostrarMapa by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()
    val visibles = sitios.filter { territorio.isEmpty() || it.lugar.territorio.name == territorio }
    val elegido = visibles.firstOrNull { it.lugar.id.valor == seleccionado }
    val puntos =
        visibles.mapNotNull { s ->
            s.coordenada?.let { PuntoHistoricoCampus(s.lugar.id.valor, it.latitud, it.longitud) }
        }
    LazyColumn(
        modifier.fillMaxSize().testTag("memoria_archivo_lista"),
        state = lista,
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "encabezado") {
            VolverMemoria(alVolver)
            EncabezadoMemoria("Archivo visual", "Mapa histórico e índice de lugares")
            aviso?.let { Text(it) }
            Text(
                "Exploración libre. No necesita permisos de ubicación ni visitas presenciales. Las coordenadas corresponden a lugares públicos documentados, no a posiciones de personas.",
            )
        }
        item(key = "filtros") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(
                    territorio.isEmpty(),
                    {
                        territorio = ""
                        seleccionado = ""
                    },
                    label = {
                        Text("Todos los territorios")
                    },
                    colors =
                        FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                )
                TerritorioMemoria.entries.forEach { t ->
                    FilterChip(
                        territorio == t.name,
                        {
                            territorio = t.name
                            seleccionado =
                                ""
                        },
                        label = {
                            Text(nombreTerritorioMemoria(t))
                        },
                        colors =
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                    )
                }
                BotonCampus(
                    texto = if (mostrarMapa) "Ocultar mapa del campus" else "Mostrar mapa del campus",
                    onClick = { mostrarMapa = !mostrarMapa },
                    tipo = TipoBoton.SECUNDARIO,
                    habilitado = puntos.isNotEmpty(),
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_archivo_mapa"),
                )
                if (mostrarMapa &&
                    puntos.isNotEmpty()
                ) {
                    MapaHistoricoCampus(
                        puntos,
                        elegido?.lugar?.id?.valor,
                        { seleccionado = it },
                        Modifier.fillMaxWidth(),
                    )
                }
                if (puntos.isEmpty()) Text("No hay coordenadas públicas disponibles en este filtro.")
            }
        }
        if (elegido != null && mostrarMapa) item(key = "seleccion") { FichaLugarHistorico(elegido, alAbrirDetalle) }
        item(key = "indice") {
            Text("Índice de lugares (${visibles.size})", style = MaterialTheme.typography.titleLarge)
            if (visibles.isEmpty()) Text("No hay lugares históricos autorizados para este filtro.")
        }
        items(visibles, key = { "lugar_${it.lugar.id.valor}" }) { s ->
            TarjetaMemoria {
                Text(s.lugar.nombre, style = MaterialTheme.typography.titleMedium)
                Text(nombreTerritorioMemoria(s.lugar.territorio))
                Text(if (s.coordenada == null) "Sin coordenadas publicadas" else "Coordenadas documentadas")
                BotonCampus(
                    texto = if (seleccionado == s.lugar.id.valor) "Cerrar ficha" else "Consultar lugar",
                    onClick = { seleccionado = if (seleccionado == s.lugar.id.valor) "" else s.lugar.id.valor },
                    tipo = TipoBoton.SECUNDARIO,
                    modifier = Modifier.sizeIn(minHeight = 48.dp).testTag("memoria_lugar_${s.lugar.id.valor}"),
                )
                if (seleccionado == s.lugar.id.valor) FichaLugarHistorico(s, alAbrirDetalle, mostrarNombre = false)
            }
        }
        item(key = "comparaciones") {
            Text("Antes y después", style = MaterialTheme.typography.titleLarge)
            Text("Solo comparaciones explícitamente revisadas. La cartografía actual no representa el pasado.")
        }
        val paresVisibles = comparaciones.filter { c -> visibles.any { it.lugar.id == c.lugar.lugar.id } }
        if (paresVisibles.isEmpty()) {
            item(key = "sin_pares") {
                Text("No hay comparaciones fotográficas autorizadas para este filtro.")
            }
        }
        items(paresVisibles, key = { "par_${it.par.id.valor}" }) { c ->
            TarjetaMemoria {
                Text(c.lugar.lugar.nombre, style = MaterialTheme.typography.titleMedium)
                Text(c.par.fundamento)
                Text("${c.fuente.referenciaApa} · ${c.par.localizador}")
                FotoHistorica("Antes · ${c.par.anioAntes}", c.antes)
                FotoHistorica("Después · ${c.par.anioDespues}", c.despues)
            }
        }
    }
}

@Composable
private fun FichaLugarHistorico(
    s: LugarHistorico,
    alAbrirDetalle: (IdMemoria) -> Unit,
    mostrarNombre: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (mostrarNombre) Text(s.lugar.nombre, style = MaterialTheme.typography.titleMedium)
        Text(s.lugar.descripcion)
        s.coordenada?.let { Text("Latitud: ${it.latitud} · Longitud: ${it.longitud}") }
        Text(s.fuente.referenciaApa)
        s.eventos.forEach { e ->
            BotonCampus(
                texto = "${e.fecha.etiqueta} · ${e.titulo}",
                onClick = { alAbrirDetalle(e.id) },
                tipo = TipoBoton.TEXTO,
                modifier = Modifier.sizeIn(minHeight = 48.dp),
            )
        }
    }
}

/** Solo assets estáticos WebP aprobados, limitados y comprobados antes de decodificar. */
@Composable
private fun FotoHistorica(
    etiqueta: String,
    dato: MedioDetalle,
) {
    val m = dato.medio
    val contexto = LocalContext.current.applicationContext
    val bitmap by produceState<Bitmap?>(null, m, contexto) {
        value = null
        if (medioVisualDistribuible(m, hashesVisualesDistribuibles)) {
            value =
                withContext(Dispatchers.IO) {
                    try {
                        val bytes =
                            contexto.assets.open(m.rutaLocal).use { stream ->
                                val buf = ByteArray(600 * 1024 + 1)
                                var n = 0
                                while (n <
                                    buf.size
                                ) {
                                    val leidos = stream.read(buf, n, buf.size - n)
                                    if (leidos <=
                                        0
                                    ) {
                                        break
                                    }
                                    n += leidos
                                }
                                require(n in 1 until buf.size)
                                buf.copyOf(n)
                            }
                        val hash =
                            MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") {
                                "%02x".format(
                                    it.toInt() and 255,
                                )
                            }
                        require(hash == m.sha256)
                        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones)
                        require(
                            opciones.outWidth == m.ancho &&
                                opciones.outHeight == m.alto &&
                                opciones.outMimeType == "image/webp",
                        )
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
        }
    }
    Text(etiqueta, style = MaterialTheme.typography.titleSmall)
    bitmap?.let { Image(it.asImageBitmap(), m.alt, Modifier.fillMaxWidth().heightIn(max = 320.dp)) }
        ?: Text("Imagen no distribuida o no disponible; descripción documentada:")
    Text(m.alt)
    Text(m.pie)
    Text("${m.autor} · ${m.fechaEtiqueta} · ${m.licencia}")
    Text(dato.fuente.referenciaApa)
}
