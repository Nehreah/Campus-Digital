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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PuntoHistoricoCampus(val id: String, val latitud: Double, val longitud: Double)

/** Cartografía contemporánea local. Los lugares se muestran solamente desde datos editoriales públicos. */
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
    val visibles = remember(puntos, b) { puntos.filter { it.latitud in b.sur..b.norte && it.longitud in b.oeste..b.este && datos.contiene(it.longitud,it.latitud) }.distinctBy { it.id } }
    if (visibles.isEmpty()) { Text("No hay lugares históricos dentro de la cobertura del mapa local. Consulta el índice."); return }
    val elegir by rememberUpdatedState(alSeleccionar)
    val vista = remember(contexto, datos) { VistaPlanoCampus(contexto, datos) }
    LaunchedEffect(vista, visibles, seleccionado) {
        vista.marcadores(visibles.map { p -> MarcadorPlano(p.id,p.longitud,p.latitud,"H",if(p.id==seleccionado) "#4D2975" else "#7547A0") })
        visibles.firstOrNull { it.id == seleccionado }?.let { p -> vista.centrar(p.longitud,p.latitud,true) }
    }
    DisposableEffect(vista, visibles) {
        vista.alSeleccionar = { ids -> ids.singleOrNull()?.takeIf { id -> visibles.any { it.id == id } }?.let { elegir(it) } }
        onDispose { vista.alSeleccionar = {} }
    }
    Column(modifier) {
        AndroidView(factory = { vista }, modifier = Modifier.fillMaxWidth().height(280.dp).semantics { contentDescription = "Mapa histórico del campus. Todos los lugares están disponibles en el índice textual." })
        Text("© OpenStreetMap contributors · ODbL. Cartografía contemporánea, no reconstrucción histórica.", style = MaterialTheme.typography.bodySmall)
        if (visibles.size != puntos.size) Text("Algunos lugares quedan fuera de cobertura; consulta el índice.")
    }
}
