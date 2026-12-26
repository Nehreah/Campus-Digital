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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.horizontalScroll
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
    var ilustrado by opcionAtlas()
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
    var pantallaCompleta by rememberSaveable { mutableStateOf(false) }
    val enPrimerPlano = ciclo == Lifecycle.State.RESUMED
    val activo = (visible || pantallaCompleta) && ciclo == Lifecycle.State.RESUMED
    val zona = remember { ZoneId.of("America/Bogota") }
    var ahora by remember { mutableStateOf(LocalDateTime.now(zona)) }
    LaunchedEffect(enPrimerPlano) {
        while (enPrimerPlano) {
            ahora = LocalDateTime.now(zona)
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val citas = remember(bloques, edificios, ahora) { agenda(bloques, edificios, ahora) }
    val actuales = citas.filter { it.enCurso }
    val futuras = citas.filterNot { it.enCurso }
    val proxima = futuras.firstOrNull() ?: actuales.firstOrNull()
    val candidatas = if (futuras.isNotEmpty()) futuras.takeWhile { it.inicio == proxima?.inicio } else actuales
    val sugerida = candidatas.map { it.edificio }.distinct().singleOrNull()
    val conflicto = candidatas.size > 1
    var general by rememberSaveable { mutableStateOf(true) }
    var frente by rememberSaveable { mutableStateOf(true) }
    var preferir by rememberSaveable { mutableStateOf(true) }
    var reinicio by remember { mutableIntStateOf(0) }
    var busqueda by rememberSaveable { mutableStateOf("") }
    var manual by rememberSaveable { mutableStateOf<String?>(null) }
    var navegar by rememberSaveable { mutableStateOf(false) }
    var puerta by rememberSaveable { mutableIntStateOf(-1) }
    var detenerHasta by rememberSaveable { mutableStateOf("") }
    var usarGps by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf("") }
    fun elegir(id: String?, conRuta: Boolean = false) {
        general = id == null || conRuta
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
    val objetivo = manual ?: sugerida?.takeUnless { conflicto }
    val destino = campus.edificios[objetivo]?.takeUnless { it.id in Campus.enRevision }
    val clave = proxima?.let { "$clavePerfil|${it.inicio}|${it.edificio}" }.orEmpty()
    val minutos = proxima?.let { (Duration.between(ahora, it.inicio).toMillis() + 59_999) / 60_000 }
    val previa = !errorAgenda && manual == null && !conflicto && proxima?.enCurso == false &&
        minutos != null && minutos in 1L..30L && detenerHasta != clave

    val propios = citas.mapNotNull { campus.edificios[it.edificio] }.filterNot { it.id in Campus.enRevision }
    val visibles = (propios + listOfNotNull(destino)).distinctBy { it.id }
    val preferencias = remember(ctx) { ctx.getSharedPreferences("mapa_melendez", 0) }
    val clavePorteria = if (clavePerfil.isBlank()) "porteria" else "porteria_$clavePerfil"
    val guardada = remember(clavePorteria, puerta) { preferencias.getString(clavePorteria, null) }
    val claveSeguimientoPrevio = if (clavePerfil.isBlank()) "seguimiento_previo" else "seguimiento_previo_$clavePerfil"
    var seguimientoPrevio by remember(claveSeguimientoPrevio) {
        mutableStateOf(preferencias.getBoolean(claveSeguimientoPrevio, false))
    }
    val enRuta = destino != null && (navegar || (previa && (compacto || seguimientoPrevio)))
    LaunchedEffect(seguimientoPrevio, previa, sugerida, conflicto, destino, clavePerfil) {
        if (seguimientoPrevio && previa && !conflicto && sugerida != null &&
            destino != null && destino.id == sugerida && permisoCampus(ctx) == PermisoCampus.PRECISO) {
            usarGps = true
            general = false
        }
    }
    val accesos = key(destino, enRuta, preferir) {
        val lista by produceState<List<Acceso>?>(null) {
            if (enRuta && destino != null) value = withContext(Dispatchers.Default) {
                campus.accesos(destino.nodo, preferir) { !isActive }
            }
        }
        lista
    }
    val recomendada = accesos?.firstOrNull()?.puerta
    fun desde(e: Entrada) {
        usarGps = false
        navegar = true
        manual = objetivo
        general = true
        puerta = campus.puertas.indexOf(e)
        preferencias.edit().putString(clavePorteria, e.nombre).apply()
        aviso = ""
        reinicio++
    }
    var pendiente by remember { mutableStateOf<String?>(null) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        usarGps = pendiente != null && pendiente == destino?.id && enRuta && permisoCampus(ctx) == PermisoCampus.PRECISO
        pendiente = null
        aviso = if (usarGps) "Buscando posición…" else "Sin ubicación precisa. Elige una portería."
    }
    var precision by remember { mutableStateOf<Float?>(null) }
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
                                    precision = lectura.precisionMetros
                                    val meta = destino?.let { campus.puntos[it.nodo] }
                                    if (destino != null && meta != null &&
                                        filtro.llegada(meta, lectura.precisionMetros, instanteMs)) {
                                        aviso = "Estás cerca de ${destino.id}. Comprueba el acceso."
                                        navegar = false
                                        detenerHasta = clave
                                        usarGps = false
                                        cancel()
                                    } else {
                                        aviso = when {
                                            !campus.dentro(p) -> "Fuera del campus. Se propone una entrada, sin ruta exterior."
                                            campus.ajustar(p) == null -> "Sin sendero a menos de 25 m. Se usa una portería."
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
    val cercano = remember(punto) { punto?.let(campus::ajustar) }
    val exterior = punto?.takeUnless(campus::dentro)
    val entrada = exterior?.let { p -> campus.puertas.minByOrNull { campus.puntos[it.nodo].distancia(p) } }
        ?: campus.puertas.getOrNull(puerta)
        ?: campus.puertas.find { it.nombre == guardada }
        ?: recomendada
    val origen = entrada?.nodo
    val ruta = key(origen, cercano, destino, enRuta, preferir, accesos) {
        val calculo by produceState<Result<Ruta?>?>(null) {
            if (enRuta && destino != null && cercano != null) {
                value = withContext(Dispatchers.Default) {
                    Result.success(campus.desdeSendero(cercano, destino.nodo, preferir) { !isActive })
                }
            } else if (enRuta && origen != null && destino != null) {
                value = withContext(Dispatchers.Default) {
                    val guardadaRuta = accesos?.find { it.puerta.nodo == origen }?.camino
                    Result.success(guardadaRuta ?: campus.ruta(origen, destino.nodo, preferir) { !isActive })
                }
            }
        }
        calculo
    }
    var detalle by remember { mutableStateOf<File?>(null) }
    var mostrarDetalle by rememberSaveable { mutableStateOf(preferencias.getBoolean("detalle", false)) }
    LaunchedEffect(ctx) { detalle = AlmacenPlano.detalle(ctx) }
    val recorrido = ruta?.getOrNull()
    @Composable
    fun dibujo(mod: Modifier) {
        Plano(campus, visibles, destino, recorrido, punto?.takeIf(campus::dentro),
            ilustrado = ilustrado, grande = !compacto, vistaCompleta = general, modifier = mod,
            centrar = cercano != null && !general, orientar = enRuta && frente,
            precision = precision, reinicio = reinicio, detalle = detalle?.takeIf { mostrarDetalle },
            alEntrada = { e ->
                if (destino != null) desde(e)
                else {
                    puerta = campus.puertas.indexOf(e)
                    aviso = "Salida por ${e.nombre}. Selecciona un edificio."
                    pantallaCompleta = false
                }
            }) { edificio ->
                if (compacto) {
                    val id = edificio?.id ?: objetivo
                    alAmpliarConRuta?.invoke(id, enRuta && id == objetivo) ?: ampliar(id)
                } else if (edificio != null && !(enRuta && edificio == destino)) elegir(edificio.id)
            }
    }
    @Composable
    fun controles() {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            TextButton(onClick = { general = !general; reinicio++ }) {
                Text(if (general) "Acercar" else if (enRuta) "Ruta completa" else "Todo el campus")
            }
            TextButton(onClick = { reinicio++ }) { Text("Centrar") }
            if (enRuta) TextButton(onClick = { frente = !frente || general; general = false; reinicio++ }) {
                Text(if (frente && !general) "Norte arriba" else "Camino al frente")
            }
            TextButton(onClick = { pantallaCompleta = !pantallaCompleta }) {
                Text(if (pantallaCompleta) "Volver" else "Ampliar")
            }
        }
    }
    if (pantallaCompleta) {
        Dialog(onDismissRequest = { pantallaCompleta = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize()) {
                Column(Modifier.safeDrawingPadding().padding(12.dp)) {
                    Text(destino?.let { "${it.id} · ${it.nombre}" } ?: "Campus Meléndez",
                        style = MaterialTheme.typography.titleMedium)
                    recorrido?.let { Text("${it.metros} m · ${it.minutosAPie()} min a pie") }
                    if (aviso.isNotBlank()) Text(aviso, style = MaterialTheme.typography.bodySmall)
                    dibujo(Modifier.fillMaxWidth().weight(1f))
                    if (destino != null && !enRuta) TextButton(onClick = { elegir(destino.id, true) }) {
                        Text("Cómo llegar")
                    }
                    controles()
                    Text("© OpenStreetMap contributors · ODbL", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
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
        if (errorAgenda) Text("No se pudo leer el horario local.", style = MaterialTheme.typography.bodySmall)
        if (proxima != null) {
            val titulo = when {
                conflicto -> "Clases simultáneas"
                proxima.enCurso -> "En curso"
                minutos != null && minutos in 1L..30L -> "Clase en $minutos min"
                else -> "Próxima clase"
            }
            Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            candidatas.forEach { sesion ->
                Text(sesion.nombre, style = MaterialTheme.typography.titleMedium)
                Text(sesion.detalle(), style = MaterialTheme.typography.bodyMedium)
                val id = sesion.edificio
                if (id != null && (conflicto || objetivo != id)) TextButton(onClick = {
                    if (compacto) alAmpliarConRuta?.invoke(id, false) ?: ampliar(id) else elegir(id)
                }) { Text("Ver $id") }
                if (id == null) Text("Sin edificio identificado para esta clase.", style = MaterialTheme.typography.bodySmall)
            }
            if (!proxima.enCurso) actuales.forEach { sesion ->
                Text("En curso · ${sesion.nombre} · ${sesion.detalle()}", style = MaterialTheme.typography.bodySmall)
            }
        } else if (!errorAgenda) Text("Sin clases programadas en el periodo actual.", style = MaterialTheme.typography.bodySmall)
        if (objetivo != null) {
            Text(if (destino == null) "$objetivo · Sin ruta verificada. Consulta la ficha."
                else "${destino.id} · ${destino.nombre}")
        }
        val alto = if (compacto) 185.dp else (LocalConfiguration.current.screenHeightDp.dp * .45f).coerceIn(250.dp, 510.dp)
        val caja = if (ilustrado && !compacto) Modifier.fillMaxWidth().aspectRatio(8f / 9f)
            else Modifier.fillMaxWidth().height(alto)
        if (!pantallaCompleta) dibujo(caja
            .onGloballyPositioned { visible = it.boundsInWindow().height > 1f })
        else Spacer(Modifier.height(alto))
        if (!compacto) controles()
        if (aviso.isNotBlank()) Text(aviso, style = MaterialTheme.typography.bodySmall)
        Text("© OpenStreetMap contributors · ODbL 1.0 · openstreetmap.org/copyright",
            style = MaterialTheme.typography.labelSmall)
        if (enRuta && destino != null) {
            val r = ruta?.getOrNull()
            if (r == null) Text(if (ruta == null && accesos?.isEmpty() != true) "Calculando…" else "Sin ruta. Cambia el origen.")
            else {
                val desde = if (cercano != null) "Mi ubicación" else entrada?.nombre.orEmpty()
                val llegada = ahora.plusMinutes(r.minutosAPie().toLong())
                Text("Desde $desde · ${r.metros} m · ≈ ${r.minutosAPie()} min")
                Text("Llegada aprox. ${llegada.format(DateTimeFormatter.ofPattern("HH:mm"))}")
                if (proxima != null && destino.id == proxima.edificio && !proxima.enCurso &&
                    llegada.isAfter(proxima.inicio)) Text("La llegada estimada es después del inicio de clase.")

                Text(campus.aviso(destino, r), style = MaterialTheme.typography.bodySmall)
            }
            BotonCampus(
                texto = "Detener",
                tipo = TipoBoton.TEXTO,
                onClick = { navegar = false; usarGps = false; detenerHasta = clave; aviso = "" },
            )
            if (!compacto) {
                Text("Punto de partida", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = preferir, onClick = { preferir = true }, label = { Text("Priorizar senderos") })
                    FilterChip(selected = !preferir, onClick = { preferir = false }, label = { Text("Menor distancia") })
                }
                BotonCampus(texto = "Mi ubicación", tipo = TipoBoton.TEXTO, onClick = {
                    general = false
                    reinicio++
                    if (permisoCampus(ctx) == PermisoCampus.PRECISO) usarGps = true
                    else {
                        pendiente = destino.id
                        permiso.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                })
                val proximaGps = punto?.let { p -> campus.puertas.minByOrNull { campus.puntos[it.nodo].distancia(p) } }
                accesos.orEmpty().forEach { opcion ->
                    val e = opcion.puerta
                    val rPuerta = opcion.camino
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { desde(e) }, modifier = Modifier.weight(1f)) { Text(e.nombre) }
                        Column(Modifier.weight(1f)) {
                            Text("${campus.puertas.indexOf(e)+1} · ${rPuerta.metros} m · ${rPuerta.minutosAPie()} min")
                            if (e == recomendada) Text("Recomendada", color = MaterialTheme.colorScheme.primary)
                            if (e == entrada && cercano == null) Text("Seleccionada")
                            if (e == proximaGps) Text("Más cerca del GPS en línea recta")
                        }
                    }
                }
                Text("El tiempo cuenta desde la portería o el sendero cercano. Comprueba el horario y el acceso peatonal.",
                    style = MaterialTheme.typography.bodySmall)
            }
        } else if (destino != null) {
            BotonCampus(texto = "Cómo llegar", onClick = {
                if (compacto) alAmpliarConRuta?.invoke(destino.id, true) ?: ampliar(destino.id)
                else elegir(destino.id, true)
            })
        }
        if (compacto) BotonCampus(
            texto = "Ampliar mapa",
            tipo = TipoBoton.TEXTO,
            onClick = { alAmpliarConRuta?.invoke(objetivo, enRuta) ?: ampliar(objetivo) },
        )
        else {
            if (objetivo != null) {
                citas.filter { it.edificio == objetivo && it !in candidatas && it !in actuales }.forEach { sesion ->
                    Text(sesion.nombre + " · " + sesion.detalle())
                }
                if (edificios.any { it.codigo == objetivo }) {
                    BotonCampus(texto = "Ver ficha", tipo = TipoBoton.TEXTO, onClick = { abrirFicha(objetivo) })
                }
                BotonCampus(texto = "Vista general", tipo = TipoBoton.TEXTO, onClick = { elegir(null) })
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Atlas ilustrado de Cali", Modifier.weight(1f))
                Switch(checked = ilustrado, onCheckedChange = {
                    ilustrado = it
                    ctx.guardarAtlas(it)
                })
            }
            ControlDetalle(detalle, mostrarDetalle, {
                mostrarDetalle = it
                preferencias.edit().putBoolean("detalle", it).apply()
            }) { detalle = it }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Seguimiento GPS previo a clase (30 min)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(
                    checked = seguimientoPrevio,
                    onCheckedChange = { activoOptIn ->
                        seguimientoPrevio = activoOptIn
                        if (!activoOptIn && !navegar) usarGps = false
                        if (activoOptIn && permisoCampus(ctx) != PermisoCampus.PRECISO) {
                            pendiente = destino?.id
                            permiso.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        }
                        preferencias.edit().putBoolean(claveSeguimientoPrevio, activoOptIn).apply()
                    },
                )
            }
        }
    }
}
