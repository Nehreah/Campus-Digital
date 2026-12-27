package com.campusdigital.feature.historia

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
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
internal fun PantallaHuellasRetosMemoria(
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio = remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var recarga by remember { mutableIntStateOf(0) }
    var semilla by remember { mutableLongStateOf(1L) }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    TemaMemoria {
        when (val actual = estado) {
            is EstadoCatalogoMemoria.Disponible -> {
                val sesion = remember(actual.catalogo, semilla) { iniciarHuellasMemoria(actual.catalogo, semilla) }
                key(sesion) { ContenidoHuellasMemoria(sesion, alVolver, alAbrirDetalle, { semilla++ }, actual.aviso) }
            }
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver, "Volver a Retos")
                    EncabezadoMemoria("Huellas del tiempo", "Retos de Memoria")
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
fun ContenidoHuellasMemoria(
    sesion: SesionHuellas,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    nuevaSesion: () -> Unit,
    aviso: String? = null,
) {
    // No persistir respuestas ni intentos. La salida o recreación de la pantalla reinicia el reto.
    var orden by remember(sesion) { mutableStateOf(sesion.ordenInicial) }
    var resultado by remember(sesion) { mutableStateOf<ResultadoHuellas?>(null) }
    val tarjetas = remember(sesion) { sesion.tarjetas.associateBy { it.id } }

    fun mover(
        id: IdMemoria,
        pasos: Int,
    ) {
        orden = sesion.mover(orden, id, pasos)
        resultado = null
    }
    LazyColumn(
        Modifier.fillMaxSize().testTag("memoria_huellas_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "inicio") {
            VolverMemoria(alVolver, "Volver a Retos")
            EncabezadoMemoria("Huellas del tiempo", "Retos de Memoria")
            Text(
                "Ordena del acontecimiento más antiguo al más reciente. Los del mismo día pueden ir en cualquier orden. No hay límite de tiempo ni penalizaciones.",
            )
            aviso?.let { Text(it) }
            if (orden.isEmpty()) {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "Todavía no hay suficientes fechas históricas con evidencia revisada y autorizada.",
                )
            } else {
                Text(
                    "Usa Subir o Bajar, o mantén pulsado el control de arrastre y deslízalo hacia arriba o abajo para mover una posición.",
                )
            }
        }
        itemsIndexed(orden, key = { _, id -> id.valor }) { indice, id ->
            val tarjeta = tarjetas.getValue(id)
            TarjetaMemoria(modifier = Modifier.animateItem()) {
                Text("${indice + 1}. ${tarjeta.titulo}", style = MaterialTheme.typography.titleMedium)
                val moverActual by rememberUpdatedState<(Int) -> Unit>({ pasos -> mover(id, pasos) })
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(
                            min = 48.dp,
                        ).testTag("huellas_arrastre_${id.valor}")
                        .pointerInput(id) {
                            var distancia = 0f
                            detectDragGesturesAfterLongPress(onDragStart = {
                                distancia = 0f
                            }, onDragCancel = { distancia = 0f }, onDragEnd = {
                                if (distancia >= 32.dp.toPx()) {
                                    moverActual(1)
                                } else if (distancia <= -32.dp.toPx()) {
                                    moverActual(-1)
                                }
                                distancia = 0f
                            }) { cambio, delta ->
                                cambio.consume()
                                distancia += delta.y
                            }
                        }.padding(12.dp),
                ) { Text("Mantener y arrastrar") }
                BotonCampus(
                    texto = "Subir ${tarjeta.titulo}",
                    onClick = { mover(id, -1) },
                    tipo = TipoBoton.TEXTO,
                    habilitado = indice > 0,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("huellas_subir_${id.valor}"),
                )
                BotonCampus(
                    texto = "Bajar ${tarjeta.titulo}",
                    onClick = { mover(id, 1) },
                    tipo = TipoBoton.TEXTO,
                    habilitado = indice < orden.lastIndex,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("huellas_bajar_${id.valor}"),
                )
            }
        }
        if (orden.isNotEmpty()) {
            item(key = "controles") {
                BotonCampus(
                    texto = "Comprobar orden",
                    onClick = { resultado = sesion.comprobar(orden) },
                    modifier = Modifier.fillMaxWidth().testTag("huellas_comprobar"),
                )
                BotonCampus(
                    texto = "Repetir mismas tarjetas",
                    onClick = {
                        orden = sesion.ordenInicial
                        resultado = null
                    },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth(),
                )
                BotonCampus(
                    texto = "Otra sesión",
                    onClick = nuevaSesion,
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        resultado?.let { r ->
            item(key = "resultado") {
                Text(
                    if (r.ordenValido) "El orden es válido." else "Revisa la cronología documentada y vuelve a intentarlo.",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            items(r.explicaciones.size, key = { "exp_${r.explicaciones[it].tarjeta.id.valor}" }) { i ->
                val e = r.explicaciones[i]
                TarjetaMemoria {
                    Text(e.fecha, style = MaterialTheme.typography.titleMedium)
                    Text(e.tarjeta.titulo)
                    Text(e.hecho)
                    Text("${e.cita.referenciaApa} · ${e.cita.localizador}", style = MaterialTheme.typography.bodySmall)
                    AccionMemoria("Consultar acontecimiento", { alAbrirDetalle(e.tarjeta.id) }, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
