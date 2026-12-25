package com.campusdigital.feature.historia

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria

@Composable
fun PantallaJuegoCriticoMemoria(
    modo: JuegoMemoriaII,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio = repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var recarga by remember { mutableIntStateOf(0) }
    var semilla by remember { mutableLongStateOf(1L) }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    TemaMemoria {
        when (val actual = estado) {
            is EstadoCatalogoMemoria.Disponible -> {
                val sesion = remember(actual.catalogo, modo, semilla) { iniciarJuegoCriticoMemoria(actual.catalogo, modo, semilla) }
                key(sesion) { ContenidoJuegoCriticoMemoria(sesion, alVolver, alAbrirDetalle, { semilla++ }, actual.aviso) }
            }
            else -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                VolverMemoria(alVolver, "Volver a Retos")
                EncabezadoMemoria(modo.titulo, "Retos de Memoria")
                when (actual) {
                    EstadoCatalogoMemoria.Cargando -> AvisoMemoria(EstadoVisualMemoria.CARGANDO, "Consultando el catálogo local.")
                    is EstadoCatalogoMemoria.Error -> AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = { recarga++ })
                    else -> Unit
                }
            }
        }
    }
}

@Composable
fun ContenidoJuegoCriticoMemoria(juego: SesionJuegoII, alVolver: () -> Unit, alAbrirDetalle: (IdMemoria) -> Unit, nuevaSesion: () -> Unit, aviso: String? = null) {
    val contexto = LocalContext.current
    var enlacePendiente by remember { mutableStateOf<EnlaceBiblioteca?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    val sesion = juego.sesion
    val modo = juego.modo
    val tarjetas = remember(sesion) { sesion.tarjetas }
    var indice by remember(sesion) { mutableIntStateOf(0) }
    var pistas by remember(sesion) { mutableIntStateOf(0) }
    var contextoReto by remember(sesion) { mutableStateOf<ContextoRetoII?>(null) }
    var elegida by remember(sesion) { mutableStateOf<IdMemoria?>(null) }
    var resultado by remember(sesion) { mutableStateOf<RetroalimentacionEducativa?>(null) }
    fun reiniciar(i: Int) { indice = i; pistas = 0; resultado = null; contextoReto = null; elegida = null; enlacePendiente = null; mensaje = null }
    val tarjeta = tarjetas.getOrNull(indice)
    val r = resultado
    LazyColumn(Modifier.fillMaxSize().testTag("memoria_juego_ii_lista"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            VolverMemoria(alVolver, "Volver a Retos")
            EncabezadoMemoria(modo.titulo, "Retos de Memoria")
            Text("${modo.descripcion} Puedes repetir sin penalización.")
            aviso?.let { Text(it) }
            if (tarjeta == null) AvisoMemoria(EstadoVisualMemoria.VACIO, "Todavía no hay fichas revisadas y autorizadas para este juego.")
        }
        if (tarjeta != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Sprite contextual estable: sin animación hasta validar visibilidad/lifecycle en Android.
                    ZorritoPixel(estado = when {
                        r != null && modo == JuegoMemoriaII.ANATOMIA -> ZorritoPixelEstado.REFLEXION
                        r?.correcta == true -> ZorritoPixelEstado.HALLAZGO
                        r != null -> ZorritoPixelEstado.REFLEXION
                        pistas > 0 -> ZorritoPixelEstado.PISTA
                        else -> ZorritoPixelEstado.ESPERA
                    }, visible = true, movimientoReducido = true)
                    Column(Modifier.weight(1f)) { Text("Ficha ${indice + 1} de ${tarjetas.size}"); Text(tarjeta.enunciado) }
                }
            }
            item {
                repeat(pistas) { i -> sesion.pista(tarjeta.id, i)?.let { Text("Pista ${i + 1}: $it") } }
                if (sesion.pista(tarjeta.id, pistas) != null && r == null) TextButton(onClick = { pistas++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("juego_ii_pista")) { Text("Ver otra pista") }
            }
            items(tarjeta.opciones.size, key = { tarjeta.opciones[it].id.valor }) { i ->
                val o = tarjeta.opciones[i]
                OutlinedButton(onClick = { elegida = o.id; resultado = sesion.responder(tarjeta.id, o.id); contextoReto = juego.contextoTrasRespuesta(tarjeta.id, o.id) }, enabled = r == null, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("juego_ii_opcion_${o.id.valor}")) { Text(o.texto) }
            }
            if (r != null) item {
                TarjetaMemoria {
                    Text(if (modo == JuegoMemoriaII.ANATOMIA) "Lecturas documentadas" else if (r.correcta) "Respuesta respaldada" else "Consulta la evidencia y vuelve a intentarlo", style = MaterialTheme.typography.titleMedium)
                    if (modo != JuegoMemoriaII.ANATOMIA) Text("Respuestas documentadas: ${tarjeta.opciones.filter { it.id in r.correctas }.joinToString { it.texto }}")
                    else Text("Lectura elegida: ${tarjeta.opciones.firstOrNull { it.id == elegida }?.texto.orEmpty()}")
                    Text(r.explicacion)
                    Text("${r.cita.referenciaApa} · ${r.cita.localizador}")
                    AccionMemoria("Consultar acontecimiento", { alAbrirDetalle(r.cita.acontecimientoId) }, Modifier.fillMaxWidth())
                    contextoReto?.let { ctx ->
                        ctx.referencias.forEach { ref ->
                            Text(ref.fuente.referenciaApa, style = MaterialTheme.typography.titleSmall)
                            Text(ref.fuente.autores.joinToString())
                            Text("${when(ref.papel) { com.campusdigital.core.model.memoria.PapelEvidencia.RESPALDA -> "Respalda"; com.campusdigital.core.model.memoria.PapelEvidencia.CONTRADICE -> "Contradice"; com.campusdigital.core.model.memoria.PapelEvidencia.CONTEXTUALIZA -> "Contextualiza" }} · ${ref.localizador}")
                            Text("Síntesis editorial: ${ref.sintesis}")
                            enlaceBiblioteca(ref.fuente)?.let { enlace -> TextButton(onClick = { enlacePendiente = enlace }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Abrir fuente original") } }
                        }
                        ctx.lecturas.forEach { lectura ->
                            Text(lectura.concepto.titulo, style = MaterialTheme.typography.titleSmall)
                            Text(lectura.concepto.definicion)
                            Text(lectura.fundamento ?: "No hay un vínculo revisado para esta escena; eso no invalida otras lecturas.")
                            Text(lectura.fuente.referenciaApa)
                            enlaceBiblioteca(lectura.fuente)?.let { enlace -> TextButton(onClick = { enlacePendiente = enlace }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Abrir fuente del concepto") } }
                        }
                    }
                    mensaje?.let { Text(it) }
                }
                TextButton(onClick = { reiniciar(indice) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("juego_ii_repetir")) { Text("Repetir ficha") }
                if (indice < tarjetas.lastIndex) Button(onClick = { reiniciar(indice + 1) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Siguiente ficha") }
            }
            item {
                TextButton(onClick = { reiniciar(0) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Reiniciar sesión") }
                TextButton(onClick = nuevaSesion, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Otra sesión") }
            }
        }
    }
    enlacePendiente?.let { enlace -> AlertDialog(onDismissRequest = { enlacePendiente = null }, title = { Text("Abrir fuente externa") },
        text = { Text("Se abrirá ${enlace.dominio} mediante una aplicación externa. Puede requerir conexión.") },
        confirmButton = { TextButton(onClick = {
            enlacePendiente = null
            try { contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(enlace.url)).addCategory(Intent.CATEGORY_BROWSABLE)) }
            catch (_: ActivityNotFoundException) { mensaje = "No hay una aplicación disponible para abrir el enlace." }
            catch (_: SecurityException) { mensaje = "No se pudo abrir el enlace." }
        }) { Text("Abrir") } }, dismissButton = { TextButton(onClick = { enlacePendiente = null }) { Text("Cancelar") } }) }
}
