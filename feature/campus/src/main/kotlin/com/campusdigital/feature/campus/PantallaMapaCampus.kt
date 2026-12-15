package com.campusdigital.feature.campus

import android.Manifest
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.CategoriaCampus
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import com.campusdigital.core.domain.campus.ResultadoRutaPeatonal
import org.json.JSONObject
import org.json.JSONArray
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import java.io.File
import java.io.FileNotFoundException

internal data class MapaLocal(val archivo: File, val limites: ArchivoMapaCampus.Cabecera, val capas: Set<String>)
private sealed interface EstadoMapa {
    data object Cargando : EstadoMapa
    data object Ausente : EstadoMapa
    data object Error : EstadoMapa
    data class Listo(val mapa: MapaLocal) : EstadoMapa
}

internal fun cargarMapa(contexto: Context): MapaLocal {
    val sha = contexto.assets.open(ArchivoMapaCampus.RUTA_SHA).use {
        val bytes = ByteArray(66)
        var total = 0
        while (total < bytes.size) {
            val n = it.read(bytes, total, bytes.size - total)
            if (n < 0) break
            total += n
        }
        require(total <= 65)
        bytes.copyOf(total).decodeToString().trim()
    }
    val archivo = ArchivoMapaCampus.instalar(File(contexto.filesDir, "mapa-campus"), sha) {
        contexto.assets.open(ArchivoMapaCampus.RUTA)
    }
    val limites = ArchivoMapaCampus.leerCabecera(archivo)
    val json = JSONObject(ArchivoMapaCampus.metadata(archivo, limites))
    val capas = json.getJSONArray("vector_layers")
    val ids = (0 until capas.length()).map { capas.getJSONObject(it).getString("id") }.toSet()
    require(ids.containsAll(setOf("campus_edificios", "campus_vias")) && ids.all { it in ArchivoMapaCampus.capas })
    return MapaLocal(archivo, limites, ids)
}

/** Estilo embebido: ni glifos, sprites, estilos ni teselas remotos. */
internal fun estiloLocal(local: MapaLocal): String {
    val archivo = local.archivo
    val zonas = if ("campus_zonas" in local.capas) """
        {"id":"zonas","type":"fill","source":"campus","source-layer":"campus_zonas","filter":["in",["get","zona"],["literal",["A","B","C","D","E"]]],"paint":{"fill-color":["match",["get","zona"],"A","#a271bb","B","#57865b","C","#bb9050","D","#6689bf","E","#bd6d85","#777777"],"fill-opacity":0.20}},
        {"id":"zonas-borde","type":"line","source":"campus","source-layer":"campus_zonas","filter":["in",["get","zona"],["literal",["A","B","C","D","E"]]],"paint":{"line-color":"#6e6876","line-width":1.5,"line-dasharray":[2,2]}},
    """ else ""
    val url = JSONObject.quote("pmtiles://${Uri.fromFile(archivo)}")
    return """{"version":8,"sources":{"campus":{"type":"vector","url":$url,
        "attribution":"© OpenStreetMap contributors · ODbL"},
        "$FUENTE_MARCADORES":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}},
        "ruta-peatonal":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}},
        "ubicacion-personal":{"type":"geojson","data":{"type":"FeatureCollection","features":[]}}},"layers":[
        {"id":"fondo","type":"background","paint":{"background-color":"#f5f3ed"}},
        {"id":"areas","type":"fill","source":"campus","source-layer":"campus_areas","paint":{"fill-color":"#dce9cf"}},
        {"id":"agua","type":"fill","source":"campus","source-layer":"campus_agua","paint":{"fill-color":"#9acddd"}},
        $zonas
        {"id":"vias-borde","type":"line","source":"campus","source-layer":"campus_vias","paint":{"line-color":"#c2bfb7","line-width":4}},
        {"id":"vias","type":"line","source":"campus","source-layer":"campus_vias","paint":{"line-color":"#ffffff","line-width":2}},
        {"id":"edificios","type":"fill","source":"campus","source-layer":"campus_edificios","paint":{"fill-color":"#c2b5d7","fill-outline-color":"#8574a0"}},
        {"id":"ruta-borde","type":"line","source":"ruta-peatonal","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"#ffffff","line-width":8}},
        {"id":"ruta-linea","type":"line","source":"ruta-peatonal","layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"#6547bd","line-width":5}},
        {"id":"$CAPA_MARCADORES","type":"symbol","source":"$FUENTE_MARCADORES","layout":{"icon-image":["get","icono"],"icon-allow-overlap":true,"icon-ignore-placement":true,"icon-size":1}},
        {"id":"ubicacion-punto","type":"circle","source":"ubicacion-personal","paint":{"circle-radius":7,"circle-color":"#1766c2","circle-stroke-color":"#ffffff","circle-stroke-width":3}}
        ]}"""
}

@Composable
fun PantallaMapaCampus(
    modifier: Modifier = Modifier,
    edificios: List<EdificioCampus> = emptyList(),
    alAbrirDetalle: (String) -> Unit = {},
    destinoSolicitado: String? = null,
    alConsumirDestino: () -> Unit = {},
) {
    val contexto = LocalContext.current.applicationContext
    var intento by remember { mutableIntStateOf(0) }
    var estado by remember { mutableStateOf<EstadoMapa>(EstadoMapa.Cargando) }
    LaunchedEffect(contexto, intento) {
        estado = EstadoMapa.Cargando
        estado = try {
            EstadoMapa.Listo(withContext(Dispatchers.IO) { cargarMapa(contexto) })
        } catch (e: CancellationException) { throw e }
        catch (_: FileNotFoundException) { EstadoMapa.Ausente }
        catch (_: Exception) { EstadoMapa.Error }
    }
    Box(modifier.fillMaxSize().testTag("mapa_campus")) {
        when (val actual = estado) {
            EstadoMapa.Cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            EstadoMapa.Ausente -> EstadoVacio("Mapa sin instalar", "Esta versión no incluye las teselas verificadas del campus. Puedes seguir consultando el listado.", textoAccion = "Reintentar mapa", onAccion = { intento++ })
            EstadoMapa.Error -> EstadoVacio("Mapa no disponible", "El paquete no pudo abrirse o no cumple el formato local esperado.", textoAccion = "Reintentar mapa", onAccion = { intento++ })
            is EstadoMapa.Listo -> MapaNativo(actual.mapa, edificios, alAbrirDetalle, destinoSolicitado, alConsumirDestino) { estado = EstadoMapa.Error }
        }
    }
}

@Composable
private fun MapaNativo(local: MapaLocal, edificios: List<EdificioCampus>, alAbrirDetalle: (String) -> Unit, destinoSolicitado: String?, alConsumirDestino: () -> Unit, alError: () -> Unit) {
    val contexto = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val error by rememberUpdatedState(alError)
    val vista = remember(contexto, local, lifecycle) {
        MapLibre.getInstance(contexto.applicationContext)
        MapView(contexto, MapLibreMapOptions().textureMode(true))
    }
    var mapa by remember(vista) { mutableStateOf<MapLibreMap?>(null) }
    var listo by remember(vista) { mutableStateOf(false) }
    var categoria by remember(local) { mutableStateOf<CategoriaCampus?>(null) }
    var mostrarProyectados by remember(local) { mutableStateOf(false) }
    var seleccion by remember(local) { mutableStateOf<List<PuntoCampus>>(emptyList()) }
    val puntos = remember(edificios, local, categoria, mostrarProyectados) {
        puntosCampus(edificios, local.limites, FiltrosCampus(categoria = categoria, ocultarProyectados = !mostrarProyectados))
    }
    val b = local.limites
    var datosRutas by remember(local) { mutableStateOf<DatosRutasCampus?>(null) }
    var cargandoRutas by remember(local) { mutableStateOf(true) }
    var mensajeRuta by remember(local) { mutableStateOf("") }
    var origen by remember(local) { mutableStateOf<AccesoRutaCampus?>(null) }
    var destino by remember(local) { mutableStateOf<AccesoRutaCampus?>(null) }
    var selector by remember(local) { mutableStateOf<String?>(null) }
    var codigoDestino by remember(local) { mutableStateOf<String?>(null) }
    var ruta by remember(local) { mutableStateOf<ResultadoRutaPeatonal.Encontrada?>(null) }
    var calcularRuta by remember(local) { mutableStateOf(false) }
    LaunchedEffect(local) {
        try { datosRutas = withContext(Dispatchers.IO) { cargarRutasCampus(contexto.applicationContext, b) } }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { mensajeRuta = "Rutas no disponibles: faltan datos de senderos o accesos revisados, o no son válidos." }
        finally { cargandoRutas = false }
    }
    val codigosExistentes = remember(edificios) { edificios.groupBy { it.codigo }.values.mapNotNull { it.singleOrNull() }.filterNot { it.esProyectadoOPendiente() }.map { it.codigo }.toSet() }
    val accesos = remember(datosRutas, codigosExistentes) { datosRutas?.accesos.orEmpty().filter { it.codigo == null || it.codigo in codigosExistentes }.sortedWith(compareBy({ it.codigo != null }, { it.nombre }, { it.id })) }
    fun limpiarRuta() { calcularRuta = false; ruta = null; mensajeRuta = "" }
    fun elegirDestino(codigo: String) {
        limpiarRuta(); destino = null; codigoDestino = codigo
        val opciones = accesos.filter { it.codigo == codigo }
        when (opciones.size) {
            0 -> mensajeRuta = "Este edificio no tiene un acceso peatonal documentado."
            1 -> { destino = opciones.single(); codigoDestino = null }
            else -> selector = "destino"
        }
    }
    LaunchedEffect(destinoSolicitado, cargandoRutas, accesos) {
        if (destinoSolicitado != null && !cargandoRutas && edificios.isNotEmpty()) {
            elegirDestino(destinoSolicitado); alConsumirDestino()
        }
    }
    LaunchedEffect(accesos) {
        if (origen != null && origen !in accesos || destino != null && destino !in accesos) {
            origen = null; destino = null; limpiarRuta()
        }
    }
    LaunchedEffect(calcularRuta, origen, destino, datosRutas) {
        if (!calcularRuta) return@LaunchedEffect
        val a = origen ?: return@LaunchedEffect
        val z = destino ?: return@LaunchedEffect
        val g = datosRutas?.grafo ?: return@LaunchedEffect
        ruta = null; mensajeRuta = "Calculando ruta…"
        try {
            val resultado = withContext(Dispatchers.Default) { g.calcular(a.nodo.id, z.nodo.id) { !isActive } }
            mensajeRuta = when (resultado) {
                is ResultadoRutaPeatonal.Encontrada -> if (!rutaDentroMapa(resultado.nodos, b)) "El recorrido sale de la cobertura local." else {
                    ruta = resultado
                    if (resultado.pasos.isEmpty()) "Los accesos comparten el mismo nodo." else "Distancia por senderos: ${kotlin.math.ceil(resultado.metros).toLong()} m · ${if (resultado.pasos.any { it.tramo.escaleras }) "incluye escaleras" else "accesibilidad no certificada"}."
                }
                ResultadoRutaPeatonal.SinRuta -> "No existe una ruta documentada entre estos accesos."
                ResultadoRutaPeatonal.ExtremoDesconocido -> "Acceso no disponible en el grafo."
                ResultadoRutaPeatonal.Cancelada -> "Cálculo cancelado."
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { mensajeRuta = "No se pudo calcular el recorrido local." }
        calcularRuta = false
    }
    LaunchedEffect(ruta, mapa, listo) {
        if (!listo) return@LaunchedEffect
        mapa?.style?.getSourceAs<GeoJsonSource>("ruta-peatonal")?.setGeoJson(geoJsonRutaCampus(ruta))
        ruta?.let { r ->
            val m = mapa ?: return@let
            if (r.nodos.size > 1 && r.nodos.any { it.latitud != r.nodos.first().latitud || it.longitud != r.nodos.first().longitud }) {
                val bounds = LatLngBounds.Builder().apply { r.nodos.forEach { include(LatLng(it.latitud, it.longitud)) } }.build()
                runCatching { m.easeCamera(org.maplibre.android.camera.CameraUpdateFactory.newLatLngBounds(bounds, 48)) }.onFailure {
                    m.cameraPosition = CameraPosition.Builder(m.cameraPosition).target(LatLng(r.nodos.first().latitud, r.nodos.first().longitud)).build()
                }
            } else m.cameraPosition = CameraPosition.Builder(m.cameraPosition).target(LatLng(r.nodos.first().latitud, r.nodos.first().longitud)).build()
        }
    }
    val centro = LatLng((b.sur + b.norte) / 2, (b.oeste + b.este) / 2)
    val inicial = CameraPosition.Builder().target(centro).zoom(16.0.coerceIn(b.minZoom.toDouble(), b.maxZoom.toDouble())).build()
    DisposableEffect(vista, lifecycle) {
        var activo = true
        var iniciado = false
        var reanudado = false
        vista.onCreate(null)
        fun pausar() { if (reanudado) { vista.onPause(); reanudado = false } }
        fun parar() { pausar(); if (iniciado) { vista.onStop(); iniciado = false } }
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_START -> if (!iniciado) { vista.onStart(); iniciado = true }
                Lifecycle.Event.ON_RESUME -> if (!reanudado) { vista.onResume(); reanudado = true }
                Lifecycle.Event.ON_PAUSE -> pausar()
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> parar()
                else -> Unit
            }
        }
        val memoria = object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) = Unit
            override fun onLowMemory() { if (activo) vista.onLowMemory() }
            override fun onTrimMemory(level: Int) { if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) onLowMemory() }
        }
        contexto.applicationContext.registerComponentCallbacks(memoria)
        lifecycle.addObserver(observador)
        val fallo = MapView.OnDidFailLoadingMapListener { if (activo) error() }
        vista.addOnDidFailLoadingMapListener(fallo)
        vista.getMapAsync { m ->
            if (activo) {
                m.setMinZoomPreference(b.minZoom.toDouble())
                m.setMaxZoomPreference(b.maxZoom.toDouble().coerceAtMost(22.0))
                m.setLatLngBoundsForCameraTarget(LatLngBounds.Builder().include(LatLng(b.sur, b.oeste)).include(LatLng(b.norte, b.este)).build())
                m.cameraPosition = inicial
                m.setStyle(Style.Builder().fromJson(estiloLocal(local))) {
                    if (activo) { mapa = m; listo = true }
                }
            }
        }
        onDispose {
            activo = false
            vista.removeOnDidFailLoadingMapListener(fallo)
            contexto.applicationContext.unregisterComponentCallbacks(memoria)
            lifecycle.removeObserver(observador)
            parar()
            vista.onDestroy()
        }
    }
    // Solo estado efímero: no rememberSaveable, persistencia ni seguimiento continuo.
    var visible by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var solicitar by remember(vista) { mutableStateOf(false) }
    var posicion by remember(vista) { mutableStateOf<PosicionCampusLocal?>(null) }
    var mensajeUbicacion by remember(vista) { mutableStateOf("") }
    val permisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (permisoCampus(contexto) != PermisoCampus.NINGUNO) {
            solicitar = true
        } else {
            solicitar = false
            mensajeUbicacion = "Permiso no concedido. El mapa y el listado siguen disponibles."
        }
    }
    DisposableEffect(lifecycle, vista) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> visible = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    visible = false
                    solicitar = false
                    if (posicion != null) mapa?.cameraPosition = inicial
                    posicion = null
                    mensajeUbicacion = ""
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observador)
        onDispose { lifecycle.removeObserver(observador) }
    }
    LaunchedEffect(solicitar, visible, mapa, listo) {
        if (!solicitar || !visible || !listo) return@LaunchedEffect
        posicion = null
        mensajeUbicacion = "Buscando una ubicación puntual…"
        val resultado = obtenerUbicacionCampus(contexto, b)
        mensajeUbicacion = when (resultado) {
            is ResultadoUbicacionCampus.Posicion -> {
                // Si se revocó el permiso después de obtener la lectura, no se publica.
                if (permisoCampus(contexto) == PermisoCampus.NINGUNO) "Permiso no concedido."
                else {
                    val p = resultado.dato
                    posicion = p
                    mapa?.cameraPosition = CameraPosition.Builder().target(LatLng(p.latitud, p.longitud))
                        .zoom(17.0.coerceIn(b.minZoom.toDouble(), b.maxZoom.toDouble())).build()
                    "Última lectura puntual · precisión estimada: ${p.precisionMetros.toInt().coerceAtLeast(1)} m. No es seguimiento en vivo."
                }
            }
            ResultadoUbicacionCampus.Denegado -> "Permiso no concedido. Puedes explorar el mapa manualmente."
            ResultadoUbicacionCampus.Desactivado -> "Ubicación o proveedor no disponible. Puedes usar el listado."
            ResultadoUbicacionCampus.SinSenal -> "No se obtuvo una lectura reciente. Puedes explorar manualmente."
            ResultadoUbicacionCampus.Impreciso -> "La lectura es demasiado imprecisa para situarte en el campus."
            is ResultadoUbicacionCampus.Fuera -> {
                val entrada = entradaCercanaCampus(accesos, resultado.dato.latitud, resultado.dato.longitud)
                if (entrada != null && permisoCampus(contexto) != PermisoCampus.NINGUNO) {
                    limpiarRuta(); origen = entrada
                    "Fuera de cobertura. Origen sugerido por distancia en línea recta: ${entrada.nombre}. Confirma el acceso; no se calcula una ruta externa."
                } else "Fuera de cobertura. Selecciona manualmente una entrada del campus."
            }
        }
        solicitar = false
    }
    LaunchedEffect(posicion, mapa, listo) {
        if (!listo) return@LaunchedEffect
        val features = JSONArray()
        posicion?.let { p ->
            features.put(JSONObject().put("type", "Feature").put("properties", JSONObject())
                .put("geometry", JSONObject().put("type", "Point")
                    .put("coordinates", JSONArray().put(p.longitud).put(p.latitud))))
        }
        mapa?.style?.getSourceAs<GeoJsonSource>("ubicacion-personal")?.setGeoJson(
            JSONObject().put("type", "FeatureCollection").put("features", features).toString(),
        )
    }
    val iconosInstalados = remember(vista) { mutableSetOf<String>() }
    DisposableEffect(mapa, listo, puntos) {
        val m = mapa
        val style = m?.style
        seleccion = emptyList()
        var grupos = emptyList<GrupoCampus>()
        var zoomAnterior: Int? = null
        fun actualizar() {
            if (m != null && style != null) {
                val zoom = kotlin.math.floor(m.cameraPosition.zoom).toInt()
                if (zoom != zoomAnterior) {
                    grupos = agruparCampus(puntos, m.cameraPosition.zoom)
                    publicarMarcadores(style, grupos, iconosInstalados)
                    zoomAnterior = zoom
                }
            }
        }
        val idle = MapLibreMap.OnCameraIdleListener { actualizar() }
        val click = MapLibreMap.OnMapClickListener { posicion ->
            if (m == null) false else {
                val pixel = m.projection.toScreenLocation(posicion)
                val ids = m.queryRenderedFeatures(pixel, CAPA_MARCADORES)
                    .mapNotNull { it.getStringProperty("grupo") }.toSet()
                // Cuando varios iconos se superponen, muestra todos los registros tocados.
                val tocados = grupos.filter { it.id in ids }.flatMap { it.puntos }.distinctBy { it.edificio.codigo }
                seleccion = tocados
                tocados.isNotEmpty()
            }
        }
        if (listo && m != null && style != null) {
            actualizar()
            m.addOnCameraIdleListener(idle)
            m.addOnMapClickListener(click)
        }
        onDispose {
            m?.removeOnCameraIdleListener(idle)
            m?.removeOnMapClickListener(click)
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Text("Mapa referencial · sin conexión", style = MaterialTheme.typography.titleSmall)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(categoria == null, { categoria = null }, label = { Text("Todas") })
            CategoriaCampus.entries.forEach { c ->
                FilterChip(categoria == c, { categoria = if (categoria == c) null else c },
                    label = { Text("${iconosCampus[c.clave]?.first.orEmpty()} · ${c.etiqueta}") })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(mostrarProyectados, { mostrarProyectados = !mostrarProyectados }, label = { Text("P · Proyectados") })
            Text("${puntos.size} ubicaciones", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelMedium)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(factory = { vista }, modifier = Modifier.fillMaxSize().semantics { contentDescription = "Mapa referencial del campus. El listado ofrece acceso alternativo a los edificios." })
            if (!listo) CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(enabled = listo, onClick = { mapa?.cameraPosition = inicial }) { Text("Restablecer vista") }
            Text("© OpenStreetMap contributors · ODbL", style = MaterialTheme.typography.labelSmall)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(enabled = listo && visible && !solicitar, onClick = {
                if (permisoCampus(contexto) == PermisoCampus.NINGUNO) {
                    permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                } else solicitar = true
            }) { Text("Ubicarme / sugerir entrada") }
            if (solicitar || posicion != null) TextButton(onClick = {
                solicitar = false; if (posicion != null) mapa?.cameraPosition = inicial
                posicion = null; mensajeUbicacion = ""
            }) { Text(if (solicitar) "Cancelar" else "Ocultar") }
        }
        if (mensajeUbicacion.isNotBlank()) Text(mensajeUbicacion, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
        if ("campus_zonas" in local.capas) {
            Text("Zonas A–E · límites referenciales; ver procedencia del paquete.", style = MaterialTheme.typography.labelSmall)
        } else {
            Text("Límites de zonas no incluidos en este paquete.", style = MaterialTheme.typography.labelSmall)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(enabled = listo && accesos.isNotEmpty(), onClick = { selector = "origen" }) { Text("Origen: ${origen?.nombre ?: "Elegir"}") }
            OutlinedButton(enabled = listo && accesos.isNotEmpty(), onClick = { codigoDestino = null; selector = "destino" }) { Text("Destino: ${destino?.nombre ?: "Elegir"}") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(enabled = listo && origen != null && destino != null && !calcularRuta, onClick = { calcularRuta = true }) { Text("Cómo llegar") }
            if (calcularRuta || ruta != null) TextButton(onClick = { limpiarRuta() }) { Text(if (calcularRuta) "Cancelar ruta" else "Quitar ruta") }
        }
        if (cargandoRutas) Text("Cargando senderos…", style = MaterialTheme.typography.bodySmall)
        if (mensajeRuta.isNotBlank()) Text(mensajeRuta, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
        if (ruta != null) Text("Recorrido referencial · verifica accesos y condiciones. © OpenStreetMap contributors · ODbL", style = MaterialTheme.typography.labelSmall)
        Text("Ubicación opcional, puntual y no guardada. Elige un acceso documentado como origen.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
    }

    selector?.let { tipo ->
        key(tipo, codigoDestino) {
            SelectorAccesoCampus(if (tipo == "origen") "Elegir origen" else "Elegir destino",
                if (tipo == "destino" && codigoDestino != null) accesos.filter { it.codigo == codigoDestino } else accesos,
                { selector = null; codigoDestino = null }) { acceso ->
                limpiarRuta()
                if (tipo == "origen") origen = acceso else destino = acceso
                selector = null; codigoDestino = null
            }
        }
    }
    if (seleccion.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { seleccion = emptyList() },
            title = { Text(if (seleccion.size == 1) "Espacio del campus" else "${seleccion.size} espacios agrupados") },
            text = {
                LazyColumn(Modifier.heightIn(max = 300.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(seleccion, key = { it.edificio.codigo }) { p ->
                        val e = p.edificio
                        Column {
                            Text("${e.codigo} · ${e.nombreCompleto}", style = MaterialTheme.typography.titleSmall)
                            Text("Zona ${e.zona.clave} · ${e.categorias.joinToString { it.etiqueta }}", style = MaterialTheme.typography.bodySmall)
                            if (e.esProyectadoOPendiente()) Text("Proyectado o discrepante", style = MaterialTheme.typography.labelSmall)
                            TextButton(onClick = { seleccion = emptyList(); alAbrirDetalle(e.codigo) }) { Text("Ver ficha") }
                            if (accesos.any { it.codigo == e.codigo }) TextButton(onClick = { seleccion = emptyList(); elegirDestino(e.codigo) }) { Text("Cómo llegar") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { seleccion = emptyList() }) { Text("Cerrar") } },
            dismissButton = {
                val m = mapa
                if (seleccion.size > 1 && m != null && m.cameraPosition.zoom < b.maxZoom) {
                    TextButton(onClick = {
                        val centroGrupo = LatLng(seleccion.map { it.latitud }.average(), seleccion.map { it.longitud }.average())
                        seleccion = emptyList()
                        m.cameraPosition = CameraPosition.Builder(m.cameraPosition).target(centroGrupo)
                            .zoom((m.cameraPosition.zoom + 2).coerceAtMost(b.maxZoom.toDouble())).build()
                    }) { Text("Ampliar grupo") }
                }
            },
        )
    }
}
