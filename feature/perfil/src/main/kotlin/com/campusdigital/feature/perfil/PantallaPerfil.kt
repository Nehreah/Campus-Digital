package com.campusdigital.feature.perfil

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.TarjetaCristalVioleta
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.RepositorioDePerfil
import com.campusdigital.feature.perfil.edicion.AccionesPerfil
import com.campusdigital.feature.perfil.edicion.EstadoPerfil
import com.campusdigital.feature.perfil.edicion.EventoPerfil
import com.campusdigital.feature.perfil.edicion.FormularioPerfil
import com.campusdigital.feature.perfil.edicion.TarjetaEstudiante
import com.campusdigital.feature.perfil.edicion.ViewModelPerfil
import com.campusdigital.feature.perfil.edicion.textoPlanoDeTarjeta
import com.campusdigital.platform.share.CompartidorDeTarjeta
import com.campusdigital.platform.share.generarCodigoQr
import com.campusdigital.platform.share.tarjetaDeContacto
import kotlinx.coroutines.launch

/**
 * Pantalla de perfil conectada al repositorio local (plan 3.3).
 *
 * Muestra la tarjeta con los datos elegidos y permite editar todos los campos.
 * Al guardar avisa a la navegación con el perfil ya persistido.
 */
@Composable
fun PantallaPerfil(
    repositorio: RepositorioDePerfil,
    perfilInicial: Perfil,
    alGuardar: (Perfil) -> Unit,
    modifier: Modifier = Modifier,
    alAbrirBluetooth: (() -> Unit)? = null,
    moduloNoticias: (@Composable () -> Unit)? = null,
    moduloApariencia: (@Composable () -> Unit)? = null,
    moduloSeguridad: (@Composable () -> Unit)? = null,
) {
    val modelo: ViewModelPerfil =
        viewModel(key = "perfil") { ViewModelPerfil(repositorio, perfilInicial) }
    val estado by modelo.estado.collectAsStateWithLifecycle()

    LaunchedEffect(modelo, perfilInicial) { modelo.recibirPerfil(perfilInicial) }
    LaunchedEffect(modelo) {
        modelo.eventos.collect { evento ->
            when (evento) {
                is EventoPerfil.Guardado -> alGuardar(evento.perfil)
            }
        }
    }

    val acciones =
        remember(modelo) {
            AccionesPerfil(
                editar = modelo::iniciarEdicion,
                cancelar = modelo::cancelarEdicion,
                guardar = modelo::guardar,
                cambiarCampo = modelo::cambiarCampo,
                cambiarPreferencia = modelo::cambiarPreferencia,
            )
        }

    val manejadorDeEnlaces = LocalUriHandler.current
    val contexto = LocalContext.current
    val compartidor = remember(contexto) { CompartidorDeTarjeta(contexto) }
    val capaDeLaTarjeta = rememberGraphicsLayer()
    val compartir = recordarCompartir(compartidor, estado.perfil, capaDeLaTarjeta, alAbrirBluetooth)

    ContenidoPerfil(
        estado = estado,
        acciones = acciones,
        alAbrirPrivacidad = {
            runCatching { manejadorDeEnlaces.openUri(URL_POLITICA_DE_PRIVACIDAD) }
        },
        modifier = modifier,
        modificadorDeTarjeta =
            Modifier.drawWithContent {
                capaDeLaTarjeta.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(capaDeLaTarjeta)
            },
        compartir = compartir,
        moduloNoticias = moduloNoticias,
        moduloApariencia = moduloApariencia,
        moduloSeguridad = moduloSeguridad,
    )
}

/**
 * Prepara las acciones de compartir y mantiene su estado (plan 8.1 y 8.2).
 *
 * Se separa de [PantallaPerfil] para no alargar la pantalla y para que el
 * diálogo del QR se libere junto con el resto del estado.
 */
@Composable
private fun recordarCompartir(
    compartidor: CompartidorDeTarjeta,
    perfil: Perfil,
    capaDeLaTarjeta: GraphicsLayer,
    alAbrirBluetooth: (() -> Unit)?,
): EstadoDeCompartir {
    val ambito = rememberCoroutineScope()
    var compartiendo by remember { mutableStateOf(false) }
    var mensajeDeCompartir by remember { mutableStateOf<String?>(null) }
    var codigoQr by remember { mutableStateOf<Bitmap?>(null) }

    val alCompartirTexto: () -> Unit = {
        mensajeDeCompartir = compartirTexto(compartidor, perfil)
    }

    val alCompartirImagen: () -> Unit = {
        if (!compartiendo) {
            compartiendo = true
            ambito.launch {
                mensajeDeCompartir = compartirImagen(compartidor, capaDeLaTarjeta)
                compartiendo = false
            }
        }
    }

    val alCompartirContacto: () -> Unit = {
        if (!compartiendo) {
            compartiendo = true
            ambito.launch {
                mensajeDeCompartir = compartirContacto(compartidor, perfil)
                compartiendo = false
            }
        }
    }

    val alMostrarQr: () -> Unit = {
        when (val qr = generarCodigoQr(tarjetaDeContacto(perfil))) {
            is Resultado.Fallo -> mensajeDeCompartir = qr.error.mensaje
            is Resultado.Exito -> {
                mensajeDeCompartir = null
                codigoQr = qr.valor
            }
        }
    }

    codigoQr?.let { qr ->
        DialogoDeCodigoQr(qr = qr, alCerrar = { codigoQr = null })
    }

    return EstadoDeCompartir(
        alCompartirImagen = alCompartirImagen,
        alCompartirTexto = alCompartirTexto,
        alCompartirContacto = alCompartirContacto,
        alMostrarQr = alMostrarQr,
        alCompartirBluetooth = alAbrirBluetooth,
        compartiendo = compartiendo,
        mensaje = mensajeDeCompartir,
    )
}

/** Comparte el texto plano y devuelve el error para la pantalla, si lo hubo. */
private fun compartirTexto(
    compartidor: CompartidorDeTarjeta,
    perfil: Perfil,
): String? =
    when (
        val apertura =
            compartidor.abrirSelector(
                compartidor.intencionDeTexto(textoPlanoDeTarjeta(perfil)),
            )
    ) {
        is Resultado.Fallo -> apertura.error.mensaje
        is Resultado.Exito -> null
    }

/** Comparte la vCard y devuelve el error para la pantalla, si lo hubo. */
private suspend fun compartirContacto(
    compartidor: CompartidorDeTarjeta,
    perfil: Perfil,
): String? =
    when (val archivo = compartidor.guardarContacto(tarjetaDeContacto(perfil))) {
        is Resultado.Fallo -> archivo.error.mensaje
        is Resultado.Exito ->
            when (
                val apertura =
                    compartidor.abrirSelector(
                        compartidor.intencionDeContacto(archivo.valor),
                    )
            ) {
                is Resultado.Fallo -> apertura.error.mensaje
                is Resultado.Exito -> null
            }
    }

/**
 * Muestra el QR de la vCard para que otra persona lo escanee.
 *
 * El diálogo no guarda nada: la imagen vive mientras está abierto y se libera
 * al cerrarlo.
 */
@Composable
private fun DialogoDeCodigoQr(
    qr: Bitmap,
    alCerrar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Código QR de tu tarjeta") },
        text = {
            Column {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = "Código QR con los datos visibles de tu tarjeta",
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text =
                        "Escanea el código desde otro teléfono para guardar tu contacto. " +
                            "Solo incluye los datos activados en la tarjeta.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            BotonCampus(texto = "Cerrar", onClick = alCerrar, tipo = TipoBoton.TEXTO)
        },
    )
}

/** Captura la tarjeta ya dibujada, guarda el PNG y abre el selector. */
private suspend fun compartirImagen(
    compartidor: CompartidorDeTarjeta,
    capa: GraphicsLayer,
): String? {
    val captura =
        runCatching { capa.toImageBitmap() }
            .getOrElse { return "No se pudo capturar la tarjeta." }
    return when (val imagen = compartidor.guardarImagen(captura.asAndroidBitmap())) {
        is Resultado.Fallo -> imagen.error.mensaje
        is Resultado.Exito ->
            when (
                val apertura =
                    compartidor.abrirSelector(
                        compartidor.intencionDeImagen(imagen.valor),
                    )
            ) {
                is Resultado.Fallo -> apertura.error.mensaje
                is Resultado.Exito -> null
            }
    }
}

/**
 * Contenido sin estado de la pantalla de perfil.
 *
 * En modo lectura enseña la tarjeta; en modo edición añade el formulario y los
 * botones de guardar o cancelar.
 */
@Composable
fun ContenidoPerfil(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
    alAbrirPrivacidad: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    modificadorDeTarjeta: Modifier = Modifier,
    compartir: EstadoDeCompartir = EstadoDeCompartir(),
    moduloNoticias: (@Composable () -> Unit)? = null,
    moduloApariencia: (@Composable () -> Unit)? = null,
    moduloSeguridad: (@Composable () -> Unit)? = null,
) {
    var pestanaEdicion by androidx.compose.runtime.saveable.rememberSaveable(estado.editando) {
        androidx.compose.runtime.mutableIntStateOf(0)
    }
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
    ) {
        if (estado.editando) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.material3.IconButton(onClick = acciones.cancelar) {
                    Icon(
                        imageVector = IconosCampus.ArrowBack,
                        contentDescription = "Volver a Perfil",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Editar y ajustes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Datos, apariencia y seguridad",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // Barra de navegación propia de Editar perfil
            val tabsEdicion = listOf("Datos", "Apariencia", "Seguridad")
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tabsEdicion.forEachIndexed { idx, titulo ->
                        val activa = pestanaEdicion == idx
                        Surface(
                            onClick = { pestanaEdicion = idx },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(999.dp),
                            color = if (activa) MaterialTheme.colorScheme.primary else Color.Transparent,
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = titulo,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activa) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            when (pestanaEdicion) {
                1 -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    moduloApariencia?.invoke()
                }
                2 -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    moduloSeguridad?.invoke()
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = IconosCampus.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tus datos se guardan cifrados en este dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    alAbrirPrivacidad?.let { abrir ->
                        BotonCampus(
                            texto = "Política de privacidad",
                            onClick = abrir,
                            tipo = TipoBoton.TEXTO,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
                else -> {
                    TarjetaCristalVioleta(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        destacada = true,
                    ) {
                        TarjetaEstudiante(
                            perfil = estado.perfil,
                            modifier = modificadorDeTarjeta,
                        )
                    }
                    MensajesDeEstado(estado = estado)
                    Spacer(modifier = Modifier.height(4.dp))
                    FormularioPerfil(estado = estado, acciones = acciones)
                    Spacer(modifier = Modifier.height(8.dp))
                    BotonesDeEdicion(estado = estado, acciones = acciones)
                }
            }
        } else {
            TarjetaCristalVioleta(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                destacada = true,
                paddingContenido = 14.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                        ),
                                    ),
                                )
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IconosCampus.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Perfil",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Tus datos académicos",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = acciones.editar,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = IconosCampus.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Editar",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TarjetaEstudiante(
                    perfil = estado.perfil,
                    modifier = modificadorDeTarjeta,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            SeccionDeCompartir(compartir)
            Spacer(modifier = Modifier.height(4.dp))
            moduloNoticias?.invoke()
            MensajesDeEstado(estado = estado)
        }
        Spacer(modifier = Modifier.height(88.dp))
    }
}

@Composable
private fun SeccionDeCompartir(compartir: EstadoDeCompartir) {
    if (!compartir.hayAcciones) return
    var desplegado by remember { mutableStateOf(false) }
    val accionesCirculares =
        listOfNotNull(
            compartir.alCompartirImagen?.let { AccionCompartirCircular("Compartir\nimagen", IconosCampus.Image, it, compartir.compartiendo) },
            compartir.alCompartirTexto?.let { AccionCompartirCircular("Compartir\ntexto", IconosCampus.Share, it, false) },
            compartir.alCompartirContacto?.let { AccionCompartirCircular("Contacto\n(.vcf)", IconosCampus.Person, it, false) },
            compartir.alMostrarQr?.let { AccionCompartirCircular("Código QR", IconosCampus.QrCode2, it, false) },
        )
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = { desplegado = !desplegado },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = IconosCampus.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Compartir tarjeta",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = if (desplegado) IconosCampus.ExpandLess else IconosCampus.ExpandMore,
                    contentDescription = if (desplegado) "Ocultar opciones" else "Mostrar opciones",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        AnimatedVisibility(visible = desplegado) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (accionesCirculares.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        accionesCirculares.forEach { accion ->
                            Column(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !compartir.compartiendo, onClick = accion.onClick)
                                        .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (accion.cargando) {
                                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = accion.icono,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = accion.etiqueta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                compartir.alCompartirBluetooth?.let { accion ->
                    Surface(
                        onClick = { if (!compartir.compartiendo) accion() },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = IconosCampus.Bluetooth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Bluetooth cercano",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = IconosCampus.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
    compartir.mensaje?.let { mensaje ->
        Text(
            text = mensaje,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private data class AccionCompartirCircular(
    val etiqueta: String,
    val icono: ImageVector,
    val onClick: () -> Unit,
    val cargando: Boolean,
)

@Composable
private fun MensajesDeEstado(estado: EstadoPerfil) {
    val error = estado.errorGeneral
    val mensaje = error?.mensaje ?: estado.mensaje ?: return
    Text(
        text = mensaje,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium,
        color =
            if (error == null) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
    )
}

@Composable
private fun BotonesDeEdicion(
    estado: EstadoPerfil,
    acciones: AccionesPerfil,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        BotonCampus(
            texto = "Guardar",
            onClick = acciones.guardar,
            modifier = Modifier.weight(1f),
            habilitado = !estado.guardando,
            cargando = estado.guardando,
        )
        BotonCampus(
            texto = "Cancelar",
            onClick = acciones.cancelar,
            modifier = Modifier.weight(1f),
            tipo = TipoBoton.SECUNDARIO,
            habilitado = !estado.guardando,
        )
    }
}

@Suppress("UnusedPrivateMember") // La usa la vista previa de Android Studio.
@Preview(showBackground = true)
@Composable
private fun VistaPreviaPerfil() {
    val perfil =
        Perfil(
            nombre = "Ana",
            apellido = "Pérez",
            carrera = "Ingeniería de Sistemas",
            codigo = "20240001",
            correo = "ana@correo.com",
            semestre = 4,
        )
    TemaCampusDigital {
        ContenidoPerfil(
            estado = EstadoPerfil(perfil = perfil, original = perfil),
            acciones = AccionesPerfil(),
        )
    }
}
