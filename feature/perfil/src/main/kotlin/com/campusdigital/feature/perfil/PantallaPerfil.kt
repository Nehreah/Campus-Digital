package com.campusdigital.feature.perfil

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.TipoBoton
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text =
                        "Escanea el código desde otro teléfono para guardar tu contacto. " +
                            "Solo incluye los datos activados en la tarjeta.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = alCerrar) {
                Text("Cerrar")
            }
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
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState()),
    ) {
        EncabezadoSeccion(
            titulo = if (estado.editando) "Editar perfil" else "Perfil",
            subtitulo =
                if (estado.editando) {
                    "Solo el nombre es obligatorio"
                } else {
                    "Tus datos académicos"
                },
            accion =
                if (estado.editando) {
                    null
                } else {
                    {
                        BotonCampus(
                            texto = "Editar",
                            onClick = acciones.editar,
                            tipo = TipoBoton.TEXTO,
                        )
                    }
                },
        )
        TarjetaEstudiante(
            perfil = estado.perfil,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .then(modificadorDeTarjeta)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(8.dp),
        )
        if (!estado.editando) {
            SeccionDeCompartir(compartir)
            moduloNoticias?.invoke()
        }
        MensajesDeEstado(estado = estado)
        if (estado.editando) {
            Spacer(modifier = Modifier.height(20.dp))
            FormularioPerfil(estado = estado, acciones = acciones)
            Spacer(modifier = Modifier.height(24.dp))
            BotonesDeEdicion(estado = estado, acciones = acciones)
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Tus datos se guardan cifrados en este dispositivo.",
            modifier = Modifier.padding(horizontal = 20.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        alAbrirPrivacidad?.let { abrir ->
            BotonCampus(
                texto = "Política de privacidad",
                onClick = abrir,
                tipo = TipoBoton.TEXTO,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SeccionDeCompartir(compartir: EstadoDeCompartir) {
    if (!compartir.hayAcciones) return
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilaDeCompartir(
            izquierdo = compartir.alCompartirImagen?.let { Triple("Compartir imagen", Icons.Outlined.Share, it) },
            derecho = compartir.alCompartirTexto?.let { Triple("Compartir texto", Icons.Outlined.Share, it) },
            compartiendo = compartir.compartiendo,
            cargaIzquierda = compartir.compartiendo,
        )
        FilaDeCompartir(
            izquierdo = compartir.alCompartirContacto?.let { Triple("Contacto (.vcf)", Icons.Outlined.Person, it) },
            derecho = compartir.alMostrarQr?.let { Triple("Código QR", Icons.Outlined.QrCode2, it) },
            compartiendo = compartir.compartiendo,
        )
        compartir.alCompartirBluetooth?.let { accion ->
            BotonCampus(
                texto = "Bluetooth cercano",
                onClick = accion,
                modifier = Modifier.fillMaxWidth(),
                tipo = TipoBoton.SECUNDARIO,
                icono = Icons.Outlined.Bluetooth,
                habilitado = !compartir.compartiendo,
            )
        }
    }
    compartir.mensaje?.let { mensaje ->
        Text(
            text = mensaje,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun FilaDeCompartir(
    izquierdo: Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>?,
    derecho: Triple<String, androidx.compose.ui.graphics.vector.ImageVector, () -> Unit>?,
    compartiendo: Boolean,
    cargaIzquierda: Boolean = false,
) {
    if (izquierdo == null && derecho == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        izquierdo?.let { (texto, icono, accion) ->
            BotonCampus(
                texto = texto,
                onClick = accion,
                modifier = Modifier.weight(1f),
                tipo = TipoBoton.SECUNDARIO,
                icono = icono,
                habilitado = !compartiendo,
                cargando = cargaIzquierda,
            )
        }
        derecho?.let { (texto, icono, accion) ->
            BotonCampus(
                texto = texto,
                onClick = accion,
                modifier = Modifier.weight(1f),
                tipo = TipoBoton.SECUNDARIO,
                icono = icono,
                habilitado = !compartiendo,
            )
        }
    }
}

@Composable
private fun MensajesDeEstado(estado: EstadoPerfil) {
    val error = estado.errorGeneral
    val mensaje = error?.mensaje ?: estado.mensaje ?: return
    Text(
        text = mensaje,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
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
