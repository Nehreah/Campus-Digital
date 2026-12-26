package com.campusdigital.feature.campus.melendez

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Ambas láminas usan el plano métrico de melendez.tsv. Ninguna interviene en el grafo.
internal data class Atlas(val callejero: ImageBitmap, val interior: ImageBitmap, val habitantes: ImageBitmap?)

@Composable
internal fun opcionAtlas(): MutableState<Boolean> {
    val ctx = LocalContext.current.applicationContext
    val prefs = remember(ctx) { ctx.getSharedPreferences("melendez_arte", Context.MODE_PRIVATE) }
    val valor = remember(prefs) { mutableStateOf(prefs.getBoolean("ilustrado", true)) }
    val ciclo by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    LaunchedEffect(ciclo) {
        if (ciclo == Lifecycle.State.RESUMED) valor.value = prefs.getBoolean("ilustrado", true)
    }
    return valor
}

internal fun Context.guardarAtlas(activado: Boolean) {
    getSharedPreferences("melendez_arte", Context.MODE_PRIVATE).edit().putBoolean("ilustrado", activado).apply()
}

@Composable
internal fun recordarAtlas(activar: Boolean, grande: Boolean): Atlas? {
    if (!activar) return null
    val ctx = LocalContext.current.applicationContext
    val atlas by produceState<Atlas?>(null, ctx, grande) {
        value = withContext(Dispatchers.IO) {
            try {
                val opciones = BitmapFactory.Options().apply {
                    inSampleSize = if (grande) 1 else 2
                    inScaled = false
                }
                fun leer(nombre: String) = ctx.assets.open("atlas/$nombre.webp").use {
                    requireNotNull(BitmapFactory.decodeStream(it, null, opciones)).asImageBitmap()
                }
                val figuras = try {
                    leer("habitantes")
                } catch (_: java.io.IOException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
                Atlas(leer("cali"), leer("terreno"), figuras)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null // Se mantiene el plano vectorial aunque falte una lámina.
            }
        }
    }
    return atlas
}

internal fun DrawScope.lamina(
    imagen: ImageBitmap, desde: Offset, hasta: Offset, oscuro: Boolean,
) {
    val x = desde.x.roundToInt()
    val y = desde.y.roundToInt()
    val w = hasta.x.roundToInt() - x
    val h = hasta.y.roundToInt() - y
    if (w < 1 || h < 1) return
    drawImage(imagen, dstOffset = IntOffset(x,y), dstSize = IntSize(w,h))
    if (oscuro) drawRect(Color(0x720B1922), desde, androidx.compose.ui.geometry.Size(w.toFloat(),h.toFloat()))
}

// Coordenadas del plano local. Los símbolos decorativos no son destinos.
private data class Miniatura(val indice: Int, val lugar: Punto, val lado: Float)

private val miniaturas = listOf(
    // Gatos
    Miniatura(0, Punto(227.0, 634.0), 29f),
    Miniatura(1, Punto(326.0, 373.0), 22f),
    // Perros
    Miniatura(2, Punto(401.0, 1061.0), 33f),
    Miniatura(3, Punto(145.0, 499.0), 30f),
    // Estudiantes
    Miniatura(4, Punto(729.0, 721.0), 29f),
    Miniatura(5, Punto(229.0, 783.0), 28f),
    Miniatura(6, Punto(552.0, 906.0), 26f),
    Miniatura(7, Punto(491.0, 262.0), 30f),
    // Guatines
    Miniatura(8, Punto(797.0, 329.0), 31f),
    Miniatura(9, Punto(234.0, 254.0), 26f),
    // Iguanas
    Miniatura(10, Punto(732.0, 886.0), 30f),
    Miniatura(11, Punto(329.0, 1005.0), 24f),
    // Tortugas
    Miniatura(12, Punto(805.0, 809.0), 23f),
    Miniatura(13, Punto(408.0, 848.0), 24f),
    // Aves
    Miniatura(14, Punto(876.0, 680.0), 31f),
    Miniatura(15, Punto(540.0, 160.0), 19f),
)

// Solo las figuras reciben el ajuste. Conservamos el canal alfa de la acuarela.
private fun tintaMiniaturas(sesgo: Float) = ColorFilter.colorMatrix(
    ColorMatrix(floatArrayOf(
        1.17f, 0f, 0f, 0f, sesgo,
        0f, 1.17f, 0f, 0f, sesgo,
        0f, 0f, 1.17f, 0f, sesgo,
        0f, 0f, 0f, 1f, 0f,
    ))
)

private val tintaDia = tintaMiniaturas(-26f)
private val tintaNoche = tintaMiniaturas(-17f)

// La posición gira con el plano. La ilustración conserva su orientación en pantalla.
internal fun DrawScope.dibujarHabitantes(
    imagen: ImageBitmap, escala: Float, noche: Boolean, proyectar: (Punto) -> Offset,
) {
    val celda = imagen.width / 4
    if (celda < 4 || imagen.height != imagen.width || imagen.width % 4 != 0) return
    val recorte = IntSize(celda - 2, celda - 2)
    val limite = 32.dp.toPx()
    for (figura in miniaturas) {
        val lado = (figura.lado * escala).coerceAtMost(limite).roundToInt()
        if (lado < 3) continue
        val punto = proyectar(figura.lugar)
        val x = (punto.x - lado * .5f).roundToInt()
        val y = (punto.y - lado * .5f).roundToInt()
        if (x + lado <= 0 || y + lado <= 0 || x >= size.width || y >= size.height) continue
        drawImage(
            image = imagen,
            srcOffset = IntOffset(figura.indice % 4 * celda + 1, figura.indice / 4 * celda + 1),
            srcSize = recorte,
            dstOffset = IntOffset(x, y),
            dstSize = IntSize(lado, lado),
            alpha = if (noche) .80f else 1f,
            colorFilter = if (noche) tintaNoche else tintaDia,
        )
    }
}
