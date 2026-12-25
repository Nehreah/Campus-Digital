package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria

@Composable
fun PantallaDetectiveMemoria(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var recarga by remember { mutableIntStateOf(0) }
    var semilla by remember { mutableLongStateOf(1L) }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    TemaMemoria {
        when (val actual = estado) {
            is EstadoCatalogoMemoria.Disponible -> {
                val sesion = remember(actual.catalogo, semilla) { iniciarDetectiveMemoria(actual.catalogo, semilla) }
                key(sesion) { ContenidoDetectiveMemoria(sesion, alVolver, alAbrirDetalle, { semilla++ }, actual.aviso) }
            }
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver, "Volver a Retos")
                    EncabezadoMemoria("Detective de archivo", "Retos de Memoria")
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
fun ContenidoDetectiveMemoria(
    sesion: SesionEducativa,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    nuevaSesion: () -> Unit,
    aviso: String? = null,
) {
    val tarjetas = remember(sesion) { sesion.tarjetas }
    var indice by remember(sesion) { mutableIntStateOf(0) }
    var pistas by remember(sesion) { mutableIntStateOf(0) }
    var resultado by remember(sesion) { mutableStateOf<RetroalimentacionEducativa?>(null) }

    fun reiniciar(i: Int) {
        indice = i
        pistas = 0
        resultado = null
    }
    val tarjeta = tarjetas.getOrNull(indice)
    val r = resultado
    LazyColumn(
        Modifier.fillMaxSize().testTag("memoria_detective_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            VolverMemoria(alVolver, "Volver a Retos")
            EncabezadoMemoria("Detective de archivo", "Retos de Memoria")
            Text(
                "Lee las pistas, identifica el acontecimiento y consulta su evidencia. Puedes repetir sin penalización.",
            )
            aviso?.let { Text(it) }
            if (tarjeta ==
                null
            ) {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "Todavía no hay expedientes de archivo revisados y autorizados.",
                )
            }
        }
        if (tarjeta != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Sprite contextual estable: sin animación hasta validar visibilidad/lifecycle en Android.
                    ZorritoPixel(
                        estado =
                            when {
                                r?.correcta == true -> ZorritoPixelEstado.HALLAZGO
                                r != null -> ZorritoPixelEstado.REFLEXION
                                pistas > 0 -> ZorritoPixelEstado.PISTA
                                else -> ZorritoPixelEstado.ESPERA
                            },
                        visible = true,
                        movimientoReducido = true,
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Expediente ${indice + 1} de ${tarjetas.size}")
                        Text(tarjeta.enunciado)
                    }
                }
            }
            item {
                repeat(pistas) { i -> sesion.pista(tarjeta.id, i)?.let { Text("Pista ${i + 1}: $it") } }
                if (sesion.pista(tarjeta.id, pistas) != null && r == null) {
                    BotonCampus(
                        texto = "Ver otra pista",
                        onClick = { pistas++ },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detective_pista"),
                    )
                }
            }
            items(tarjeta.opciones.size, key = { tarjeta.opciones[it].id.valor }) { i ->
                val o = tarjeta.opciones[i]
                BotonCampus(
                    texto = o.texto,
                    onClick = { resultado = sesion.responder(tarjeta.id, o.id) },
                    tipo = TipoBoton.SECUNDARIO,
                    habilitado = r == null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detective_opcion_${o.id.valor}"),
                )
            }
            if (r != null) {
                item {
                    TarjetaMemoria {
                        Text(
                            if (r.correcta) "Identificación correcta" else "Consulta la evidencia y vuelve a intentarlo",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Acontecimiento: ${tarjeta.opciones.filter {
                                it.id in r.correctas
                            }.joinToString { it.texto }}",
                        )
                        Text(r.explicacion)
                        Text("${r.cita.referenciaApa} · ${r.cita.localizador}")
                        AccionMemoria(
                            "Consultar acontecimiento",
                            { alAbrirDetalle(r.cita.acontecimientoId) },
                            Modifier.fillMaxWidth(),
                        )
                    }
                    BotonCampus(
                        texto = "Repetir expediente",
                        onClick = { reiniciar(indice) },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detective_repetir"),
                    )
                    if (indice < tarjetas.lastIndex) {
                        BotonCampus(
                            texto = "Siguiente expediente",
                            onClick = { reiniciar(indice + 1) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        )
                    }
                }
            }
            item {
                BotonCampus(
                    texto = "Reiniciar sesión",
                    onClick = { reiniciar(0) },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
                BotonCampus(
                    texto = "Otra sesión",
                    onClick = nuevaSesion,
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
            }
        }
    }
}
