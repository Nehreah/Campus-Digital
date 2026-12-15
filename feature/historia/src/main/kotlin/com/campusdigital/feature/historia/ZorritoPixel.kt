package com.campusdigital.feature.historia

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Sprite decorativo por defecto. El anfitrión debe indicar si su pantalla está visible,
 * incluida la salida a segundo plano, y proporcionar la preferencia de movimiento reducido.
 * Cambiar [repeticion] permite repetir un hallazgo por una nueva acción del usuario.
 */
@Composable
fun ZorritoPixel(
    estado: ZorritoPixelEstado,
    visible: Boolean,
    movimientoReducido: Boolean,
    modifier: Modifier = Modifier,
    descripcion: String? = null,
    repeticion: Int = 0,
) {
    val contexto = LocalContext.current
    var sistemaAnima by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(contexto) {
        val resolver = contexto.contentResolver
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                sistemaAnima = ValueAnimator.areAnimatorsEnabled()
            }
        }
        // Si el ajuste no es accesible, no iniciar animaciones automáticas.
        val registrado = runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer,
            )
        }.isSuccess
        sistemaAnima = registrado && ValueAnimator.areAnimatorsEnabled()
        onDispose { if (registrado) resolver.unregisterContentObserver(observer) }
    }
    val anima = visible && !movimientoReducido && sistemaAnima
    val res = when (estado) {
        ZorritoPixelEstado.ESPERA -> R.drawable.memoria_fox_pixel_idle
        ZorritoPixelEstado.PISTA -> R.drawable.memoria_fox_pixel_search
        ZorritoPixelEstado.HALLAZGO -> R.drawable.memoria_fox_pixel_found
        ZorritoPixelEstado.REFLEXION -> R.drawable.memoria_fox_pixel_reflect
    }
    val hoja = ImageBitmap.imageResource(res)
    var frame by remember(estado, repeticion) { mutableIntStateOf(0) }
    LaunchedEffect(estado, repeticion, anima) {
        if (!anima) {
            if (visible && (movimientoReducido || !sistemaAnima)) frame = estado.estable
            return@LaunchedEffect
        }
        while (true) {
            delay(estado.duracion(frame))
            frame = estado.siguiente(frame) ?: break
        }
    }
    val actual = if (anima) frame else estado.estable
    val accesibilidad = if (descripcion == null || !visible) Modifier else Modifier.semantics {
        contentDescription = descripcion
    }
    Canvas(modifier = modifier.size(96.dp).then(accesibilidad)) {
        if (!visible) return@Canvas
        val escala = escalaZorritoPixel(size.width.toInt(), size.height.toInt())
        if (escala == 0 || hoja.width != estado.cantidad * 48 || hoja.height != 48) return@Canvas
        val lado = 48 * escala
        drawImage(
            image = hoja,
            srcOffset = IntOffset(actual * 48, 0),
            srcSize = IntSize(48, 48),
            dstOffset = IntOffset((size.width.toInt() - lado) / 2, (size.height.toInt() - lado) / 2),
            dstSize = IntSize(lado, lado),
            filterQuality = FilterQuality.None,
        )
    }
}
