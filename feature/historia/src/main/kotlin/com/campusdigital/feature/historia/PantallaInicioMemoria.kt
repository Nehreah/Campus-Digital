package com.campusdigital.feature.historia

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.RepositorioProgresoMemoria
import com.campusdigital.core.model.memoria.TerritorioMemoria
import kotlinx.coroutines.CancellationException

@Composable
fun InicioMemoria(progresoLocal: RepositorioProgresoMemoria, alAbrir: (SeccionMemoria, SeleccionAtlas) -> Unit, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current.applicationContext
    val repositorio = remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var progreso by remember(progresoLocal) { mutableStateOf<ProgresoMemoria?>(null) }
    var errorProgreso by remember(progresoLocal) { mutableStateOf(false) }
    var recarga by remember { mutableIntStateOf(0) }
    var consulta by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    LaunchedEffect(progresoLocal, recarga) {
        try { progreso = progresoLocal.obtener(); errorProgreso = false }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { progreso = null; errorProgreso = true }
    }
    val disponible = estado as? EstadoCatalogoMemoria.Disponible
    val publicos = remember(disponible) { disponible?.catalogo?.buscar().orEmpty() }
    val conteos = remember(publicos) { conteosTerritoriosMemoria(publicos) }
    val ultimo = remember(publicos, progreso) { ultimoAcontecimientoMemoria(publicos, progreso) }
    TemaMemoria {
        LazyColumn(modifier = modifier.fillMaxSize().testTag("memoria_indice"),
            contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "portada") {
                TarjetaMemoria {
                    EncabezadoMemoria("Memoria", "Historia del movimiento estudiantil")
                    Text("Explora las luchas, ideas y experiencias que han transformado la universidad en Cali, Colombia y América Latina.", style = MaterialTheme.typography.bodyLarge)
                    Image(painter = painterResource(R.drawable.memoria_fox_editorial_explorer), contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(156.dp))
                    AccionMemoria("Explorar la memoria", { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas()) },
                        Modifier.fillMaxWidth().testTag("memoria_abrir_atlas"))
                    ultimo?.let { evento ->
                        OutlinedButton(onClick = { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(acontecimiento = evento.id)) },
                            modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_continuar")) {
                            Text("Continuar: ${evento.titulo}")
                        }
                    }
                    if (errorProgreso) Text("El progreso local no está disponible. Puedes explorar sin él.", style = MaterialTheme.typography.bodySmall)
                }
            }
            item(key = "busqueda") {
                TarjetaMemoria {
                    Text("Buscar en Memoria", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = consulta, onValueChange = { consulta = it.take(256) }, singleLine = true,
                        label = { Text("Acontecimiento, año o tema") }, modifier = Modifier.fillMaxWidth().testTag("memoria_busqueda_inicio"))
                    AccionMemoria("Buscar acontecimientos", { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(consulta = consulta.trim())) },
                        Modifier.fillMaxWidth().testTag("memoria_buscar"), habilitada = consulta.isNotBlank())
                }
            }
            item(key = "estado") {
                when (val actual = estado) {
                    EstadoCatalogoMemoria.Cargando -> AvisoMemoria(EstadoVisualMemoria.CARGANDO, "Consultando el catálogo local.")
                    is EstadoCatalogoMemoria.Error -> AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = { recarga++ })
                    is EstadoCatalogoMemoria.Disponible -> {
                        if (publicos.isEmpty()) AvisoMemoria(EstadoVisualMemoria.VACIO, "El catálogo está en revisión editorial. Aún no hay acontecimientos autorizados para publicación.")
                        else Text("${publicos.size} acontecimientos disponibles sin conexión", style = MaterialTheme.typography.bodyMedium)
                        actual.aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
            item(key = "territorios_titulo") { Text("Explorar por territorio", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }
            items(listOf(TerritorioMemoria.CALI_UNIVALLE, TerritorioMemoria.COLOMBIA, TerritorioMemoria.AMERICA_LATINA), key = { "territorio_${it.name}" }) { territorio ->
                TarjetaMemoria {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(Modifier.weight(1f)) {
                            Text(nombreTerritorioMemoria(territorio), style = MaterialTheme.typography.titleMedium)
                            Text(if (disponible == null) "Catálogo local por consultar" else "${conteos.getValue(territorio)} acontecimientos disponibles", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(onClick = { alAbrir(SeccionMemoria.ATLAS, SeleccionAtlas(territorio = territorio)) },
                        modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_territorio_${territorio.name.lowercase()}")) {
                        Text("Explorar ${nombreTerritorioMemoria(territorio)}")
                    }
                }
            }
            item(key = "accesos_titulo") { Text("Tu recorrido", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge) }
            items(SeccionMemoria.accesos.filter { it != SeccionMemoria.ATLAS }, key = { it.ruta }) { seccion ->
                TarjetaMemoria {
                    TextButton(onClick = { alAbrir(seccion, SeleccionAtlas()) }, modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).testTag("memoria_abrir_${seccion.name.lowercase()}")) {
                        Text(seccion.titulo)
                    }
                    Text(if (seccion.disponible) "Acceso local" else "En preparación", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
