package com.campusdigital.feature.campus

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ZonaCampus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.feature.campus.melendez.MapaMelendez

/** Catálogo local. El lector se proporciona desde la aplicación, no desde la UI. */
@Composable
fun PantallaCampus(
    cargarCatalogo: suspend () -> List<EdificioCampus>,
    edificioSeleccionado: String? = null,
    alLimpiarSeleccion: () -> Unit = {},
    modifier: Modifier = Modifier,
    codigoDetalle: String? = null,
    alAbrirDetalle: (String) -> Unit = {},
    alCerrarDetalle: () -> Unit = {},
    cargarFotos: suspend (String) -> List<FotoCampus> = { emptyList() },
    buscarCatalogo: (suspend (String, FiltrosCampus) -> List<EdificioCampus>)? = null,
    iniciarEnMapa: Boolean = false,
    bloques: List<BloqueHorario> = emptyList(),
    clavePerfil: String = "",
    errorAgenda: Boolean = false,
    iniciarNavegacion: Boolean = false,
) {
    var intento by remember { mutableIntStateOf(0) }
    var estado by remember(cargarCatalogo) { mutableStateOf<EstadoCatalogoCampus>(EstadoCatalogoCampus.Cargando) }
    LaunchedEffect(cargarCatalogo, intento) {
        estado = EstadoCatalogoCampus.Cargando
        estado = try {
            val edificios = cargarCatalogo()
            if (edificios.isEmpty()) EstadoCatalogoCampus.NoDisponible else EstadoCatalogoCampus.Listo(edificios)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            EstadoCatalogoCampus.Error
        }
    }
    val estadosPantalla = rememberSaveableStateHolder()
    var verMapa by rememberSaveable { mutableStateOf(iniciarEnMapa) }
    var puntos by rememberSaveable { mutableStateOf(false) }
    var destinoRuta by rememberSaveable { mutableStateOf<String?>(null) }
    var iniciarRuta by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(edificioSeleccionado) {
        if (edificioSeleccionado != null) {
            iniciarRuta = iniciarNavegacion
            destinoRuta = edificioSeleccionado
            verMapa = true
            puntos = false
            alLimpiarSeleccion()
        }
    }
    val detalle = (estado as? EstadoCatalogoCampus.Listo)?.edificios?.singleOrNull { it.codigo == codigoDetalle }
    TemaAtlasCampus {
        if (detalle != null) {
            androidx.compose.material3.Surface(modifier = modifier.fillMaxSize(), color = AtlasCampusColores.Bosque) {
                Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
                    PantallaDetalleEdificio(detalle, cargarFotos, alCerrarDetalle) {
                        destinoRuta = detalle.codigo; verMapa = true; puntos = false; alCerrarDetalle()
                    }
                }
            }
            return@TemaAtlasCampus
        }
        val selectorModo: @Composable () -> Unit = {
            SelectorModoAtlas(
                verMapa = verMapa,
                puntos = puntos,
                alElegirListado = { verMapa = false },
                alElegirMapa = { verMapa = true; puntos = false },
                alElegirPuntos = { verMapa = true; puntos = true },
            )
        }
        if (verMapa && !puntos) {
            estadosPantalla.SaveableStateProvider("mapa-melendez") {
                MapaMelendez(
                    edificios = (estado as? EstadoCatalogoCampus.Listo)?.edificios.orEmpty(),
                    bloques = bloques,
                    solicitado = destinoRuta,
                    consumir = { destinoRuta = null; iniciarRuta = false },
                    abrirFicha = alAbrirDetalle,
                    modifier = modifier.fillMaxSize(),
                    clavePerfil = clavePerfil,
                    errorAgenda = errorAgenda,
                    iniciarNavegacion = iniciarRuta,
                    selectorModo = selectorModo,
                )
            }
            return@TemaAtlasCampus
        }
        androidx.compose.material3.Surface(modifier = modifier.fillMaxSize(), color = AtlasCampusColores.Bosque) {
            Column(modifier = Modifier.fillMaxSize().padding(top = 8.dp)) {
                EncabezadoSeccion(
                    titulo = "Campus",
                    subtitulo = "Sede Meléndez · Explora sus espacios",
                    icono = IconosCampus.Map,
                )
                Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    selectorModo()
                }
                if (verMapa) {
                    PantallaMapaCampus(Modifier.weight(1f), (estado as? EstadoCatalogoCampus.Listo)?.edificios.orEmpty(), alAbrirDetalle, destinoRuta) { destinoRuta = null }
                    return@Column
                }
                when (val actual = estado) {
                    EstadoCatalogoCampus.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.semantics { contentDescription = "Cargando catálogo del campus" })
                    }
                    EstadoCatalogoCampus.NoDisponible -> EstadoSinCatalogo(edificioSeleccionado, false) { intento++ }
                    EstadoCatalogoCampus.Error -> EstadoSinCatalogo(edificioSeleccionado, true) { intento++ }
                    is EstadoCatalogoCampus.Listo -> estadosPantalla.SaveableStateProvider("lista-campus") {
                        ListaCampus(actual.edificios, edificioSeleccionado, alLimpiarSeleccion, alAbrirDetalle, buscarCatalogo)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SelectorModoAtlas(
    verMapa: Boolean,
    puntos: Boolean,
    alElegirListado: () -> Unit,
    alElegirMapa: () -> Unit,
    alElegirPuntos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
        color = AtlasCampusColores.Bosque.copy(alpha = 0.92f),
        border = androidx.compose.foundation.BorderStroke(1.dp, AtlasCampusColores.Oliva.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                Triple("Listado", !verMapa, alElegirListado),
                Triple("Mapa", verMapa && !puntos, alElegirMapa),
                Triple("Puntos", verMapa && puntos, alElegirPuntos),
            ).forEach { (etiqueta, activo, accion) ->
                androidx.compose.material3.Surface(
                    onClick = accion,
                    modifier = Modifier.weight(1f),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    color = if (activo) AtlasCampusColores.Pergamino else androidx.compose.ui.graphics.Color.Transparent,
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            etiqueta,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activo) AtlasCampusColores.Bosque else AtlasCampusColores.Pergamino,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EstadoSinCatalogo(codigo: String?, error: Boolean, reintentar: () -> Unit) {
    val seleccion = codigo?.let { " Edificio solicitado: $it." }.orEmpty()
    EstadoVacio(
        titulo = if (error) "No se pudo abrir el catálogo" else "Catálogo no disponible",
        mensaje = if (error) {
            "No fue posible leer los datos locales del campus.$seleccion"
        } else {
            "Esta instalación no contiene el catálogo del campus. No se mostrarán edificios inventados.$seleccion"
        },
        modifier = Modifier.verticalScroll(rememberScrollState()),
        textoAccion = "Reintentar",
        onAccion = reintentar,
    )
}

@Composable
private fun ListaCampus(
    edificios: List<EdificioCampus>, codigo: String?, alLimpiarSeleccion: () -> Unit,
    alAbrirDetalle: (String) -> Unit,
    buscarCatalogo: (suspend (String, FiltrosCampus) -> List<EdificioCampus>)?,
) {
    var zonaClave by rememberSaveable { mutableStateOf<String?>(null) }
    var categoriaClave by rememberSaveable { mutableStateOf<String?>(null) }
    var ocultar by rememberSaveable { mutableStateOf(true) }
    var consulta by rememberSaveable { mutableStateOf("") }
    var soloProyectados by rememberSaveable { mutableStateOf(false) }
    var reintentoBusqueda by remember { mutableIntStateOf(0) }
    val filtros = FiltrosCampus(
        zona = zonaClave?.let { ZonaCampus.desdeClave(it) },
        categoria = CategoriaCampus.entries.firstOrNull { it.clave == categoriaClave },
        ocultarProyectados = ocultar,
        soloProyectados = soloProyectados,
    )
    val buscarTexto = consulta.isNotBlank() && buscarCatalogo != null
    var resultado by remember(consulta, filtros, buscarCatalogo, edificios, reintentoBusqueda) {
        mutableStateOf<List<EdificioCampus>?>(null)
    }
    var errorBusqueda by remember(consulta, filtros, buscarCatalogo, edificios, reintentoBusqueda) { mutableStateOf(false) }
    LaunchedEffect(consulta, filtros, buscarCatalogo, edificios, reintentoBusqueda) {
        val fnBuscar = buscarCatalogo
        if (consulta.isNotBlank() && fnBuscar != null) {
            delay(250)
            try {
                resultado = fnBuscar(consulta, filtros)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                errorBusqueda = true
            }
        }
    }
    val pendientes = buscarTexto && resultado == null && !errorBusqueda
    val filtrados = remember(edificios, filtros) { filtros.aplicar(edificios) }
    val visibles = if (buscarTexto) resultado.orEmpty() else filtrados
    val seleccionado = remember(edificios, codigo) { resolverEdificioCampus(edificios, codigo) }
    val limpiarFiltros = {
        zonaClave = null
        categoriaClave = null
        ocultar = true
        soloProyectados = false
        consulta = ""
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().testTag("lista_campus"),
    ) {
        if (!codigo.isNullOrBlank()) {
            item(key = "seleccion") {
                SeleccionHorario(codigo, seleccionado, seleccionado != null && seleccionado in visibles, alLimpiarSeleccion,
                    alAbrir = { seleccionado?.let { alAbrirDetalle(it.codigo) } }) {
                    zonaClave = null
                    categoriaClave = null
                    consulta = ""
                    soloProyectados = false
                    if (seleccionado?.esProyectadoOPendiente() == true) ocultar = false
                }
            }
        }
        item(key = "filtros") {
            ControlesCampus(filtros, { zonaClave = it?.clave }, { categoriaClave = it?.clave },
                { ocultar = it; if (it) soloProyectados = false }, { soloProyectados = it },
                consulta, { consulta = it.take(160) }, buscarCatalogo != null)
        }
        item(key = "resultados") {
            Text(
                text = when {
                    pendientes -> "Buscando…"
                    errorBusqueda -> "Búsqueda no disponible"
                    else -> "${visibles.size} de ${edificios.size} espacios"
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading(); liveRegion = LiveRegionMode.Polite },
            )
        }
        if (pendientes) {
            item(key = "buscando") { CircularProgressIndicator(Modifier.semantics { contentDescription = "Buscando en el catálogo" }) }
        } else if (errorBusqueda) {
            item(key = "error-busqueda") {
                EstadoVacio("No se pudo buscar", "No fue posible consultar el índice local.",
                    textoAccion = "Reintentar búsqueda", onAccion = { reintentoBusqueda++ })
            }
        } else if (visibles.isEmpty()) {
            item(key = "vacio") {
                EstadoVacio("Sin resultados", "No hay espacios que coincidan con estos filtros.",
                    textoAccion = "Restablecer filtros", onAccion = limpiarFiltros)
            }
        }
        visibles.groupBy { it.zona }.forEach { (zona, grupo) ->
            item(key = "zona-${zona.clave}") {
                Text("Zona ${zona.clave} · ${zona.descripcion}", style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() })
            }
            items(grupo, key = { "edificio-${it.codigo}" }) { edificio ->
                TarjetaEdificioCampus(edificio, edificio.codigo == seleccionado?.codigo) { alAbrirDetalle(edificio.codigo) }
            }
        }
    }
}
