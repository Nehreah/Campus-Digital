package com.campusdigital.feature.campus

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TipoBoton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.collect
import com.campusdigital.core.domain.campus.ResultadoRutaPeatonal
import com.campusdigital.core.domain.campus.ProgresoRutaPeatonal
import com.campusdigital.core.domain.campus.GiroRutaPeatonal
import com.campusdigital.core.domain.campus.estimarProgresoRuta
import java.io.FileNotFoundException

private sealed interface EstadoMapa {
    data object Cargando : EstadoMapa
    data object Ausente : EstadoMapa
    data object Error : EstadoMapa
    data class Listo(val mapa: MapaLocal) : EstadoMapa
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
    LaunchedEffect(contexto, intento, edificios) {
        estado = EstadoMapa.Cargando
        estado = try {
            EstadoMapa.Listo(withContext(Dispatchers.IO) { cargarMapa(contexto) })
        } catch (e: CancellationException) { throw e }
        catch (_: FileNotFoundException) {
            limitesPlanoCampus(edificios)?.let { EstadoMapa.Listo(MapaLocal(emptyList(), it, emptySet())) }
                ?: EstadoMapa.Ausente
        }
        catch (_: Exception) { EstadoMapa.Error }
    }
    Box(modifier.fillMaxSize().testTag("mapa_campus")) {
        when (val actual = estado) {
            EstadoMapa.Cargando -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            EstadoMapa.Ausente -> EstadoVacio("Mapa sin instalar", "Esta versión no incluye el plano vectorial verificado del campus. Puedes seguir consultando el listado.", textoAccion = "Reintentar mapa", onAccion = { intento++ })
            EstadoMapa.Error -> EstadoVacio("Mapa no disponible", "El paquete no pudo abrirse o no cumple el formato local esperado.", textoAccion = "Reintentar mapa", onAccion = { intento++ })
            is EstadoMapa.Listo -> MapaNativo(actual.mapa, edificios, alAbrirDetalle, destinoSolicitado, alConsumirDestino)
        }
    }
}

@Composable
private fun MapaNativo(local: MapaLocal, edificios: List<EdificioCampus>, alAbrirDetalle: (String) -> Unit, destinoSolicitado: String?, alConsumirDestino: () -> Unit) {
    val contexto = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val vista = remember(contexto, local) { VistaPlanoCampus(contexto, local) }
    val listo = true
    var seguirCamara by remember(vista) { mutableStateOf(false) }
    DisposableEffect(vista) {
        vista.alExplorar = { seguirCamara = false }
        onDispose { vista.alExplorar = {} }
    }
    var mostrarFiltros by remember(local) { mutableStateOf(false) }
    var mostrarRutas by remember(local) { mutableStateOf(false) }
    var categoria by remember(local) { mutableStateOf<CategoriaCampus?>(null) }
    var mostrarProyectados by remember(local) { mutableStateOf(false) }
    var seleccion by remember(local) { mutableStateOf<List<PuntoCampus>>(emptyList()) }
    val puntos = remember(edificios, local, categoria, mostrarProyectados) {
        puntosCampus(edificios, local.limites, FiltrosCampus(categoria = categoria, ocultarProyectados = !mostrarProyectados)).filter { local.contiene(it.longitud,it.latitud) }
    }
    val b = local.limites
    var datosRutas by remember(local) { mutableStateOf<DatosRutasCampus?>(null) }
    var cargandoRutas by remember(local) { mutableStateOf(true) }
    var mensajeRuta by remember(local) { mutableStateOf("") }
    val coloresChip = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    var origen by remember(local) { mutableStateOf<AccesoRutaCampus?>(null) }
    var destino by remember(local) { mutableStateOf<AccesoRutaCampus?>(null) }
    var selector by remember(local) { mutableStateOf<String?>(null) }
    var modoPunto by remember(local) { mutableStateOf<String?>(null) }
    var codigoDestino by remember(local) { mutableStateOf<String?>(null) }
    var ruta by remember(local) { mutableStateOf<ResultadoRutaPeatonal.Encontrada?>(null) }
    var evitarEscaleras by remember(local) { mutableStateOf(false) }
    var nuevoOrigen by remember(local) { mutableStateOf<AccesoRutaCampus?>(null) }
    var calcularRuta by remember(local) { mutableStateOf(false) }
    LaunchedEffect(local) {
        try {
            if (local.tieneCartografia) datosRutas = withContext(Dispatchers.IO) { cargarRutasCampus(contexto.applicationContext, local) }
            else mensajeRuta = "Rutas no disponibles: faltan la cartografía y los senderos reales."
        }
        catch (e: CancellationException) { throw e }
        catch (_: Exception) { mensajeRuta = "Rutas no disponibles: los senderos o sus datos no son válidos." }
        finally { cargandoRutas = false }
    }
    val codigosExistentes = remember(edificios) { edificios.groupBy { it.codigo }.values.mapNotNull { it.singleOrNull() }.filterNot { it.esProyectadoOPendiente() }.map { it.codigo }.toSet() }
    val accesos = remember(datosRutas, codigosExistentes) { datosRutas?.accesos.orEmpty().filter { it.codigo == null || it.codigo in codigosExistentes }.sortedWith(compareBy({ it.codigo != null }, { it.nombre }, { it.id })) }
    val desdeOrigen = remember(datosRutas, origen, evitarEscaleras) {
        origen?.let { datosRutas?.grafo?.nodosAlcanzables(it.nodo.id, evitarEscaleras = evitarEscaleras) }
    }
    val haciaDestino = remember(datosRutas, destino, evitarEscaleras) {
        destino?.let { datosRutas?.grafo?.nodosAlcanzables(it.nodo.id, hacia = true, evitarEscaleras = evitarEscaleras) }
    }
    val rutaPosible = destino?.let { desdeOrigen?.contains(it.nodo.id) }
    fun limpiarRuta() { calcularRuta = false; nuevoOrigen = null; ruta = null; mensajeRuta = "" }
    fun elegirDestino(codigo: String) {
        mostrarRutas = true; seguirCamara = false; limpiarRuta(); destino = null; codigoDestino = codigo; modoPunto = null; selector = null
        val opciones = accesos.filter { it.codigo == codigo }
        when (opciones.size) {
            0 -> {
                mensajeRuta = "Este edificio no tiene un acceso documentado. Marca un punto verde del sendero cercano."
                if(datosRutas != null) {
                    modoPunto = "destino"
                    puntos.firstOrNull { it.edificio.codigo == codigo }?.let { vista.centrar(it.longitud,it.latitud,true) }
                }
            }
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
        if (origen != null && datosRutas?.grafo?.nodo(origen!!.nodo.id) == null || destino != null && datosRutas?.grafo?.nodo(destino!!.nodo.id) == null) {
            origen = null; destino = null; limpiarRuta()
        }
    }
    LaunchedEffect(calcularRuta, origen, destino, datosRutas, evitarEscaleras, nuevoOrigen) {
        if (!calcularRuta) return@LaunchedEffect
        val a = nuevoOrigen ?: origen ?: return@LaunchedEffect
        val recalculo = nuevoOrigen != null
        val z = destino ?: return@LaunchedEffect
        val g = datosRutas?.grafo ?: return@LaunchedEffect
        if (!recalculo) ruta = null
        mensajeRuta = "Calculando ruta…"
        try {
            val resultado = withContext(Dispatchers.Default) { g.calcular(a.nodo.id, z.nodo.id, evitarEscaleras = evitarEscaleras) { !isActive } }
            mensajeRuta = when (resultado) {
                is ResultadoRutaPeatonal.Encontrada -> if (!rutaDentroMapa(resultado.nodos, b)) "El recorrido sale de la cobertura local." else {
                    ruta = resultado
                    if (recalculo) origen = a
                    if (resultado.pasos.isEmpty()) "Los puntos comparten el mismo nodo." else "Distancia por senderos: ${kotlin.math.ceil(resultado.metros).toLong()} m · ${if (resultado.pasos.any { it.tramo.escaleras }) "incluye escaleras" else "accesibilidad no certificada"}."
                }
                ResultadoRutaPeatonal.SinRuta -> if (recalculo) "No hay otro recorrido documentado; se conserva la ruta anterior." else if (evitarEscaleras) "No existe un recorrido documentado sin escaleras registradas." else "No existe una ruta documentada entre estos puntos."
                ResultadoRutaPeatonal.ExtremoDesconocido -> "Acceso no disponible en el grafo."
                ResultadoRutaPeatonal.Cancelada -> "Cálculo cancelado."
            }
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { mensajeRuta = "No se pudo calcular el recorrido local." }
        nuevoOrigen = null
        calcularRuta = false
    }
    LaunchedEffect(datosRutas, vista) { vista.redPeatonal(datosRutas?.grafo) }
    LaunchedEffect(modoPunto, origen, destino, vista, desdeOrigen, haciaDestino) {
        vista.modoSendero(modoPunto != null, origen?.nodo, destino?.nodo, if (modoPunto == "origen") haciaDestino else desdeOrigen)
    }
    DisposableEffect(modoPunto, vista) {
        vista.alElegirNodo = { nodo ->
            val modo = modoPunto
            if (nodo == null) mensajeRuta = "Acércate al mapa y toca un punto verde de la red peatonal."
            else if (modo != null) {
                limpiarRuta()
                val punto = AccesoRutaCampus("sendero-${nodo.id}", null,
                    if (modo == "origen") "Punto de partida" else "Punto de llegada",
                    nodo, "Punto seleccionado en red OSM; no es un acceso de edificio")
                if (modo == "origen") origen = punto else destino = punto
                modoPunto = null; codigoDestino = null
                mensajeRuta = "Punto de sendero seleccionado. No se dibujan conexiones a edificios ni al GPS."
            }
        }
        onDispose { vista.alElegirNodo = {} }
    }
    LaunchedEffect(ruta, vista) {
        vista.recorrido(ruta?.nodos.orEmpty().map { CoordenadaCampus(it.longitud, it.latitud) })
    }
    // Seguimiento explícito y efímero, exclusivamente con la pantalla visible.
    var visible by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    var solicitar by remember(vista) { mutableStateOf(false) }
    var posicion by remember(vista) { mutableStateOf<PosicionCampusLocal?>(null) }
    var mensajeUbicacion by remember(vista) { mutableStateOf("") }
    val permisos = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (permisoCampus(contexto) == PermisoCampus.PRECISO) {
            seguirCamara = true; solicitar = true
        } else {
            solicitar = false
            mensajeUbicacion = "El GPS en vivo requiere permiso preciso. El mapa y el listado siguen disponibles."
        }
    }
    DisposableEffect(lifecycle, vista) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_RESUME -> visible = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    visible = false
                    solicitar = false; seguirCamara = false
                    if (posicion != null) vista.verCompleto()
                    posicion = null
                    mensajeUbicacion = ""
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observador)
        onDispose { lifecycle.removeObserver(observador) }
    }
    LaunchedEffect(solicitar, visible, vista) {
        if (!solicitar || !visible || !listo) return@LaunchedEffect
        posicion = null
        mensajeUbicacion = "Buscando señal GPS…"
        var centrado = false
        seguirUbicacionCampus(contexto, b).collect { resultado ->
            mensajeUbicacion = when (resultado) {
                is ResultadoUbicacionCampus.Posicion -> {
                    if (permisoCampus(contexto) != PermisoCampus.PRECISO) {
                        posicion = null; solicitar = false
                        "Permiso preciso no concedido."
                    } else {
                        val p = resultado.dato
                        if (!local.contiene(p.longitud,p.latitud)) {
                            posicion = null
                            "Fuera del perímetro cartográfico de Meléndez."
                        } else {
                            posicion = p
                            if (seguirCamara && modoPunto == null) {
                                vista.centrar(p.longitud, p.latitud, ampliar = !centrado)
                                centrado = true
                            }
                            "GPS activo · precisión estimada: ${p.precisionMetros.toInt().coerceAtLeast(1)} m."
                        }
                    }
                }
                ResultadoUbicacionCampus.Denegado -> {
                    posicion = null; solicitar = false
                    "Permiso GPS preciso no concedido."
                }
                ResultadoUbicacionCampus.Desactivado -> {
                    posicion = null; solicitar = false
                    "Activa la ubicación GPS del dispositivo."
                }
                ResultadoUbicacionCampus.SinSenal -> {
                    posicion = null
                    "Sin señal GPS reciente. Esperando una nueva lectura."
                }
                ResultadoUbicacionCampus.Impreciso -> {
                    posicion = null
                    "Lectura GPS demasiado imprecisa. Esperando una nueva lectura."
                }
                is ResultadoUbicacionCampus.Fuera -> {
                    posicion = null
                    "Fuera de la cobertura del plano. No se muestra una posición artificial."
                }
            }
        }
    }
    LaunchedEffect(posicion, vista) { vista.ubicacion(posicion) }
    val progreso = remember(ruta, posicion) {
        ruta?.let { r -> posicion?.let { p -> estimarProgresoRuta(r, p.longitud, p.latitud, p.precisionMetros.toDouble()) } }
    }
    var lecturasFuera by remember(ruta) { mutableIntStateOf(0) }
    LaunchedEffect(ruta, posicion) {
        lecturasFuera = if (progreso is ProgresoRutaPeatonal.Fuera) (lecturasFuera + 1).coerceAtMost(3) else 0
    }
    val candidatoEdificio = remember(codigoDestino, datosRutas, edificios, local, desdeOrigen) {
        val p = puntosCampus(edificios, b, FiltrosCampus(ocultarProyectados = true))
            .singleOrNull { it.edificio.codigo == codigoDestino && local.contiene(it.longitud, it.latitud) }
        p?.let { datosRutas?.grafo?.let { g -> puntoSenderoCercaEdificioCampus(g, p.longitud, p.latitud, desdeOrigen) } }
    }
    DisposableEffect(vista, puntos) {
        seleccion = emptyList()
        vista.marcadores(puntos.map { p ->
            val (etiqueta, color) = iconosCampus[p.icono] ?: ("E" to "#4159A4")
            MarcadorPlano(p.edificio.codigo, p.longitud, p.latitud, p.edificio.codigo.takeIf { it.length <= 5 } ?: etiqueta, color, p.edificio.nombreCompleto)
        })
        vista.alSeleccionar = { ids -> seleccion = puntos.filter { it.edificio.codigo in ids } }
        onDispose { vista.alSeleccionar = {} }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Mapa sin conexión", style = MaterialTheme.typography.titleSmall)
            FilterChip(mostrarFiltros || categoria != null || mostrarProyectados, { mostrarFiltros = !mostrarFiltros }, label = { Text("Filtros") }, colors = coloresChip)
            FilterChip(
                selected = mostrarRutas,
                onClick = {
                    mostrarRutas = !mostrarRutas
                    if (!mostrarRutas && modoPunto != null) { modoPunto = null; mensajeRuta = "" }
                },
                label = { Text("Rutas") },
                enabled = datosRutas != null,
                colors = coloresChip,
            )
            Text("${puntos.size} ubicaciones", style = MaterialTheme.typography.labelMedium)
        }
        if (mostrarFiltros) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(categoria == null, { categoria = null }, label = { Text("Todas") }, colors = coloresChip)
            CategoriaCampus.entries.forEach { c ->
                FilterChip(
                    selected = categoria == c,
                    onClick = { categoria = if (categoria == c) null else c },
                    label = { Text("${iconosCampus[c.clave]?.first.orEmpty()} · ${c.etiqueta}") },
                    colors = coloresChip,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(mostrarProyectados, { mostrarProyectados = !mostrarProyectados }, label = { Text("P · Proyectados") }, colors = coloresChip)
        }
        }
        if (!local.tieneCartografia) Text(
            "Plano aproximado de ubicaciones del catálogo. No incluye calles, contornos ni senderos.",
            style = MaterialTheme.typography.bodySmall,
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(factory = { vista }, modifier = Modifier.fillMaxSize().semantics { contentDescription = "Mapa referencial del campus. El listado ofrece acceso alternativo a los edificios." })
            Column(Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                BotonCampus(texto = "Ampliar", onClick = { vista.cambiarZoom(2.0) }, tipo = TipoBoton.SECUNDARIO)
                BotonCampus(texto = "Alejar", onClick = { vista.cambiarZoom(0.5) }, tipo = TipoBoton.SECUNDARIO)
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BotonCampus(
                texto = "Campus completo",
                tipo = TipoBoton.SECUNDARIO,
                habilitado = listo,
                onClick = {
                    solicitar = false; seguirCamara = false; posicion = null; mensajeUbicacion = ""
                    vista.verCompleto()
                },
            )
            if (!solicitar) {
                BotonCampus(
                    texto = "Seguir ubicación",
                    tipo = TipoBoton.SECUNDARIO,
                    habilitado = listo && visible && !solicitar,
                    onClick = {
                        if (permisoCampus(contexto) != PermisoCampus.PRECISO) {
                            permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        } else { seguirCamara = true; solicitar = true }
                    },
                )
            }
            if (solicitar && !seguirCamara) {
                BotonCampus(
                    texto = "Recentrar GPS",
                    tipo = TipoBoton.SECUNDARIO,
                    onClick = {
                        modoPunto = null; seguirCamara = true
                        posicion?.let { vista.centrar(it.longitud,it.latitud,true) }
                    },
                )
            }
            if (solicitar || posicion != null) {
                BotonCampus(
                    texto = "Detener GPS",
                    tipo = TipoBoton.TEXTO,
                    onClick = {
                        solicitar = false; seguirCamara = false; posicion = null; mensajeUbicacion = ""
                    },
                )
            }
        }
        if (mensajeUbicacion.isNotBlank()) Text(mensajeUbicacion, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
        if (mostrarRutas) {
        Column(Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BotonCampus(
                texto = "Origen: ${origen?.nombre ?: "Marcar"}",
                tipo = TipoBoton.SECUNDARIO,
                habilitado = listo && datosRutas != null,
                onClick = {
                    seguirCamara = false; modoPunto = "origen"; mensajeRuta = "Toca un punto verde como origen."
                },
            )
            BotonCampus(
                texto = "Destino: ${destino?.nombre ?: "Marcar"}",
                tipo = TipoBoton.SECUNDARIO,
                habilitado = listo && datosRutas != null,
                onClick = {
                    seguirCamara = false; codigoDestino = null; modoPunto = "destino"; mensajeRuta = "Toca un punto verde como destino."
                },
            )
            if (accesos.isNotEmpty()) {
                BotonCampus(
                    texto = "Accesos documentados",
                    tipo = TipoBoton.TEXTO,
                    onClick = { selector = "origen"; modoPunto = null },
                )
            }
            if (modoPunto != null) {
                BotonCampus(
                    texto = "Cancelar selección",
                    tipo = TipoBoton.TEXTO,
                    onClick = { modoPunto = null; mensajeRuta = "" },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BotonCampus(
                texto = "Cómo llegar",
                habilitado = listo && origen != null && destino != null && rutaPosible == true && !calcularRuta,
                onClick = { seguirCamara = false; calcularRuta = true },
            )
            if (calcularRuta || ruta != null) {
                BotonCampus(
                    texto = if (calcularRuta) "Cancelar ruta" else "Quitar ruta",
                    tipo = TipoBoton.TEXTO,
                    onClick = { limpiarRuta() },
                )
            }
        }
        if (rutaPosible == false) Text("Los puntos no están conectados por senderos registrados con el filtro actual.", style = MaterialTheme.typography.bodySmall)
        val candidato = remember(datosRutas, posicion, haciaDestino) {
            posicion?.let { p -> datosRutas?.grafo?.let { puntoSenderoCercanoCampus(it,p,haciaDestino) } }
        }
        FilterChip(
            selected = evitarEscaleras,
            onClick = {
                limpiarRuta(); evitarEscaleras = !evitarEscaleras
            },
            label = { Text("Evitar escaleras registradas") },
            enabled = !calcularRuta,
            colors = coloresChip,
        )
        if (modoPunto == "destino" && codigoDestino != null && candidatoEdificio == null) Text("No hay un sendero conectable a menos de 35 m del edificio. Puedes marcar otro punto verde.", style = MaterialTheme.typography.bodySmall)
        if (modoPunto == "destino") candidatoEdificio?.let { cercano ->
            BotonCampus(
                texto = "Sendero próximo al edificio (≈${kotlin.math.ceil(cercano.metros).toInt()} m directos)",
                tipo = TipoBoton.TEXTO,
                onClick = {
                    limpiarRuta(); destino = cercano.acceso; modoPunto = null; codigoDestino = null
                    mensajeRuta = "Destino aproximado en sendero; no es una entrada verificada."
                },
            )
        }
        if (ruta == null && !calcularRuta) candidato?.let { cercano ->
            BotonCampus(
                texto = "Marcar sendero cercano (≈${kotlin.math.ceil(cercano.metros).toInt()} m en línea recta)",
                tipo = TipoBoton.TEXTO,
                onClick = {
                    limpiarRuta()
                    origen = cercano.acceso; modoPunto = null; seguirCamara = false
                    mensajeRuta = "Origen marcado en el sendero. Comprueba que puedes alcanzarlo; no se traza un tramo desde el GPS."
                },
            )
        }
        }
        }
        if (ruta != null && solicitar) {
            val estadoProgreso = when (val p = progreso) {
                is ProgresoRutaPeatonal.EnRuta -> {
                    val giro = when (p.proximoGiro) {
                        GiroRutaPeatonal.IZQUIERDA -> "giro a la izquierda"
                        GiroRutaPeatonal.DERECHA -> "giro a la derecha"
                        GiroRutaPeatonal.RETORNO -> "retorno"
                        null -> null
                    }
                    if (p.cercaDestino) "Cerca del punto de destino." else
                        "Restan ≈${kotlin.math.ceil(p.restantesMetros).toInt()} m" +
                            (if (giro != null && p.hastaGiroMetros != null) " · $giro en ≈${kotlin.math.ceil(p.hastaGiroMetros!!).toInt()} m (sentido de ruta)" else "")
                }
                is ProgresoRutaPeatonal.Fuera -> if (lecturasFuera >= 3) "Fuera del recorrido estimado." else "Comprobando posición respecto del recorrido…"
                ProgresoRutaPeatonal.Ambiguo -> "Posición ambigua entre senderos."
                ProgresoRutaPeatonal.SinPrecision, null -> "Esperando señal GPS suficiente para seguir la ruta."
            }
            Text(estadoProgreso, style = MaterialTheme.typography.bodyMedium)
            if (lecturasFuera >= 3 && !calcularRuta) {
                val cercano = remember(datosRutas, posicion, haciaDestino) {
                    posicion?.takeIf { it.precisionMetros <= 15f }?.let { p ->
                        datosRutas?.grafo?.let { puntoSenderoCercanoCampus(it,p,haciaDestino) }
                    }?.takeIf { it.metros <= 15 }
                }
                cercano?.let {
                    BotonCampus(
                        texto = "Recalcular desde sendero cercano (≈${kotlin.math.ceil(it.metros).toInt()} m directos)",
                        tipo = TipoBoton.TEXTO,
                        onClick = {
                            nuevoOrigen = it.acceso; modoPunto = null; seguirCamara = false; calcularRuta = true
                        },
                    )
                }
            }
        }
        if (cargandoRutas) Text("Cargando senderos…", style = MaterialTheme.typography.bodySmall)
        if (mensajeRuta.isNotBlank()) Text(mensajeRuta, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodySmall)
        if (ruta != null) Text("Recorrido referencial · verifica accesos y condiciones.", style = MaterialTheme.typography.labelSmall)
        if (solicitar) Text("GPS activo solo en esta pantalla; no se guarda la ubicación.", style = MaterialTheme.typography.labelSmall)
        Text(if (local.tieneCartografia) "© OpenStreetMap contributors · ODbL" else "Catálogo · coordenadas aproximadas", style = MaterialTheme.typography.labelSmall)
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
                            BotonCampus(
                                texto = "Ver ficha",
                                tipo = TipoBoton.TEXTO,
                                onClick = { seleccion = emptyList(); alAbrirDetalle(e.codigo) },
                            )
                            if (datosRutas != null) {
                                BotonCampus(
                                    texto = "Cómo llegar",
                                    tipo = TipoBoton.TEXTO,
                                    onClick = { seleccion = emptyList(); elegirDestino(e.codigo) },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                BotonCampus(
                    texto = "Cerrar",
                    tipo = TipoBoton.TEXTO,
                    onClick = { seleccion = emptyList() },
                )
            },
            dismissButton = {
                if (seleccion.size > 1 && vista.puedeAmpliar) {
                    BotonCampus(
                        texto = "Ampliar grupo",
                        tipo = TipoBoton.TEXTO,
                        onClick = {
                            vista.ampliar(seleccion.map { it.longitud }.average(), seleccion.map { it.latitud }.average())
                            seleccion = emptyList()
                        },
                    )
                }
            },
        )
    }
}
