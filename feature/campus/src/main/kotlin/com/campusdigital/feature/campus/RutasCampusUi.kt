package com.campusdigital.feature.campus

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.campus.GrafoPeatonal
import com.campusdigital.core.domain.campus.LectorGrafoPeatonal
import com.campusdigital.core.domain.campus.ResultadoRutaPeatonal
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

internal data class DatosRutasCampus(val grafo: GrafoPeatonal, val accesos: List<AccesoRutaCampus>)

internal fun cargarRutasCampus(contexto: Context, mapa: MapaLocal): DatosRutasCampus {
    fun leer(nombre: String, max: Int): ByteArray = contexto.assets.open("mapa-campus/$nombre").use { entrada ->
        val salida = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = entrada.read(buffer); if (n < 0) break
            require(salida.size() + n <= max); salida.write(buffer, 0, n)
        }
        salida.toByteArray()
    }
    val bytes = leer("senderos.geojson", 8*1024*1024)
    val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
    val manifiesto = JSONObject(leer("rutas.manifiesto.json",4096).decodeToString(throwOnInvalidSequence = true))
    require(manifiesto.getInt("version")==1 && manifiesto.getString("modo")=="seleccion_manual" && manifiesto.getString("grafo_sha256")==sha)
    val grafo = when (val r = LectorGrafoPeatonal.leer(bytes)) {
        is Resultado.Exito -> r.valor
        is Resultado.Fallo -> error(r.error.codigo)
    }
    require(grafo.procedencia?.osmSha256 == mapa.hashOsmNormalizado) { "El mapa y el grafo no proceden del mismo extracto normalizado" }
    // Un plano peatonal verificado admite marcar puntos de sendero sin fingir accesos a edificios.
    // Los accesos nominados siguen siendo opcionales y se validan si están presentes.
    require(grafo.nodosDisponibles().all { mapa.contiene(it.longitud,it.latitud) }) { "Grafo fuera del perímetro" }
    val accesos = if (manifiesto.getBoolean("accesos_revisados")) {
        leerAccesosRutaCampus(leer("accesos.tsv", 2*1024*1024).decodeToString(throwOnInvalidSequence = true), sha, grafo, mapa.limites)
    } else emptyList()
    return DatosRutasCampus(grafo, accesos)
}

internal fun geoJsonRutaCampus(ruta: ResultadoRutaPeatonal.Encontrada?): String {
    val features = JSONArray()
    if (ruta != null && ruta.nodos.size >= 2) {
        val coords = JSONArray()
        ruta.nodos.forEach { coords.put(JSONArray().put(it.longitud).put(it.latitud)) }
        features.put(JSONObject().put("type", "Feature").put("properties", JSONObject())
            .put("geometry", JSONObject().put("type", "LineString").put("coordinates", coords)))
    }
    return JSONObject().put("type", "FeatureCollection").put("features", features).toString()
}

@Composable
internal fun SelectorAccesoCampus(titulo: String, accesos: List<AccesoRutaCampus>, alCerrar: () -> Unit, alElegir: (AccesoRutaCampus) -> Unit) {
    var consulta by remember { mutableStateOf("") }
    val visibles = accesos.filter { "${it.codigo.orEmpty()} ${it.nombre}".contains(consulta.trim(), ignoreCase = true) }
    AlertDialog(onDismissRequest = alCerrar, title = { Text(titulo) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = consulta, onValueChange = { consulta = it.take(100) }, label = { Text("Buscar acceso") }, singleLine = true)
            if (visibles.isEmpty()) Text("No hay accesos documentados para esta búsqueda.")
            LazyColumn(Modifier.heightIn(max = 300.dp)) {
                items(visibles, key = { it.id }) { acceso ->
                    TextButton(onClick = { alElegir(acceso) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(listOfNotNull(acceso.codigo, acceso.nombre).joinToString(" · "))
                            Text(if (acceso.codigo == null) "Entrada al campus" else "Acceso documentado", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onClick = alCerrar) { Text("Cerrar") } })
}
