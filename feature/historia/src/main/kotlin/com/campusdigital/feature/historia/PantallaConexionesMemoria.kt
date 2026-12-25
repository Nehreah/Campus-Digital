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
fun PantallaConexionesMemoria(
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
                val sesion =
                    remember(actual.catalogo, semilla) { MotorConexionesVivas.iniciar(actual.catalogo, semilla) }
                key(
                    sesion,
                ) { ContenidoConexionesMemoria(sesion, alVolver, alAbrirDetalle, { semilla++ }, actual.aviso) }
            }
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver, "Volver a Retos")
                    EncabezadoMemoria("Conexiones vivas", "Retos de Memoria")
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
fun ContenidoConexionesMemoria(
    sesion: SesionConexiones,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    nuevaSesion: () -> Unit,
    aviso: String? = null,
) {
    val tarjetas = remember(sesion) { sesion.tarjetas }
    var vistaTarjetas by remember { mutableStateOf(false) }
    var indice by remember(sesion) { mutableIntStateOf(0) }
    var resultado by remember(sesion) { mutableStateOf<ResultadoConexion?>(null) }
    val tarjeta = tarjetas.getOrNull(indice)
    val r = resultado

    fun reiniciar(i: Int) {
        indice = i
        resultado = null
    }
    LazyColumn(
        Modifier.fillMaxSize().testTag("memoria_conexiones_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            VolverMemoria(alVolver, "Volver a Retos")
            EncabezadoMemoria("Conexiones vivas", "Retos de Memoria")
            Text(
                "Selecciona un acontecimiento con una conexión documentada al concepto. Puede haber varias respuestas válidas.",
            )
            Text("Una asociación no demuestra causalidad. Una conexión no documentada aquí no es necesariamente falsa.")
            aviso?.let { Text(it) }
            if (tarjeta ==
                null
            ) {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "Todavía no hay conexiones suficientes revisadas y autorizadas.",
                )
            }
        }
        if (tarjeta != null) {
            item {
                TarjetaMemoria {
                    Text("Concepto ${indice + 1} de ${tarjetas.size}")
                    Text(tarjeta.concepto.titulo, style = MaterialTheme.typography.titleLarge)
                    Text(tarjeta.concepto.definicion)
                    Text(tarjeta.referenciaConcepto)
                }
            }
            item {
                BotonCampus(
                    texto = if (vistaTarjetas) "Cambiar a lista" else "Cambiar a tarjetas",
                    onClick = { vistaTarjetas = !vistaTarjetas },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("conexiones_vista"),
                )
            }
            if (vistaTarjetas) {
                val filas = tarjeta.opciones.chunked(2)
                items(filas.size) { i ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filas[i].forEach { evento ->
                            BotonCampus(
                                texto = "${evento.titulo} · ${evento.fecha.etiqueta}",
                                onClick = { resultado = sesion.responder(tarjeta.concepto.id, evento.id) },
                                tipo = TipoBoton.SECUNDARIO,
                                habilitado = r == null,
                                modifier =
                                    Modifier
                                        .weight(
                                            1f,
                                        ).heightIn(min = 80.dp)
                                        .testTag("conexiones_opcion_${evento.id.valor}"),
                            )
                        }
                        if (filas[i].size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(tarjeta.opciones.size, key = { tarjeta.opciones[it].id.valor }) { i ->
                    val evento = tarjeta.opciones[i]
                    BotonCampus(
                        texto = "${evento.titulo} · ${evento.fecha.etiqueta}",
                        onClick = { resultado = sesion.responder(tarjeta.concepto.id, evento.id) },
                        tipo = TipoBoton.SECUNDARIO,
                        habilitado = r == null,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(
                                    min = 48.dp,
                                ).testTag("conexiones_opcion_${evento.id.valor}"),
                    )
                }
            }
            if (r != null) {
                item {
                    Text(
                        if (r.documentada) "Conexión documentada" else "No hay una conexión aprobada para esta opción en el catálogo disponible",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(r.conexiones.size, key = { "conexion_${r.conexiones[it].evento.id.valor}" }) { i ->
                    val conexion = r.conexiones[i]
                    TarjetaMemoria {
                        Text(conexion.evento.titulo, style = MaterialTheme.typography.titleMedium)
                        conexion.evidencias.forEach { e ->
                            Text(e.explicacion)
                            Text(
                                "${when (e.tipo) {
                                    com.campusdigital.core.model.memoria.TipoAfirmacion.HECHO -> "Hecho"
                                    com.campusdigital.core.model.memoria.TipoAfirmacion.TESTIMONIO -> "Testimonio"
                                    com.campusdigital.core.model.memoria.TipoAfirmacion.INTERPRETACION -> "Interpretación"
                                    com.campusdigital.core.model.memoria.TipoAfirmacion.HIPOTESIS -> "Hipótesis"
                                }}: ${e.afirmacion}",
                            )
                            Text("${e.referenciaApa} · ${e.localizador}")
                        }
                        AccionMemoria(
                            "Consultar acontecimiento",
                            { alAbrirDetalle(conexion.evento.id) },
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                item {
                    BotonCampus(
                        texto = "Repetir conexión",
                        onClick = { reiniciar(indice) },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("conexiones_repetir"),
                    )
                    if (indice < tarjetas.lastIndex) {
                        BotonCampus(
                            texto = "Siguiente concepto",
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
