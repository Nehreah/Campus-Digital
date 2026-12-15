package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria
import com.campusdigital.core.domain.memoria.JuegoMemoriaI
import com.campusdigital.core.domain.memoria.JuegoMemoriaII

@Composable
fun PantallaRetosMemoria(alVolver: () -> Unit, alAbrirDetalle: (IdMemoria) -> Unit) {
    var reto by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = reto != null) { reto = null }
    when (reto) {
        "huellas" -> PantallaHuellasRetosMemoria({ reto = null }, alAbrirDetalle)
        "detective" -> PantallaDetectiveMemoria({ reto = null }, alAbrirDetalle)
        "conexiones" -> PantallaConexionesMemoria({ reto = null }, alAbrirDetalle)
        in JuegoMemoriaI.entries.map { it.name } -> PantallaJuegoAdicionalMemoria(JuegoMemoriaI.valueOf(reto!!), { reto = null }, alAbrirDetalle)
        in JuegoMemoriaII.entries.map { it.name } -> PantallaJuegoCriticoMemoria(JuegoMemoriaII.valueOf(reto!!), { reto = null }, alAbrirDetalle)
        else -> TemaMemoria {
            LazyColumn(Modifier.fillMaxSize().testTag("memoria_retos_menu"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { VolverMemoria(alVolver); EncabezadoMemoria("Retos", "Aprendizaje sin penalizaciones") }
                item { TarjetaMemoria { Text("Huellas del tiempo"); Text("Ordena acontecimientos documentados."); AccionMemoria("Abrir Huellas del tiempo", { reto = "huellas" }, Modifier.fillMaxWidth()) } }
                item { TarjetaMemoria { Text("Detective de archivo"); Text("Identifica acontecimientos mediante pistas documentales."); AccionMemoria("Abrir Detective de archivo", { reto = "detective" }, Modifier.fillMaxWidth()) } }
                item { TarjetaMemoria { Text("Conexiones vivas"); Text("Relaciona conceptos y acontecimientos con evidencia."); AccionMemoria("Abrir Conexiones vivas", { reto = "conexiones" }, Modifier.fillMaxWidth()) } }
                items(JuegoMemoriaI.entries.size, key = { JuegoMemoriaI.entries[it].name }) { i ->
                    val modo = JuegoMemoriaI.entries[i]
                    TarjetaMemoria { Text(modo.titulo); Text(modo.descripcion); AccionMemoria("Abrir ${modo.titulo}", { reto = modo.name }, Modifier.fillMaxWidth()) }
                }
                items(JuegoMemoriaII.entries.size, key = { JuegoMemoriaII.entries[it].name }) { i ->
                    val modo = JuegoMemoriaII.entries[i]
                    TarjetaMemoria { Text(modo.titulo); Text(modo.descripcion); AccionMemoria("Abrir ${modo.titulo}", { reto = modo.name }, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

