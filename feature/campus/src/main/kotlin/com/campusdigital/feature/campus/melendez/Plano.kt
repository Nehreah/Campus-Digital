package com.campusdigital.feature.campus.melendez

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import java.io.File
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt

private data class PaletaMapa(
    val campus: Color,
    val agua: Color,
    val via: Color,
    val camino: Color,
    val edificioOtro: Color,
    val bordeOtro: Color,
    val edificioPropio: Color,
    val bordePropio: Color,
    val destino: Color,
    val bordeDestino: Color,
    val rutaCasco: Color,
    val ruta: Color,
    val guia: Color,
    val etiquetaFondo: Color,
    val etiquetaTexto: Color,
    val etiquetaDestinoFondo: Color,
    val etiquetaDestinoTexto: Color,
    val gps: Color,
    val veloTeselas: Color
)

private fun paletaMapa(s: ColorScheme): PaletaMapa {
    val oscuro = s.surface.luminance() < .5f
    return PaletaMapa(
        campus = if (oscuro) Color(0xFF203F35) else Color(0xFFCFE4C5),
        agua = if (oscuro) Color(0xFF276786) else Color(0xFF90C9DD),
        via = if (oscuro) Color(0xFF596C61) else Color(0xFFECE9DC),
        camino = if (oscuro) Color(0xFFA0B7AD) else Color.White,
        edificioOtro = if (oscuro) Color(0xFF5C6057) else Color(0xFFEBE3D6),
        bordeOtro = if (oscuro) Color(0xFFADCAB9) else Color(0xFF15593E),
        edificioPropio = if (oscuro) Color(0xFF366955) else Color(0xFFB3DAC2),
        bordePropio = if (oscuro) Color(0xFFB5EDCB) else Color(0xFF15593E),
        destino = if (oscuro) Color(0xFF65B98F) else Color(0xFF84BE97),
        bordeDestino = if (oscuro) Color(0xFFF2FFF8) else Color(0xFF074729),
        rutaCasco = if (oscuro) Color(0xFF0A192E) else Color.White,
        ruta = if (oscuro) Color(0xFF93F4BD) else Color(0xFF15593E),
        guia = if (oscuro) Color.White else Color(0xFF15593E),
        etiquetaFondo = if (oscuro) Color(0xFF11372A) else Color.White,
        etiquetaTexto = if (oscuro) Color.White else Color(0xFF15593E),
        etiquetaDestinoFondo = if (oscuro) Color(0xFFA1EBC4) else Color(0xFF15593E),
        etiquetaDestinoTexto = if (oscuro) Color(0xFF0C3326) else Color.White,
        gps = if (oscuro) Color(0xFF2181FF) else Color(0xFF1262D6),
        veloTeselas = if (oscuro) s.surfaceContainerLowest.copy(alpha = .32f)
        else s.primary.copy(alpha = .05f)
    )
}

@Composable
internal fun Plano(
    campus: Campus, visibles: List<Edificio>, destino: Edificio?, ruta: Ruta?,
    gps: Punto?, grande: Boolean, vistaCompleta: Boolean, modifier: Modifier,
    centrar: Boolean = false, orientar: Boolean = false, precision: Float? = null,
    ilustrado: Boolean = true, reinicio: Int = 0, detalle: File? = null,
    zoomIn: Int = 0, zoomOut: Int = 0,
    alEntrada: ((Entrada) -> Unit)? = null, alTocar: (Edificio?) -> Unit
) {
    val atlas = recordarAtlas(ilustrado, grande)
    val noche = MaterialTheme.colorScheme.surface.luminance() < .5f
    val base = paletaMapa(MaterialTheme.colorScheme)
    val colores = if (atlas == null) base else base.copy(
        bordeOtro = if (noche) Color(0xFFFFDF9E) else Color(0xFF59351E),
        bordePropio = Color(0xFF123E40), bordeDestino = Color(0xFFFFE59A),
        ruta = if (noche) Color(0xFF80F9FF) else Color(0xFF004E61),
        rutaCasco = if (noche) Color(0xFF143438) else Color(0xFFFFF3CF),
        etiquetaFondo = Color(0xFFFFE9B9), etiquetaTexto = Color(0xFF402612),
        etiquetaDestinoFondo = Color(0xFF104647), etiquetaDestinoTexto = Color(0xFFFFF1CB),
        guia = Color(0xFF51351C),
    )
    val dibujo = remember(campus) { Terreno(campus) }
    val tocar by rememberUpdatedState(alTocar)
    val puertaActual by rememberUpdatedState(alEntrada)
    val entradas = remember { mutableMapOf<Entrada, Offset>() }
    val tinta = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    } }
    val seguimiento = !vistaCompleta && (centrar || ruta != null)
    val anclaGps = if (seguimiento) (if (centrar) gps else null) ?: ruta?.puntos?.firstOrNull() else null
    val giro = remember { Animatable(0f) }
    val angulo = if (orientar && !vistaCompleta) ruta?.let { giroCamino(it.puntos) } else null
    LaunchedEffect(angulo) {
        giro.animateTo(giroCorto(giro.value, angulo ?: 0f), tween(490))
    }
    val foco = remember(visibles, destino, ruta, vistaCompleta, anclaGps, grande, atlas != null) {
        if (atlas != null && vistaCompleta && ruta == null) {
            // Compensa el margen común del 22 % de Plano y fondoLocal sin modificar la proyección.
            return@remember listOf(522.3, 757.7, 1600.0 * .78, 1800.0 * .78)
        }
        if (anclaGps != null) {
            val radio = if (ruta != null) 74.0 else 125.0
            return@remember listOf(anclaGps.x, anclaGps.y, radio * 2, radio * 2)
        }
        val objetos = if (vistaCompleta) {
            if (ruta != null) ruta.puntos + destino.orEmptyForma() else campus.limite
        } else when {
            ruta != null -> ruta.puntos + destino.orEmptyForma()
            destino != null && grande -> destino.forma
            grande && visibles.isNotEmpty() -> visibles.flatMap { it.forma }
            else -> campus.limite
        }
        val x = objetos.minOf { it.x }
        val y = objetos.minOf { it.y }
        val w = objetos.maxOf { it.x } - x
        val h = objetos.maxOf { it.y } - y
        listOf(x + w / 2, y + h / 2, w.coerceAtLeast(170.0), h.coerceAtLeast(130.0))
    }
    var tam by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(destino, grande, vistaCompleta, reinicio, seguimiento, ilustrado) { mutableFloatStateOf(1f) }
    var pan by remember(destino, grande, vistaCompleta, reinicio, seguimiento, ilustrado) { mutableStateOf(Offset.Zero) }
    val zoomMinimo = if (grande) .5f else 1f
    fun acotarPan(desplazamiento: Offset, z: Float): Offset {
        val limiteX = tam.width * maxOf(z, 1f) * .65f
        val limiteY = tam.height * maxOf(z, 1f) * .65f
        return Offset(
            desplazamiento.x.coerceIn(-limiteX, limiteX),
            desplazamiento.y.coerceIn(-limiteY, limiteY),
        )
    }
    LaunchedEffect(zoomIn) {
        if (zoomIn > 0) {
            val z = (zoom * 1.35f).coerceIn(zoomMinimo, 10f)
            pan = acotarPan(pan * (z / zoom), z)
            zoom = z
        }
    }
    LaunchedEffect(zoomOut) {
        if (zoomOut > 0) {
            val z = (zoom / 1.35f).coerceIn(zoomMinimo, 10f)
            pan = acotarPan(pan * (z / zoom), z)
            zoom = z
        }
    }
    val etiquetas = remember { mutableMapOf<Edificio, Offset>() }
    val centros = remember { mutableMapOf<Edificio, Offset>() }
    val formas = remember { mutableMapOf<Edificio, List<Offset>>() }
    val gestos = Modifier.pointerInput(campus, destino, grande, vistaCompleta, reinicio, seguimiento, ilustrado, tam) {
        fun transformar(centro: Offset, cambio: Offset, factor: Float) {
            val z = (zoom * factor).coerceIn(zoomMinimo, 10f)
            val ancla = centro - Offset(size.width / 2f, size.height / 2f)
            val desplazamiento = ancla + (pan - ancla) * (z / zoom) + cambio
            pan = acotarPan(desplazamiento, z)
            zoom = z
        }
        if (grande) {
            detectTransformGestures { centro, cambio, factor, _ -> transformar(centro, cambio, factor) }
        } else {
            // Dos dedos en el minimapa. El desplazamiento vertical de la pantalla sigue disponible.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                do {
                    val evento = awaitPointerEvent()
                    if (evento.changes.count { it.pressed && it.previousPressed } >= 2) {
                        transformar(evento.calculateCentroid(), evento.calculatePan(), evento.calculateZoom())
                        evento.changes.forEach { it.consume() }
                    }
                } while (evento.changes.any { it.pressed })
            }
        }
    }
    val teselas = fondoLocal(detalle, tam, foco, pan, zoom, orientar && !vistaCompleta)
    Canvas(modifier.onSizeChanged { tam = it }.clipToBounds().then(gestos)
        .semantics {
            contentDescription = "Campus Meléndez. " +
                visibles.joinToString { it.id } + ". " +
                (ruta?.let { "Ruta de ${it.metros} metros. " } ?: "") +
                (if (atlas != null) "Atlas ilustrado. Exterior decorativo. " else "") +
                "Toca un edificio o amplía con dos dedos. Doble toque para restablecer."
        }
        .pointerInput(campus, destino, grande, vistaCompleta, reinicio, seguimiento, ilustrado) {
            detectTapGestures(
                onDoubleTap = {
                    zoom = 1f
                    pan = Offset.Zero
                }
            ) { p ->
                val puerta = entradas.minByOrNull { (it.value - p).getDistance() }
                if (puerta != null && puertaActual != null && (puerta.value - p).getDistance() <= 16.dp.toPx()) {
                    puertaActual?.invoke(puerta.key)
                    return@detectTapGestures
                }
                val radioEtiqueta = 26.dp.toPx()
                val porEtiqueta = etiquetas.entries
                    .filter { (it.value - p).getDistance() <= radioEtiqueta }
                    .minByOrNull { (it.value - p).getDistance() }
                val porForma = formas.entries.reversed().firstOrNull { (_, forma) ->
                    dentroPoligono(forma, p)
                }
                val radioCentro = 18.dp.toPx()
                val porCentro = centros.entries
                    .filter { (it.value - p).getDistance() <= radioCentro }
                    .minByOrNull { (it.value - p).getDistance() }
                tocar((porEtiqueta ?: porForma ?: porCentro)?.key)
            }
        }) {
        val escalaAjuste = min(size.width / foco[2], size.height / foco[3]).toFloat() * .82f
        val escala = escalaAjuste * zoom
        // Fondo continuo + cuadrícula sutil para extender el mapa más allá de los bordes del atlas al alejar.
        val fondoExtendido = if (atlas != null) {
            if (noche) Color(0xFF1F271E) else Color(0xFFDCC99E)
        } else {
            if (noche) Color(0xFF1A2220) else Color(0xFFE7EDE4)
        }
        val lineaExt = if (atlas != null) {
            if (noche) Color(0x28EAD5A5) else Color(0x307C6038)
        } else {
            if (noche) Color(0x22A0B7AD) else Color(0x3015593E)
        }
        drawRect(color = fondoExtendido)
        val pasoGrid = (120f * escala).coerceIn(28f, 96f)
        val pivotTemp = center + pan
        val offX = ((pivotTemp.x % pasoGrid) + pasoGrid) % pasoGrid
        val offY = ((pivotTemp.y % pasoGrid) + pasoGrid) % pasoGrid
        var gx = offX
        while (gx < size.width) {
            drawLine(lineaExt, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1.dp.toPx())
            gx += pasoGrid
        }
        var gy = offY
        while (gy < size.height) {
            drawLine(lineaExt, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            gy += pasoGrid
        }
        val pivot = center + pan
        val rad = Math.toRadians(giro.value.toDouble())
        val co = cos(rad).toFloat()
        val si = sin(rad).toFloat()
        fun plano(p: Punto) = pivot +
            Offset((p.x - foco[0]).toFloat(), (p.y - foco[1]).toFloat()) * escala
        fun pt(p: Punto): Offset {
            val d = plano(p) - pivot
            return pivot + Offset(co*d.x - si*d.y, si*d.x + co*d.y)
        }
        fun linea(ps: List<Punto>) = Path().apply {
            ps.forEachIndexed { i, p ->
                val v = pt(p)
                if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
            }
        }
        // El arte y las teselas comparten cámara, pero se recortan en capas diferentes.
        if (atlas != null) rotate(giro.value, pivot) {
            lamina(atlas.callejero, plano(Punto(-277.7,-142.3)), plano(Punto(1322.3,1657.7)), noche)
        }
        val terreno = linea(campus.limite).apply { close() }
        drawPath(terreno, colores.campus)
        clipPath(terreno) {
            if (teselas.isNotEmpty()) {
                rotate(giro.value, pivot) {
                    teselas.forEach { t ->
                        val a = plano(t.desde)
                        val b = plano(t.hasta)
                        val x = a.x.roundToInt()
                        val y = a.y.roundToInt()
                        drawImage(t.imagen, dstOffset = IntOffset(x, y),
                            dstSize = IntSize(b.x.roundToInt() - x, b.y.roundToInt() - y))
                    }
                }
                drawRect(colores.veloTeselas)
            } else {
                if (atlas != null) {
                    rotate(giro.value, pivot) {
                        lamina(atlas.interior, plano(Punto(20.0,60.0)), plano(Punto(1020.0,1460.0)), noche)
                    }
                    atlas.habitantes?.let { imagen ->
                        dibujarHabitantes(imagen, escala, noche) { lugar -> pt(lugar) }
                    }
                }
                // Los 2391 tramos se preparan una vez, incluso al girar o ampliar.
                withTransform({
                    translate(pivot.x, pivot.y)
                    rotate(giro.value, Offset.Zero)
                    scale(escala, escala, Offset.Zero)
                    translate(-foco[0].toFloat(), -foco[1].toFloat())
                }) {
                    if (atlas == null) {
                        dibujo.lagos.forEach { drawPath(it, colores.agua) }
                        drawPath(dibujo.vias, colores.via, style = Stroke(5.dp.toPx()/escala, cap = StrokeCap.Round))
                        drawPath(dibujo.caminos, colores.camino, style = Stroke(2.dp.toPx()/escala, cap = StrokeCap.Round))
                    } else {
                        // Bordes de tinta y relleno claro. El grosor se limita en ambos extremos del zoom.
                        val via = (7.4f*escala).coerceIn(1.1.dp.toPx(),7.dp.toPx()) / escala
                        val senda = (3.5f*escala).coerceIn(.60.dp.toPx(),3.8.dp.toPx()) / escala
                        val tintaVia = if (noche) Color(0xFF272B27) else Color(0xFF846035)
                        drawPath(dibujo.vias, tintaVia, style = Stroke(via*1.38f, cap = StrokeCap.Round))
                        drawPath(dibujo.caminos, tintaVia, style = Stroke(senda*1.52f, cap = StrokeCap.Round))
                        drawPath(dibujo.vias, if (noche) Color(0xFFAD9364) else Color(0xFFF3D28F),
                            style = Stroke(via, cap = StrokeCap.Round))
                        drawPath(dibujo.caminos, if (noche) Color(0xFFEBE0BB) else Color(0xFFFFF4CF),
                            style = Stroke(senda, cap = StrokeCap.Round))
                    }
                }
            }
        }
        if (atlas != null) {
            drawPath(terreno, Color(0xFF633C21), style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
            drawPath(terreno, Color(0xFFF1C374), style = Stroke(1.25.dp.toPx(), join = StrokeJoin.Round))
        } else drawPath(terreno, colores.bordeOtro, style = Stroke(1.dp.toPx()))
        etiquetas.clear()
        centros.clear()
        formas.clear()
        val todos = dibujo.edificios.sortedBy {
            when {
                it == destino -> 2
                it in visibles -> 1
                else -> 0
            }
        }
        todos.forEach { e ->
            val forma = e.forma.map { pt(it) }
            formas[e] = forma
            centros[e] = pt(e.centro)
            val huella = Path().apply {
                forma.forEachIndexed { i, v ->
                    if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
                }
                close()
            }
            val esDestino = e == destino
            val esPropio = e in visibles
            if (atlas != null) {
                val caja = huella.getBounds()
                val relieve = (3.2f*escala).coerceIn(.60.dp.toPx(),3.dp.toPx())
                withTransform({ translate(relieve*.55f, relieve) }) {
                    drawPath(huella, Color(0x91523324))
                }
                val claros = when {
                    esDestino -> listOf(Color(0xFF48A899),Color(0xFF074846))
                    esPropio -> listOf(Color(0xFF96D4B7),Color(0xFF367873))
                    noche -> listOf(Color(0xFFD4A86E),Color(0xFF863D27))
                    else -> listOf(Color(0xFFFFE2A3),Color(0xFFD48349),Color(0xFFAB512C))
                }
                drawPath(huella, Brush.linearGradient(claros, caja.topLeft, caja.bottomRight))
                val borde = if (esDestino) colores.bordeDestino else if (esPropio) colores.bordePropio else colores.bordeOtro
                drawPath(huella, borde, style = Stroke(
                    if (esDestino) 1.5.dp.toPx() else (escala*1.7f).coerceIn(.46.dp.toPx(),1.2.dp.toPx()),
                    join = StrokeJoin.Round))
                if (caja.width > 20.dp.toPx() && caja.height > 12.dp.toPx()) {
                    clipPath(huella) {
                        val paso = 4.dp.toPx()
                        var x = caja.left - caja.height
                        while (x < caja.right) {
                            drawLine(Color(0x36FFF2C7), Offset(x,caja.bottom),
                                Offset(x+caja.height,caja.top), .7.dp.toPx())
                            x += paso
                        }
                    }
                }
            } else {
                drawPath(
                    huella,
                    when {
                        esDestino -> colores.destino
                        esPropio -> colores.edificioPropio
                        else -> colores.edificioOtro
                    }
                )
                drawPath(
                    huella,
                    when {
                        esDestino -> colores.bordeDestino
                        esPropio -> colores.bordePropio
                        else -> colores.bordeOtro
                    },
                    style = Stroke(
                        when {
                            esDestino -> 2.dp.toPx()
                            esPropio -> 1.5.dp.toPx()
                            else -> 1.dp.toPx()
                        }
                    )
                )
            }
        }
        ruta?.let {
            val trazo = linea(it.puntos)
            drawPath(trazo, colores.rutaCasco,
                style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(trazo, colores.ruta,
                style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            val origen = pt(it.puntos.first())
            drawCircle(colores.rutaCasco, 8.dp.toPx(), origen)
            drawCircle(colores.ruta, 5.dp.toPx(), origen)
            var desde = 0f
            it.puntos.zipWithNext().forEach { (a, b) ->
                val inicio = pt(a)
                val fin = pt(b)
                val delta = fin - inicio
                val longitud = delta.getDistance()
                desde += longitud
                if (desde >= 54.dp.toPx() && longitud > 9.dp.toPx()) {
                    val centro = (inicio + fin) * .5f
                    val u = delta / longitud
                    val ala = Offset(-u.y, u.x) * 4.dp.toPx()
                    val base = centro - u * 3.dp.toPx()
                    val punta = centro + u * 3.dp.toPx()
                    for (extremo in listOf(base+ala,base-ala)) {
                        drawLine(colores.rutaCasco, extremo, punta, 4.dp.toPx(), StrokeCap.Round)
                        drawLine(colores.ruta, extremo, punta, 2.dp.toPx(), StrokeCap.Round)
                    }
                    desde = 0f
                }
            }
            val fin = pt(it.puntos.last())
            drawCircle(colores.rutaCasco, 10.dp.toPx(), fin)
            drawCircle(colores.ruta, 7.dp.toPx(), fin)
            drawCircle(colores.rutaCasco, 3.dp.toPx(), fin)
        }
        entradas.clear()
        tinta.textSize = 11.dp.toPx()
        if (grande && (vistaCompleta || ruta == null)) campus.puertas.forEachIndexed { i, puerta ->
            val centro = pt(campus.puntos[puerta.nodo])
            entradas[puerta] = centro
            if (atlas != null) {
                drawCircle(Color(0xFF202719), 14.dp.toPx(), centro)
                drawCircle(Color(0xFFB99A58), 12.6.dp.toPx(), centro)
                drawCircle(Color(0xFFEAD5A5), 10.6.dp.toPx(), centro)
                tinta.color = Color(0xFF202719).toArgb()
            } else {
                drawCircle(colores.etiquetaFondo, 13.dp.toPx(), centro)
                drawCircle(colores.ruta, 10.5.dp.toPx(), centro)
                tinta.color = colores.rutaCasco.toArgb()
            }
            drawContext.canvas.nativeCanvas.drawText((i+1).toString(), centro.x, centro.y + 4.dp.toPx(), tinta)
        }
        tinta.textSize = 12.dp.toPx()
        tinta.typeface = if (atlas != null) android.graphics.Typeface.SERIF else android.graphics.Typeface.DEFAULT
        val candidatos = when {
            grande && escala > .85f * density -> (visibles + dibujo.edificios).distinctBy { it.id }
            !grande && destino != null && zoom < 1.5f -> listOf(destino)
            else -> visibles
        }
        candidatos.sortedBy { it != destino }.forEach { e ->
            val c = pt(e.centro)
            val pos = listOf(0,-28,28,-56,56).map { c + Offset(0f,it.dp.toPx()) }.firstOrNull { u ->
                u.x in 20.dp.toPx()..(size.width-20.dp.toPx()) &&
                u.y in 12.dp.toPx()..(size.height-12.dp.toPx()) &&
                etiquetas.values.none { kotlin.math.abs(it.x-u.x)<41.dp.toPx() && kotlin.math.abs(it.y-u.y)<25.dp.toPx() } &&
                entradas.values.none { (it-u).getDistance() < 32.dp.toPx() }
            } ?: return@forEach
            etiquetas[e] = pos
            if (pos != c) drawLine(colores.guia, c, pos, 1.dp.toPx())
            val fondo = if (e == destino) colores.etiquetaDestinoFondo else colores.etiquetaFondo
            val texto = if (e == destino) colores.etiquetaDestinoTexto else colores.etiquetaTexto
            val tamEtiqueta = Size(38.dp.toPx(), 22.dp.toPx())
            val esquina = CornerRadius(if (atlas != null) 4.dp.toPx() else 8.dp.toPx())
            val origen = pos - Offset(19.dp.toPx(), 11.dp.toPx())
            drawRoundRect(fondo, origen, tamEtiqueta, esquina)
            drawRoundRect(
                if (e == destino) colores.bordeDestino else colores.bordePropio,
                origen,
                tamEtiqueta,
                esquina,
                style = Stroke(1.dp.toPx())
            )
            tinta.color = texto.toArgb()
            drawContext.canvas.nativeCanvas.drawText(e.id, pos.x, pos.y + 4.dp.toPx(), tinta)
        }
        gps?.let {
            val c = pt(it)
            val radio = ((precision ?: 8f) * escala).coerceAtLeast(13.dp.toPx())
            drawCircle(colores.gps.copy(alpha=.16f), radio, c)
            drawCircle(colores.gps.copy(alpha=.5f), radio, c, style = Stroke(1.dp.toPx()))
            drawCircle(Color.White, 9.dp.toPx(), c)
            drawCircle(colores.gps, 6.5.dp.toPx(), c)
            if (angulo != null && centrar) {
                val punta = Path().apply {
                    moveTo(c.x, c.y - 22.dp.toPx())
                    lineTo(c.x - 6.dp.toPx(), c.y - 12.dp.toPx())
                    lineTo(c.x + 6.dp.toPx(), c.y - 12.dp.toPx())
                    close()
                }
                drawPath(punta, Color.White, style=Stroke(3.dp.toPx(), join=StrokeJoin.Round))
                drawPath(punta,colores.gps)
            }
        }
    }
}

private fun dentroPoligono(forma: List<Offset>, p: Offset): Boolean {
    if (forma.size < 3) return false
    var interior = false
    var j = forma.lastIndex
    for (i in forma.indices) {
        val a = forma[i]
        val b = forma[j]
        if ((a.y > p.y) != (b.y > p.y) &&
            p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x
        ) interior = !interior
        j = i
    }
    return interior
}

private fun Edificio?.orEmptyForma() = this?.forma.orEmpty()

private class Terreno(campus: Campus) {
    val edificios = campus.edificios.values.filterNot { it.id in Campus.enRevision }
    val vias = Path()
    val caminos = Path()
    val lagos = campus.lagos.map { lago ->
        Path().apply {
            lago.forEachIndexed { i, p ->
                if (i == 0) moveTo(p.x.toFloat(), p.y.toFloat()) else lineTo(p.x.toFloat(), p.y.toFloat())
            }
            close()
        }
    }

    init {
        for (tramo in campus.tramos) {
            if (tramo.a in Campus.nodosEnRevision || tramo.b in Campus.nodosEnRevision) continue
            val a = campus.puntos[tramo.a]
            val b = campus.puntos[tramo.b]
            val trazo = if (tramo.servicio) vias else caminos
            trazo.moveTo(a.x.toFloat(),a.y.toFloat())
            trazo.lineTo(b.x.toFloat(),b.y.toFloat())
        }
    }
}
