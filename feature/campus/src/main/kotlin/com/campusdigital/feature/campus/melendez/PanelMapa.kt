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

@OptIn(ExperimentalMaterial3Api::class)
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
    selectorModo: (@Composable () -> Unit)? = null,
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
    var zoomInClicks by remember { mutableIntStateOf(0) }
    var zoomOutClicks by remember { mutableIntStateOf(0) }
    var mostrarCapas by remember { mutableStateOf(false) }
    var panelExpandido by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(ctx) { detalle = AlmacenPlano.detalle(ctx) }
    val recorrido = ruta?.getOrNull()
    @Composable
    fun dibujo(mod: Modifier) {
        Plano(campus, visibles, destino, recorrido, punto?.takeIf(campus::dentro),
            ilustrado = ilustrado, grande = !compacto, vistaCompleta = general, modifier = mod,
            centrar = cercano != null && !general, orientar = enRuta && frente,
            precision = precision, reinicio = reinicio, detalle = detalle?.takeIf { mostrarDetalle },
            zoomIn = zoomInClicks, zoomOut = zoomOutClicks,
            alEntrada = { e ->
                if (destino != null) desde(e)
                else {
                    puerta = campus.puertas.indexOf(e)
                    aviso = "Salida por ${e.nombre}. Selecciona un edificio."
                    pantallaCompleta = false
                    panelExpandido = true
                }
            }) { edificio ->
                if (compacto) {
                    val id = edificio?.id ?: objetivo
                    alAmpliarConRuta?.invoke(id, enRuta && id == objetivo) ?: ampliar(id)
                } else if (edificio != null && !(enRuta && edificio == destino)) {
                    elegir(edificio.id)
                    panelExpandido = true
                }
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
    val esquema = MaterialTheme.colorScheme
    if (pantallaCompleta) {
        Dialog(onDismissRequest = { pantallaCompleta = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = esquema.surface) {
                Column(Modifier.safeDrawingPadding().padding(12.dp)) {
                    Text(destino?.let { "${it.id} · ${it.nombre}" } ?: "Campus Meléndez",
                        style = MaterialTheme.typography.titleMedium, color = esquema.onSurface)
                    recorrido?.let { Text("${it.metros} m · ${it.minutosAPie()} min a pie", color = esquema.onSurfaceVariant) }
                    if (aviso.isNotBlank()) Text(aviso, style = MaterialTheme.typography.bodySmall, color = esquema.primary)
                    dibujo(Modifier.fillMaxWidth().weight(1f))
                    if (destino != null && !enRuta) TextButton(onClick = { elegir(destino.id, true) }) {
                        Text("Cómo llegar")
                    }
                    controles()
                    Text("© OpenStreetMap contributors · ODbL", style = MaterialTheme.typography.labelSmall, color = esquema.onSurfaceVariant)
                }
            }
        }
    }
    if (compacto) {
        Column(modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        alAmpliarConRuta?.invoke(id, false) ?: ampliar(id)
                    }) { Text("Ver $id") }
                    if (id == null) Text("Sin edificio identificado para esta clase.", style = MaterialTheme.typography.bodySmall)
                }
            } else if (!errorAgenda) Text("Sin clases programadas en el periodo actual.", style = MaterialTheme.typography.bodySmall)
            if (objetivo != null) {
                Text(if (destino == null) "$objetivo · Sin ruta verificada. Consulta la ficha."
                    else "${destino.id} · ${destino.nombre}")
            }
            if (!pantallaCompleta) dibujo(Modifier.fillMaxWidth().height(185.dp)
                .onGloballyPositioned { visible = it.boundsInWindow().height > 1f })
            else Spacer(Modifier.height(185.dp))
            if (aviso.isNotBlank()) Text(aviso, style = MaterialTheme.typography.bodySmall)
            if (enRuta && destino != null) {
                val r = ruta?.getOrNull()
                if (r == null) Text(if (ruta == null && accesos?.isEmpty() != true) "Calculando…" else "Sin ruta. Cambia el origen.")
                else {
                    val desde = if (cercano != null) "Mi ubicación" else entrada?.nombre.orEmpty()
                    Text("Desde $desde · ${r.metros} m · ≈ ${r.minutosAPie()} min")
                }
                BotonCampus(
                    texto = "Detener",
                    tipo = TipoBoton.TEXTO,
                    onClick = { navegar = false; usarGps = false; detenerHasta = clave; aviso = "" },
                )
            } else if (destino != null) {
                BotonCampus(texto = "Cómo llegar", onClick = {
                    alAmpliarConRuta?.invoke(destino.id, true) ?: ampliar(destino.id)
                })
            }
            BotonCampus(
                texto = "Ampliar mapa",
                tipo = TipoBoton.TEXTO,
                onClick = { alAmpliarConRuta?.invoke(objetivo, enRuta) ?: ampliar(objetivo) },
            )
        }
        return
    }

    // === MODO ATLAS INMERSIVO A PANTALLA COMPLETA ===
    val resultados = remember(busqueda, edificios) {
        if (busqueda.isBlank()) emptyList()
        else {
            val exacto = identificar(busqueda, edificios)
            (listOfNotNull(exacto) + campus.buscar(busqueda).map { it.id } +
                edificios.filter { !it.esProyectadoOPendiente() && it.nombreCompleto.contains(busqueda.trim(), true) }
                    .map { it.codigo }).distinct().take(20)
        }
    }
    Box(modifier = modifier.fillMaxSize()) {
        // 1. Mapa a pantalla completa sin márgenes laterales
        if (!pantallaCompleta) {
            dibujo(Modifier.fillMaxSize().onGloballyPositioned { visible = it.boundsInWindow().height > 1f })
        }

        // 2. Encabezado flotante compacto + buscador flotante con resultados sobre el mapa
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = esquema.surface.copy(alpha = 0.92f),
                border = androidx.compose.foundation.BorderStroke(1.dp, esquema.outlineVariant.copy(alpha = 0.45f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier.size(30.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp),
                            color = esquema.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(1.dp, esquema.secondary.copy(alpha = 0.45f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    com.campusdigital.core.designsystem.iconos.IconosCampus.Map,
                                    contentDescription = null,
                                    tint = esquema.onSurface,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Text(
                            "Campus",
                            style = MaterialTheme.typography.titleMedium,
                            color = esquema.onSurface,
                        )
                        Text(
                            "· Sede Meléndez",
                            style = MaterialTheme.typography.bodySmall,
                            color = esquema.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    androidx.compose.foundation.text.BasicTextField(
                        value = busqueda,
                        onValueChange = { busqueda = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = esquema.onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(esquema.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            resultados.firstOrNull()?.let {
                                elegir(it)
                                panelExpandido = true
                            }
                        }),
                        decorationBox = { innerTextField ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 38.dp),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                                color = esquema.surfaceVariant.copy(alpha = 0.55f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, esquema.outlineVariant.copy(alpha = 0.55f)),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        com.campusdigital.core.designsystem.iconos.IconosCampus.Place,
                                        contentDescription = null,
                                        tint = esquema.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Box(Modifier.weight(1f)) {
                                        if (busqueda.isEmpty()) {
                                            Text(
                                                "Edificio, aula o nombre",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = esquema.onSurfaceVariant.copy(alpha = 0.85f),
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            }
                        },
                    )

                    selectorModo?.invoke()
                }
            }

            // Resultados flotantes sobre el mapa
            androidx.compose.animation.AnimatedVisibility(visible = busqueda.isNotBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                    color = esquema.surface.copy(alpha = 0.96f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, esquema.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(8.dp)) {
                        if (resultados.isEmpty()) {
                            Text(
                                "Sin coincidencias. Prueba el listado completo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = esquema.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp),
                            )
                        } else {
                            resultados.forEach { id ->
                                val nombre = edificios.find { it.codigo == id }?.nombreCompleto ?: campus.edificios[id]?.nombre.orEmpty()
                                BotonCampus(
                                    texto = "$id · $nombre",
                                    tipo = TipoBoton.TEXTO,
                                    onClick = {
                                        elegir(id)
                                        panelExpandido = true
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Aviso contextual de horario o estado (sin ocupar espacio permanente)
            if (busqueda.isBlank() && (errorAgenda || (proxima != null && minutos != null && minutos in 1L..30L) || aviso.isNotBlank())) {
                Surface(
                    onClick = { panelExpandido = true },
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                    color = esquema.surface.copy(alpha = 0.9f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, esquema.tertiary.copy(alpha = 0.7f)),
                ) {
                    val textoChip = when {
                        aviso.isNotBlank() -> aviso
                        errorAgenda -> "No se pudo leer el horario local."
                        proxima != null && conflicto -> "Clases simultáneas · Ver opciones"
                        proxima != null && proxima.enCurso -> "En curso · ${proxima.nombre}"
                        proxima != null -> "Clase en $minutos min · ${proxima.nombre}"
                        else -> ""
                    }
                    Text(
                        textoChip,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = esquema.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        // 3. Controles verticales flotantes a la derecha (+, −, Capas, Ubicación)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BotonControlAtlas(
                etiqueta = "Acercar",
                onClick = { zoomInClicks++ },
            ) {
                Text("+", style = MaterialTheme.typography.titleLarge, color = esquema.onSurface)
            }
            BotonControlAtlas(
                etiqueta = "Alejar",
                onClick = { zoomOutClicks++ },
            ) {
                Text("−", style = MaterialTheme.typography.titleLarge, color = esquema.onSurface)
            }
            BotonControlAtlas(
                etiqueta = "Capas del atlas",
                activo = ilustrado || mostrarDetalle,
                onClick = { mostrarCapas = true },
            ) {
                Icon(
                    com.campusdigital.core.designsystem.iconos.IconosCampus.Map,
                    contentDescription = null,
                    tint = if (ilustrado || mostrarDetalle) esquema.onPrimary else esquema.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            BotonControlAtlas(
                etiqueta = "Mi ubicación",
                activo = usarGps,
                onClick = {
                    general = false
                    reinicio++
                    if (permisoCampus(ctx) == PermisoCampus.PRECISO) {
                        usarGps = !usarGps
                        if (usarGps) aviso = "Buscando posición…"
                    } else {
                        pendiente = destino?.id
                        permiso.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                    }
                },
            ) {
                Icon(
                    com.campusdigital.core.designsystem.iconos.IconosCampus.Place,
                    contentDescription = null,
                    tint = if (usarGps) esquema.onPrimary else esquema.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // 4. Atribución OSM encima del panel inferior desplegable sobre la barra flotante
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, bottom = 74.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                color = esquema.surface.copy(alpha = 0.78f),
            ) {
                Text(
                    "© OpenStreetMap contributors · ODbL 1.0",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = esquema.onSurfaceVariant,
                )
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
                color = esquema.surface.copy(alpha = 0.94f),
                border = androidx.compose.foundation.BorderStroke(1.dp, esquema.outlineVariant.copy(alpha = 0.5f)),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    // Asa de arrastre visual
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            modifier = Modifier.width(38.dp).height(4.dp),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            color = esquema.onSurfaceVariant.copy(alpha = 0.55f),
                        ) {}
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                destino?.let { "${it.id} · ${it.nombre}" } ?: objetivo ?: "Explorar campus",
                                style = MaterialTheme.typography.titleMedium,
                                color = esquema.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                when {
                                    enRuta && recorrido != null -> {
                                        val desde = if (cercano != null) "Mi ubicación" else entrada?.nombre.orEmpty()
                                        "Desde $desde · ${recorrido.metros} m · ≈ ${recorrido.minutosAPie()} min"
                                    }
                                    enRuta -> "Calculando ruta…"
                                    else -> "Mapa disponible sin conexión"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = esquema.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { panelExpandido = !panelExpandido }) {
                            Icon(
                                if (panelExpandido) {
                                    com.campusdigital.core.designsystem.iconos.IconosCampus.ExpandMore
                                } else {
                                    com.campusdigital.core.designsystem.iconos.IconosCampus.ExpandLess
                                },
                                contentDescription = if (panelExpandido) "Contraer panel" else "Expandir panel",
                                tint = esquema.onSurface,
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(visible = panelExpandido) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (proxima != null) {
                                val titulo = when {
                                    conflicto -> "Clases simultáneas"
                                    proxima.enCurso -> "En curso"
                                    minutos != null && minutos in 1L..30L -> "Clase en $minutos min"
                                    else -> "Próxima clase"
                                }
                                Text(titulo, style = MaterialTheme.typography.labelLarge, color = esquema.tertiary)
                                candidatas.forEach { sesion ->
                                    Text(sesion.nombre, style = MaterialTheme.typography.titleSmall, color = esquema.onSurface)
                                    Text(sesion.detalle(), style = MaterialTheme.typography.bodySmall, color = esquema.onSurfaceVariant)
                                    val id = sesion.edificio
                                    if (id != null && (conflicto || objetivo != id)) {
                                        TextButton(onClick = { elegir(id) }) { Text("Ver $id") }
                                    }
                                }
                            } else if (!errorAgenda) {
                                Text("Sin clases programadas en el periodo actual.", style = MaterialTheme.typography.bodySmall, color = esquema.onSurfaceVariant)
                            }

                            if (enRuta && destino != null) {
                                val r = ruta?.getOrNull()
                                if (r != null) {
                                    val llegada = ahora.plusMinutes(r.minutosAPie().toLong())
                                    Text("Llegada aprox. ${llegada.format(DateTimeFormatter.ofPattern("HH:mm"))}", color = esquema.onSurface)
                                    if (proxima != null && destino.id == proxima.edificio && !proxima.enCurso && llegada.isAfter(proxima.inicio)) {
                                        Text("La llegada estimada es después del inicio de clase.", color = esquema.tertiary, style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(campus.aviso(destino, r), style = MaterialTheme.typography.bodySmall, color = esquema.onSurfaceVariant)
                                }
                                BotonCampus(
                                    texto = "Detener",
                                    tipo = TipoBoton.TEXTO,
                                    onClick = { navegar = false; usarGps = false; detenerHasta = clave; aviso = "" },
                                )
                                Text("Punto de partida", style = MaterialTheme.typography.titleSmall, color = esquema.onSurface)
                                val proximaGps = punto?.let { p -> campus.puertas.minByOrNull { campus.puntos[it.nodo].distancia(p) } }
                                accesos.orEmpty().forEach { opcion ->
                                    val e = opcion.puerta
                                    val rPuerta = opcion.camino
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { desde(e) }, modifier = Modifier.weight(1f)) { Text(e.nombre) }
                                        Column(Modifier.weight(1f)) {
                                            Text("${campus.puertas.indexOf(e)+1} · ${rPuerta.metros} m · ${rPuerta.minutosAPie()} min", style = MaterialTheme.typography.bodySmall)
                                            if (e == recomendada) Text("Recomendada", color = esquema.outlineVariant, style = MaterialTheme.typography.labelSmall)
                                            if (e == entrada && cercano == null) Text("Seleccionada", color = esquema.secondary, style = MaterialTheme.typography.labelSmall)
                                            if (e == proximaGps) Text("Más cerca del GPS", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                Text(
                                    "El tiempo cuenta desde la portería o el sendero cercano. Comprueba el horario y el acceso peatonal.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = esquema.onSurfaceVariant,
                                )
                            } else if (destino != null) {
                                BotonCampus(texto = "Cómo llegar", onClick = { elegir(destino.id, true) }, modifier = Modifier.fillMaxWidth())
                            }

                            if (objetivo != null) {
                                citas.filter { it.edificio == objetivo && it !in candidatas && it !in actuales }.forEach { sesion ->
                                    Text(sesion.nombre + " · " + sesion.detalle(), style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (edificios.any { it.codigo == objetivo }) {
                                        BotonCampus(texto = "Ver ficha", tipo = TipoBoton.SECUNDARIO, onClick = { abrirFicha(objetivo) }, modifier = Modifier.weight(1f))
                                    }
                                    BotonCampus(texto = "Vista general", tipo = TipoBoton.TEXTO, onClick = { elegir(null) }, modifier = Modifier.weight(1f))
                                }
                            }
                            controles()
                        }
                    }
                }
            }
        }
    }

    // Hoja de capas y ajustes del Atlas
    if (mostrarCapas) {
        ModalBottomSheet(
            onDismissRequest = { mostrarCapas = false },
            containerColor = esquema.surface,
            contentColor = esquema.onSurface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Capas y preferencias del Atlas", style = MaterialTheme.typography.titleLarge, color = esquema.onSurface)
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
                Text("Preferencia de ruta", style = MaterialTheme.typography.titleSmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = preferir, onClick = { preferir = true }, label = { Text("Priorizar senderos") })
                    FilterChip(selected = !preferir, onClick = { preferir = false }, label = { Text("Menor distancia") })
                }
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
                controles()
            }
        }
    }
}

@Composable
private fun BotonControlAtlas(
    etiqueta: String,
    onClick: () -> Unit,
    activo: Boolean = false,
    contenido: @Composable () -> Unit,
) {
    val esquema = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        color = if (activo) esquema.primary else esquema.surface.copy(alpha = 0.94f),
        border = androidx.compose.foundation.BorderStroke(1.dp, esquema.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            contenido()
        }
    }
}
