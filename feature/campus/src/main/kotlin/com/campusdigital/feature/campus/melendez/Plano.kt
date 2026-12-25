// Adaptado del minimapa de PsicoRuta, revisión 04.
package com.campusdigital.feature.campus.melendez

import android.graphics.Paint
import java.io.File
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntOffset

@Composable
internal fun Plano(
    campus: Campus, visibles: List<Edificio>, destino: Edificio?, ruta: Ruta?,
    gps: Punto?, grande: Boolean, detalle: File?, modifier: Modifier, alTocar: (Edificio?) -> Unit
) {
    val foco = remember(visibles, destino, ruta, grande) {
        val objetos = when {
            ruta != null -> ruta.puntos + destino.orEmptyForma()
            destino != null && grande -> destino.forma
            !grande && visibles.isNotEmpty() -> visibles.flatMap { it.forma }
            else -> campus.limite
        }
        val x = objetos.minOf { it.x }
        val y = objetos.minOf { it.y }
        val w = objetos.maxOf { it.x } - x
        val h = objetos.maxOf { it.y } - y
        listOf(x + w/2, y + h/2, w.coerceAtLeast(170.0), h.coerceAtLeast(130.0))
    }
    var zoom by remember(destino, grande, ruta != null) { mutableFloatStateOf(1f) }
    var pan by remember(destino, grande, ruta != null) { mutableStateOf(Offset.Zero) }
    val dibujables = remember(campus) { campus.edificios.values.filterNot { it.id in Campus.enRevision } }
    val geometria = remember(campus, foco) {
        fun camino(ps: List<Punto>) = Path().apply {
            ps.forEachIndexed { i, p ->
                val x = (p.x - foco[0]).toFloat()
                val y = (p.y - foco[1]).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        val caminos = Path()
        val vias = Path()
        campus.tramos.forEach { t ->
            if (t.a in Campus.nodosEnRevision || t.b in Campus.nodosEnRevision) return@forEach
            val a = campus.puntos[t.a]; val b = campus.puntos[t.b]
            val path = if (t.servicio) vias else caminos
            path.moveTo((a.x - foco[0]).toFloat(), (a.y - foco[1]).toFloat())
            path.lineTo((b.x - foco[0]).toFloat(), (b.y - foco[1]).toFloat())
        }
        GeometriaPlano(
            limite = camino(campus.limite),
            lagos = campus.lagos.map(::camino),
            caminos = caminos,
            vias = vias,
            edificios = dibujables.associateWith { camino(it.forma) },
        )
    }
    val rutaPath = remember(ruta, foco) {
        ruta?.let { r ->
            Path().apply {
                r.puntos.forEachIndexed { i, p ->
                    val x = (p.x - foco[0]).toFloat()
                    val y = (p.y - foco[1]).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
            }
        }
    }
    val tinta = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
    }
    val etiquetas = remember { mutableMapOf<Edificio, Offset>() }
    val tocar by rememberUpdatedState(alTocar)
    val gestos = if (!grande) Modifier else Modifier.pointerInput(destino, ruta != null) {
        detectTransformGestures { centro, cambio, factor, _ ->
            val z = (zoom * factor).coerceIn(.12f, 10f)
            val ancla = centro - Offset(size.width / 2f, size.height / 2f)
            pan = ancla + (pan - ancla) * (z / zoom) + cambio
            zoom = z
        }
    }
    var tam by remember { mutableStateOf(IntSize.Zero) }
    val teselas = fondoLocal(detalle,tam,foco,pan,zoom)
    if (grande) {
        androidx.compose.foundation.layout.Row {
            androidx.compose.material3.TextButton(onClick = { zoom = (zoom * 1.5f).coerceAtMost(10f) }) {
                androidx.compose.material3.Text("Acercar")
            }
            androidx.compose.material3.TextButton(onClick = { zoom = (zoom / 1.5f).coerceAtLeast(.12f) }) {
                androidx.compose.material3.Text("Alejar")
            }
            androidx.compose.material3.TextButton(onClick = { zoom = 1f; pan = Offset.Zero }) {
                androidx.compose.material3.Text("Centrar")
            }
        }
    }
    Canvas(modifier.onSizeChanged { tam = it }.background(Color(0xFFE1EDDE)).then(gestos)
        .semantics {
            val descDestino = destino?.let { " Destino ${it.id}, ${it.nombre}." }.orEmpty()
            val descRuta = ruta?.let { " Ruta de ${it.metros} metros." }.orEmpty()
            contentDescription = "Campus Meléndez. " + visibles.joinToString { it.id } + descDestino + descRuta
        }
        .pointerInput(grande) {
            detectTapGestures(onDoubleTap = { zoom = 1f; pan = Offset.Zero }) { p ->
                val e = etiquetas.minByOrNull { (it.value - p).getDistance() }
                tocar(e?.takeIf { (it.value - p).getDistance() <= 26.dp.toPx() }?.key)
            }
        }) {
        val escala = min(size.width / foco[2], size.height / foco[3]).toFloat() * .78f * zoom
        fun pt(p: Punto) = center + pan + Offset((p.x-foco[0]).toFloat(), (p.y-foco[1]).toFloat()) * escala
        if (teselas.isNotEmpty()) {
            teselas.forEach { t ->
                val a = pt(t.desde)
                val b = pt(t.hasta)
                val izquierda = a.x.roundToInt()
                val arriba = a.y.roundToInt()
                drawImage(t.imagen, dstOffset=IntOffset(izquierda,arriba),
                    dstSize=IntSize(b.x.roundToInt()-izquierda,b.y.roundToInt()-arriba))
            }
        }
        val verde = Color(0xFF15593E)
        withTransform({
            translate(center.x + pan.x, center.y + pan.y)
            scale(escala, escala, Offset.Zero)
        }) {
            if (teselas.isEmpty()) {
                drawPath(geometria.limite, Color(0xFFCFE4C5))
                geometria.lagos.forEach { drawPath(it, Color(0xFF90C9DD)) }
                drawPath(geometria.vias, Color(0xFFECE9DC), style = Stroke(5.dp.toPx() / escala, cap = StrokeCap.Round))
                drawPath(geometria.caminos, Color.White, style = Stroke(2.dp.toPx() / escala, cap = StrokeCap.Round))
            }
            geometria.edificios.forEach { (e, huella) ->
                drawPath(huella, if (e == destino) Color(0xFF84BE97) else Color(0xFFEBE3D6))
                drawPath(huella, verde, style = Stroke(1.dp.toPx() / escala))
            }
            rutaPath?.let { trazo ->
                drawPath(trazo, Color.White, style = Stroke(7.dp.toPx() / escala, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(trazo, verde, style = Stroke(4.dp.toPx() / escala, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        ruta?.let {
            drawCircle(verde,5.dp.toPx(),pt(it.puntos.first()))
            drawCircle(Color(0xFFCD5510),5.dp.toPx(),pt(it.puntos.last()))
        }
        tinta.textSize = 12.dp.toPx()
        etiquetas.clear()
        val candidatos = if (grande && escala > .85f * density) (visibles + dibujables).distinctBy { it.id } else visibles
        candidatos.sortedBy { it != destino }.forEach { e ->
            val c = pt(e.centro)
            var pos = c
            for (dy in listOf(0, -28, 28, -56, 56)) {
                val u = c + Offset(0f,dy.dp.toPx())
                if (u.y in 11.dp.toPx()..(size.height-11.dp.toPx()) &&
                    etiquetas.values.none { (it-u).getDistance()<27.dp.toPx() }) { pos=u; break }
            }
            etiquetas[e] = pos
            if (pos != c) drawLine(verde,c,pos,1.dp.toPx())
            val fondo = if (e == destino) verde else Color.White
            drawRoundRect(fondo,pos-Offset(19.dp.toPx(),11.dp.toPx()),
                androidx.compose.ui.geometry.Size(38.dp.toPx(),22.dp.toPx()),
                androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
            tinta.color = (if (e == destino) Color.White else verde).toArgb()
            drawContext.canvas.nativeCanvas.drawText(e.id,pos.x,pos.y+4.dp.toPx(),tinta)
        }
        gps?.let {
            drawCircle(Color.White,7.dp.toPx(),pt(it))
            drawCircle(Color(0xFF2374D4),5.dp.toPx(),pt(it))
        }
    }
}

private class GeometriaPlano(
    val limite: Path,
    val lagos: List<Path>,
    val caminos: Path,
    val vias: Path,
    val edificios: Map<Edificio, Path>,
)

private fun Edificio?.orEmptyForma() = this?.forma.orEmpty()
