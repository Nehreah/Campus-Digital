package com.campusdigital.feature.campus.melendez

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.feature.campus.*
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*

@Composable
fun MapaMelendez(
    edificios: List<EdificioCampus>,
    bloques: List<BloqueHorario>,
    solicitado: String?,
    consumir: () -> Unit,
    abrirFicha: (String) -> Unit,
    modifier: Modifier = Modifier,
    compacto: Boolean = false,
    ampliar: (String?) -> Unit = {},
    clavePerfil: String = "",
    errorAgenda: Boolean = false,
    iniciarNavegacion: Boolean = false,
    alAmpliarConRuta: ((String?, Boolean) -> Unit)? = null,
) {
    val ctx = LocalContext.current.applicationContext
    val datos by produceState<Result<Campus>?>(null, ctx) {
        value = try {
            Result.success(AlmacenPlano.abrir(ctx))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    val campus = datos?.getOrNull()
    if (campus == null) {
        Text(if (datos == null) "Abriendo plano local…" else "Plano básico no disponible. Usa Listado o Puntos.", modifier)
        return
    }
    var visible by remember { mutableStateOf(false) }
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val activo = visible && ciclo == Lifecycle.State.RESUMED
    val zona = remember { ZoneId.of("America/Bogota") }
    var ahora by remember { mutableStateOf(LocalDateTime.now(zona)) }
    LaunchedEffect(activo) {
        while (activo) {
            ahora = LocalDateTime.now(zona)
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val citas = remember(bloques, edificios, ahora) { agenda(bloques, edificios, ahora) }
    val proxima = citas.firstOrNull()
    val candidatas = citas.takeWhile { it.enCurso || it.inicio == proxima?.inicio }
    val sugerida = candidatas.map { it.edificio }.distinct().singleOrNull()
    val conflicto = candidatas.size > 1 && sugerida == null
    var busqueda by rememberSaveable { mutableStateOf("") }
    var manual by rememberSaveable { mutableStateOf<String?>(null) }
    var navegar by rememberSaveable { mutableStateOf(false) }
    var puerta by rememberSaveable { mutableIntStateOf(-1) }
    var detenerHasta by rememberSaveable { mutableStateOf("") }
    var usarGps by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf("") }
    fun elegir(id: String?, conRuta: Boolean = false) {
        manual = id
        navegar = conRuta
        usarGps = false
        aviso = ""
        busqueda = ""
    }
    LaunchedEffect(solicitado, edificios) {
        if (solicitado != null) {
            elegir(identificar(solicitado, edificios) ?: solicitado, iniciarNavegacion)
            if (edificios.isNotEmpty() || codigo(solicitado) != null) consumir()
        }
    }
    val objetivo = manual ?: if (compacto) sugerida else null
    val destino = campus.edificios[objetivo]?.takeUnless { it.id in Campus.enRevision }
    val clave = proxima?.let { "$clavePerfil|${it.inicio}|${it.edificio}" }.orEmpty()
    val minutos = proxima?.let { (Duration.between(ahora, it.inicio).toMillis() + 59_999) / 60_000 }
    val previa = compacto && manual == null && !conflicto && proxima?.enCurso == false &&
        minutos != null && minutos in 1L..30L && detenerHasta != clave
    val enRuta = destino != null && (navegar || previa)
    val propios = citas.mapNotNull { campus.edificios[it.edificio] }.filterNot { it.id in Campus.enRevision }
    val visibles = (propios + listOfNotNull(destino)).distinctBy { it.id }
    val preferencias = remember(ctx) { ctx.getSharedPreferences("mapa_melendez", 0) }
    val clavePorteria = if (clavePerfil.isBlank()) "porteria" else "porteria_$clavePerfil"
    val guardada = remember(clavePorteria) { preferencias.getString(clavePorteria, null) }
    val claveSeguimientoPrevio = if (clavePerfil.isBlank()) "seguimiento_previo" else "seguimiento_previo_$clavePerfil"
    var seguimientoPrevio by remember(claveSeguimientoPrevio) {
        mutableStateOf(preferencias.getBoolean(claveSeguimientoPrevio, false))
    }
    LaunchedEffect(seguimientoPrevio, previa, sugerida, conflicto, destino, clavePerfil) {
        if (seguimientoPrevio && previa && !conflicto && sugerida != null &&
            destino != null && destino.id == sugerida && permisoCampus(ctx) == PermisoCampus.PRECISO) {
            usarGps = true
        }
    }
    val recomendada by produceState<Int?>(null, destino, enRuta) {
        value = null
        if (enRuta && destino != null) value = withContext(Dispatchers.Default) {
            campus.puertas.indices.minByOrNull { i ->
                campus.ruta(campus.puertas[i].nodo, destino.nodo) { !isActive }?.metros ?: Int.MAX_VALUE
            }
        }
    }
    var pendiente by remember { mutableStateOf<String?>(null) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        usarGps = pendiente != null && pendiente == destino?.id && enRuta && permisoCampus(ctx) == PermisoCampus.PRECISO
        pendiente = null
        aviso = if (usarGps) "Buscando posición…" else "Sin ubicación precisa. Elige una portería."
    }
    var posicion by remember(activo, usarGps, destino, enRuta, clavePerfil) { mutableStateOf<Punto?>(null) }
    LaunchedEffect(usarGps, activo, destino, enRuta, clavePerfil) {
        posicion = null
        if (usarGps && activo && enRuta) {
            val filtro = Seguimiento(campus)
            while (isActive && usarGps && activo && enRuta) {
                var pausaPendiente = 0L
                coroutineScope {
                    val recoleccion = launch {
                        seguirUbicacionCampus(ctx, LimitesCampus(-76.539, 3.367, -76.528, 3.381)).collect { estado ->
                            val lectura = when (estado) {
                                is ResultadoUbicacionCampus.Posicion -> estado.dato
                                is ResultadoUbicacionCampus.Fuera -> estado.dato
                                else -> null
                            }
                            if (lectura == null) {
                                posicion = null
                                aviso = "Sin lectura precisa. Se usa una portería."
                            } else {
                                val p = Punto.gps(lectura.latitud, lectura.longitud)
                                val instanteMs = lectura.instanteNanos / 1_000_000
                                if (filtro.registrar(p, lectura.precisionMetros, instanteMs,
                                        android.os.SystemClock.elapsedRealtime())) {
                                    posicion = p
                                    val meta = destino?.let { campus.puntos[it.nodo] }
                                    if (destino != null && meta != null &&
                                        filtro.llegada(meta, lectura.precisionMetros, instanteMs)) {
                                        aviso = "Llegaste a ${destino.id}."
                                        usarGps = false
                                        cancel()
                                    } else {
                                        aviso = when {
                                            !campus.dentro(p) -> "Fuera del campus. Se propone una entrada, sin ruta exterior."
                                            campus.cercano(p) == null -> "Sin sendero a menos de 45 m. Se usa una portería."
                                            else -> "Ubicación local activa."
                                        }
                                        val pausa = filtro.pausaExterior()
                                        if (pausa > 0L) {
                                            pausaPendiente = pausa
                                            cancel()
                                        }
                                    }
                                } else if (lectura.precisionMetros > 25f) {
                                    posicion = null
                                    aviso = "Precisión insuficiente. Se usa una portería."
                                }
                            }
                        }
                    }
                    recoleccion.join()
                }
                if (pausaPendiente > 0L && usarGps && activo && enRuta) delay(pausaPendiente)
                else break
            }
        }
    }
    val punto = posicion?.takeIf { activo && usarGps && enRuta }
    val cercano = remember(punto) { punto?.let(campus::cercano) }
    val exterior = punto?.takeUnless(campus::dentro)
    val entrada = exterior?.let { p -> campus.puertas.minByOrNull { campus.puntos[it.nodo].distancia(p) } }
        ?: campus.puertas.getOrNull(puerta)
        ?: campus.puertas.find { it.nombre == guardada }
        ?: recomendada?.let { campus.puertas[it] }
    val origen = cercano ?: entrada?.nodo
    val ruta = key(origen, destino, enRuta) {
        val calculo by produceState<Result<Ruta?>?>(null) {
            if (enRuta && origen != null && destino != null) {
                value = withContext(Dispatchers.Default) {
                    Result.success(campus.ruta(origen, destino.nodo) { !isActive })
                }
            }
        }
        calculo
    }
    var detalle by remember { mutableStateOf<File?>(null) }
    var mostrarDetalle by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(ctx) { detalle = AlmacenPlano.detalle(ctx) }
    val cuerpo = if (compacto) modifier else modifier.verticalScroll(rememberScrollState())
    Column(cuerpo.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compacto) {
            val resultados = remember(busqueda, edificios) {
                if (busqueda.isBlank()) emptyList()
                else {
                    val exacto = identificar(busqueda, edificios)
                    (listOfNotNull(exacto) + campus.buscar(busqueda).map { it.id } +
                        edificios.filter { !it.esProyectadoOPendiente() && it.nombreCompleto.contains(busqueda.trim(), true) }
                            .map { it.codigo }).distinct().take(20)
                }
            }
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Edificio, aula o nombre") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    resultados.firstOrNull()?.let { elegir(it) }
                }),
            )
            if (busqueda.isNotBlank()) {
                if (resultados.isEmpty()) Text("Sin coincidencias. Prueba el listado completo.")
                Column(Modifier.heightIn(max = 190.dp).verticalScroll(rememberScrollState())) {
                    resultados.forEach { id ->
                        val nombre = edificios.find { it.codigo == id }?.nombreCompleto ?: campus.edificios[id]?.nombre.orEmpty()
                        BotonCampus(texto = "$id · $nombre", tipo = TipoBoton.TEXTO, onClick = { elegir(id) })
                    }
                }
            }
        }
        if (compacto && errorAgenda && proxima == null) {
            Text("No se pudo leer el horario local.", style = MaterialTheme.typography.bodySmall)
        }
        if (compacto && proxima != null) {
            Text(when {
                conflicto -> "Clases simultáneas"
                proxima.enCurso -> "En curso · ${proxima.nombre}"
                previa -> "${proxima.nombre} en $minutos min"
                else -> "${proxima.nombre} · ${proxima.inicio.format(DateTimeFormatter.ofPattern("dd/MM HH:mm"))}"
            }, style = MaterialTheme.typography.titleMedium)
            if (conflicto) candidatas.forEach { sesion ->
                BotonCampus(
                    texto = sesion.nombre,
                    tipo = TipoBoton.TEXTO,
                    onClick = { alAmpliarConRuta?.invoke(sesion.edificio, false) ?: ampliar(sesion.edificio) },
                )
            }
        }
        if (objetivo != null) {
            Text(if (destino == null) "$objetivo · Sin ruta verificada. Consulta la ficha."
                else "${destino.id} · ${destino.nombre}")
        }
        Plano(campus, visibles, destino, ruta?.getOrNull(), punto?.takeIf(campus::dentro), !compacto,
            detalle?.takeIf { mostrarDetalle },
            Modifier.fillMaxWidth().height(if (compacto) 150.dp else 330.dp)
                .onGloballyPositioned { visible = it.boundsInWindow().height > 1f }) { edificio ->
            if (compacto) {
                val target = edificio?.id ?: objetivo
                alAmpliarConRuta?.invoke(target, enRuta) ?: ampliar(target)
            } else if (edificio != null) elegir(edificio.id)
        }
        Text("© OpenStreetMap contributors · ODbL 1.0 · openstreetmap.org/copyright",
            style = MaterialTheme.typography.labelSmall)
        if (enRuta && destino != null) {
            val r = ruta?.getOrNull()
            if (r == null) Text(if (ruta == null) "Calculando…" else "Sin ruta. Cambia el origen.")
            else {
                val desde = if (cercano != null) "Mi ubicación" else entrada?.nombre.orEmpty()
                Text("$desde · ${r.metros} m · ≈ ${(r.metros + 74) / 75} min")
                Text(campus.aviso(destino, r), style = MaterialTheme.typography.bodySmall)
            }
            BotonCampus(
                texto = "Detener",
                tipo = TipoBoton.TEXTO,
                onClick = { navegar = false; usarGps = false; detenerHasta = clave; aviso = "" },
            )
            if (!compacto) {
                Text("Punto de partida", style = MaterialTheme.typography.titleMedium)
                BotonCampus(
                    texto = "Mi ubicación",
                    tipo = TipoBoton.TEXTO,
                    onClick = {
                        if (permisoCampus(ctx) == PermisoCampus.PRECISO) usarGps = true
                        else {
                            pendiente = destino.id
                            permiso.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        }
                    },
                )
                if (aviso.isNotEmpty()) Text(aviso)
                campus.puertas.forEachIndexed { i, e ->
                    BotonCampus(
                        texto = e.nombre,
                        tipo = TipoBoton.TEXTO,
                        onClick = {
                            usarGps = false
                            aviso = ""
                            puerta = i
                            preferencias.edit().putString(clavePorteria, e.nombre).apply()
                        },
                    )
                }
            }
        } else if (destino != null && !compacto) {
            BotonCampus(texto = "Cómo llegar", onClick = { navegar = true })
        }
        if (compacto) BotonCampus(
            texto = "Ampliar mapa",
            tipo = TipoBoton.TEXTO,
            onClick = { alAmpliarConRuta?.invoke(objetivo, enRuta) ?: ampliar(objetivo) },
        )
        else {
            if (objetivo != null) {
                citas.filter { it.edificio == objetivo }.forEach { sesion ->
                    Text(sesion.nombre + " · " + sesion.inicio.format(DateTimeFormatter.ofPattern("dd/MM HH:mm")))
                }
                if (edificios.any { it.codigo == objetivo }) {
                    BotonCampus(texto = "Ver ficha", tipo = TipoBoton.TEXTO, onClick = { abrirFicha(objetivo) })
                }
                BotonCampus(texto = "Vista general", tipo = TipoBoton.TEXTO, onClick = { elegir(null) })
            }
            ControlDetalle(detalle, mostrarDetalle, { mostrarDetalle = it }) { detalle = it }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Seguimiento GPS previo a clase (30 min)", style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = seguimientoPrevio,
                    onCheckedChange = { activoOptIn ->
                        seguimientoPrevio = activoOptIn
                        preferencias.edit().putBoolean(claveSeguimientoPrevio, activoOptIn).apply()
                    },
                )
            }
        }
    }
}
