package com.campusdigital.feature.campus

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource

data class PuntoHistoricoCampus(val id: String, val latitud: Double, val longitud: Double)

/** Solo capa editorial de lugares públicos. No usa la ubicación del dispositivo ni rutas. */
@Composable
fun MapaHistoricoCampus(puntos: List<PuntoHistoricoCampus>, seleccionado: String?, alSeleccionar: (String) -> Unit, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    var local by remember { mutableStateOf<MapaLocal?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(contexto) {
        try { local = withContext(Dispatchers.IO) { cargarMapa(contexto.applicationContext) } }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = true }
    }
    val datos = local
    if (error) { Text("Cartografía local no disponible. El índice de lugares sigue accesible."); return }
    if (datos == null) { CircularProgressIndicator(); return }
    val b = datos.limites
    val visibles = remember(puntos, b) { puntos.filter { it.latitud in b.sur..b.norte && it.longitud in b.oeste..b.este }.distinctBy { it.id } }
    if (visibles.isEmpty()) { Text("No hay lugares históricos dentro de la cobertura del mapa local. Consulta el índice."); return }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val elegir by rememberUpdatedState(alSeleccionar)
    val vista = remember(contexto, datos, lifecycle) { MapLibre.getInstance(contexto.applicationContext); MapView(contexto, MapLibreMapOptions().textureMode(true)) }
    var mapa by remember(vista) { mutableStateOf<MapLibreMap?>(null) }
    val centro = LatLng((b.sur+b.norte)/2, (b.oeste+b.este)/2)
    DisposableEffect(vista, lifecycle) {
        var activo = true; var iniciado = false; var reanudado = false
        vista.onCreate(null)
        fun pausa() { if (reanudado) { vista.onPause(); reanudado = false } }
        fun parar() { pausa(); if (iniciado) { vista.onStop(); iniciado = false } }
        val obs = LifecycleEventObserver { _, ev -> when (ev) {
            Lifecycle.Event.ON_START -> if (!iniciado) { vista.onStart(); iniciado = true }
            Lifecycle.Event.ON_RESUME -> if (!reanudado) { vista.onResume(); reanudado = true }
            Lifecycle.Event.ON_PAUSE -> pausa()
            Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> parar()
            else -> Unit
        } }
        lifecycle.addObserver(obs)
        val fallo = MapView.OnDidFailLoadingMapListener { if (activo) error = true }
        vista.addOnDidFailLoadingMapListener(fallo)
        vista.getMapAsync { m -> if (activo) {
            m.setMinZoomPreference(b.minZoom.toDouble()); m.setMaxZoomPreference(b.maxZoom.toDouble())
            m.setLatLngBoundsForCameraTarget(LatLngBounds.Builder().include(LatLng(b.sur,b.oeste)).include(LatLng(b.norte,b.este)).build())
            m.cameraPosition = CameraPosition.Builder().target(centro).zoom(16.0.coerceIn(b.minZoom.toDouble(),b.maxZoom.toDouble())).build()
            val estilo = JSONObject(estiloLocal(datos))
            estilo.getJSONObject("sources").put("historia", JSONObject("""{"type":"geojson","data":{"type":"FeatureCollection","features":[]}}"""))
            estilo.getJSONArray("layers").put(JSONObject("""{"id":"historia-puntos","type":"circle","source":"historia","paint":{"circle-radius":9,"circle-color":"#7547A0","circle-stroke-width":2,"circle-stroke-color":"#ffffff"}}"""))
            m.setStyle(Style.Builder().fromJson(estilo.toString())) { if (activo) mapa = m }
        } }
        onDispose { activo = false; vista.removeOnDidFailLoadingMapListener(fallo); lifecycle.removeObserver(obs); parar(); vista.onDestroy() }
    }
    LaunchedEffect(mapa, visibles, seleccionado) {
        val features = JSONArray()
        visibles.forEach { p -> features.put(JSONObject().put("type","Feature").put("properties",JSONObject().put("id",p.id))
            .put("geometry",JSONObject().put("type","Point").put("coordinates",JSONArray().put(p.longitud).put(p.latitud)))) }
        mapa?.style?.getSourceAs<GeoJsonSource>("historia")?.setGeoJson(JSONObject().put("type","FeatureCollection").put("features",features).toString())
        visibles.firstOrNull { it.id == seleccionado }?.let { p -> mapa?.let { m -> m.cameraPosition = CameraPosition.Builder(m.cameraPosition).target(LatLng(p.latitud,p.longitud)).build() } }
    }
    DisposableEffect(mapa, visibles) {
        val m = mapa
        val click = MapLibreMap.OnMapClickListener { pos ->
            val ids = m?.let { it.queryRenderedFeatures(it.projection.toScreenLocation(pos), "historia-puntos") }.orEmpty().mapNotNull { it.getStringProperty("id") }.distinct()
            val id = ids.singleOrNull()?.takeIf { v -> visibles.any { it.id == v } }
            if (id != null) { elegir(id); true } else false
        }
        m?.addOnMapClickListener(click)
        onDispose { m?.removeOnMapClickListener(click) }
    }
    Column(modifier) {
        AndroidView(factory = { vista }, modifier = Modifier.fillMaxWidth().height(280.dp).semantics { contentDescription = "Mapa histórico del campus. Todos los lugares están disponibles en el índice textual." })
        Text("© OpenStreetMap contributors · ODbL. Cartografía contemporánea, no reconstrucción histórica.", style = MaterialTheme.typography.bodySmall)
        if (visibles.size != puntos.size) Text("Algunos lugares quedan fuera de cobertura; consulta el índice.")
    }
}
