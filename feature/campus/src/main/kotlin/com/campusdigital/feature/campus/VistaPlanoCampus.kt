package com.campusdigital.feature.campus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.DashPathEffect
import android.graphics.Typeface
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.campusdigital.core.domain.campus.NodoPeatonal
import com.campusdigital.core.domain.campus.GrafoPeatonal
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

internal data class MarcadorPlano(val id: String, val lon: Double, val lat: Double, val texto: String, val color: String, val nombre: String? = null)
private data class FormaPlano(val capa: String, val estilo: String, val camino: Path, val limites: RectF)
private data class GrupoPlano(val ids: List<String>, val x: Float, val y: Float, val texto: String, val color: String, val nombre: String?)

/** Renderizador del ámbito campus: sin SDK cartográfico, tráfico, teselas ni almacenamiento de GPS. */
internal class VistaPlanoCampus(contexto: Context, private val local: MapaLocal) : View(contexto) {
    private val p = ProyeccionCampus(local.limites)
    private val densidad = resources.displayMetrics.density
    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
    private val formas = local.figuras.sortedBy { listOf("campus_areas","campus_agua","campus_vias","campus_edificios").indexOf(it.capa) }.map { figura ->
        val path = camino(figura.puntos, figura.capa!="campus_vias")
        val bounds = RectF().also { path.computeBounds(it, true) }
        FormaPlano(figura.capa, figura.estilo, path, bounds)
    }
    private val colores = mutableMapOf<String,Int>()
    var alExplorar: () -> Unit = {}
    private val contorno = local.perimetro.takeIf { it.isNotEmpty() }?.let { camino(it, true) }
    private data class NodoProyectado(val nodo: NodoPeatonal, val mx: Double, val my: Double)
    private data class MarcadorProyectado(val marcador: MarcadorPlano, val mx: Double, val my: Double)
    private data class GrupoBase(val ids: List<String>, val mx: Double, val my: Double, val texto: String, val color: String, val nombre: String?)

    private var nodosRuta = emptyList<NodoProyectado>()
    private var nodosSeleccionables = emptyList<NodoProyectado>()
    private var redRuta: Path? = null
    private var seleccionandoNodo = false
    private var nodosPermitidos: Set<String>? = null
    private var extremos = emptyList<Pair<Boolean, NodoProyectado>>()
    var alElegirNodo: (NodoPeatonal?) -> Unit = {}
    fun redPeatonal(grafo: GrafoPeatonal?) {
        nodosRuta = grafo?.nodosDisponibles().orEmpty().map { n -> NodoProyectado(n, p.x(n.longitud), p.y(n.latitud)) }
        nodosSeleccionables = nodosRuta.filter { nodosPermitidos?.contains(it.nodo.id) != false }
        redRuta = grafo?.let { g -> Path().apply {
            for (t in g.tramosDisponibles()) {
                val a = g.nodo(t.desde) ?: continue
                val b = g.nodo(t.hasta) ?: continue
                moveTo(p.x(a.longitud).toFloat(), p.y(a.latitud).toFloat())
                lineTo(p.x(b.longitud).toFloat(), p.y(b.latitud).toFloat())
            }
        } }
        invalidate()
    }
    fun modoSendero(activo: Boolean, origen: NodoPeatonal?, destino: NodoPeatonal?, permitidos: Set<String>? = null) {
        nodosPermitidos = permitidos
        nodosSeleccionables = nodosRuta.filter { nodosPermitidos?.contains(it.nodo.id) != false }
        seleccionandoNodo = activo
        extremos = listOfNotNull(
            origen?.let { true to NodoProyectado(it, p.x(it.longitud), p.y(it.latitud)) },
            destino?.let { false to NodoProyectado(it, p.x(it.longitud), p.y(it.latitud)) },
        )
        invalidate()
    }
    private var centroX = p.ancho / 2
    private var centroY = p.alto / 2
    private var escala = 1.0
    private var minima = 1.0
    private var lista = emptyList<MarcadorProyectado>()
    private var gruposBase = emptyList<GrupoBase>()
    private var escalaGrupos = -1.0
    private var grupos = emptyList<GrupoPlano>()
    private var ruta: Path? = null
    private var gps: PosicionCampusLocal? = null
    var alSeleccionar: (List<String>) -> Unit = {}
    val puedeAmpliar get() = escala < minima * 32
    private fun camino(puntos: List<CoordenadaCampus>, cerrar: Boolean): Path = Path().apply {
        puntos.forEachIndexed { i, pt ->
            val x = p.x(pt.lon).toFloat(); val y = p.y(pt.lat).toFloat()
            if (i==0) moveTo(x,y) else lineTo(x,y)
        }
        if (cerrar) close()
    }
    private fun px(x: Double) = (width/2.0+(x-centroX)*escala).toFloat()
    private fun py(y: Double) = (height/2.0+(y-centroY)*escala).toFloat()
    private fun acotar() {
        centroX=centroX.coerceIn(0.0,p.ancho); centroY=centroY.coerceIn(0.0,p.alto)
        escala=escala.coerceIn(minima,minima*32)
        invalidate()
    }
    override fun onSizeChanged(w: Int,h: Int,oldw: Int,oldh: Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        if(w>0&&h>0) {
            val zoomRelativo = escala / minima
            minima=min((w-24*densidad).coerceAtLeast(1f)/p.ancho,(h-24*densidad).coerceAtLeast(1f)/p.alto)
            if (oldw <= 0 || oldh <= 0) verCompleto() else {
                escala = minima * zoomRelativo
                acotar()
            }
        }
    }
    fun verCompleto() { centroX=p.ancho/2; centroY=p.alto/2; escala=minima; acotar() }
    fun centrar(lon: Double,lat: Double, ampliar: Boolean=false) {
        centroX=p.x(lon); centroY=p.y(lat)
        if(ampliar) escala=max(escala,minima*4)
        acotar()
    }
    fun ampliar(lon:Double,lat:Double) { escala*=2; centrar(lon,lat) }
    fun cambiarZoom(factor: Double) { alExplorar(); escala *= factor; acotar() }
    fun marcadores(nuevos: List<MarcadorPlano>) {
        lista = nuevos.map { m -> MarcadorProyectado(m, p.x(m.lon), p.y(m.lat)) }
        escalaGrupos = -1.0
        invalidate()
    }
    fun ubicacion(nueva: PosicionCampusLocal?) { gps=nueva; invalidate() }
    fun recorrido(puntos: List<CoordenadaCampus>) {
        ruta=if(puntos.size>1) camino(puntos,false) else null
        if(puntos.isNotEmpty()) {
            val xs=puntos.map { p.x(it.lon) }; val ys=puntos.map { p.y(it.lat) }
            val x1=xs.min(); val x2=xs.max(); val y1=ys.min(); val y2=ys.max()
            centroX=(x1+x2)/2; centroY=(y1+y2)/2
            escala=min((width-72*densidad).coerceAtLeast(1f)/max(20.0,x2-x1),(height-72*densidad).coerceAtLeast(1f)/max(20.0,y2-y1))
        }
        acotar()
    }
    private fun color(hex:String)=colores.getOrPut(hex) { Color.parseColor(hex) }
    private fun fondo(c:Canvas, path:Path, relleno:String, borde:String?=null, grosor:Float=1f) {
        pintura.style=Paint.Style.FILL; pintura.color=color(relleno); c.drawPath(path,pintura)
        borde?.let { linea(c,path,it,grosor) }
    }
    private fun linea(c:Canvas, path:Path, colorHex:String, dp:Float, discontinua:Boolean=false) {
        pintura.style=Paint.Style.STROKE; pintura.strokeWidth=(dp*densidad/escala).toFloat()
        pintura.strokeCap=Paint.Cap.ROUND; pintura.strokeJoin=Paint.Join.ROUND
        pintura.pathEffect = if (discontinua) DashPathEffect(floatArrayOf((3*densidad/escala).toFloat(),(2*densidad/escala).toFloat()),0f) else null
        pintura.color=color(colorHex);c.drawPath(path,pintura);pintura.pathEffect=null;pintura.style=Paint.Style.FILL
    }
    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        c.drawColor(color("#e5e7eb"))
        val guardado=c.save()
        c.translate(px(0.0),py(0.0));c.scale(escala.toFloat(),escala.toFloat())
        c.clipRect(0f,0f,p.ancho.toFloat(),p.alto.toFloat())
        contorno?.let { c.clipPath(it) }
        pintura.style=Paint.Style.FILL;pintura.color=color("#f5f3ed");c.drawRect(0f,0f,p.ancho.toFloat(),p.alto.toFloat(),pintura)
        // Se evita dibujar geometrías que quedan fuera de la cámara. Margen para trazos y bordes.
        val margen = 12*densidad/escala
        val izquierda = centroX-width/(2*escala)-margen
        val derecha = centroX+width/(2*escala)+margen
        val arriba = centroY-height/(2*escala)-margen
        val abajo = centroY+height/(2*escala)+margen
        formas.forEach { f ->
            val bounds=f.limites
            if(bounds.right<izquierda || bounds.left>derecha || bounds.bottom<arriba || bounds.top>abajo) return@forEach
            val forma=f.camino
            when(f.capa) {
                "campus_areas" -> fondo(c,forma,"#dce9cf")
                "campus_agua" -> fondo(c,forma,"#9acddd","#6ca8ba")
                "campus_vias" -> when(f.estilo) {
                    "sendero" -> { linea(c,forma,"#c4c6b9",2.8f);linea(c,forma,"#fffdf4",1.5f) }
                    "escaleras" -> linea(c,forma,"#9b8c72",2.2f,true)
                    else -> { linea(c,forma,"#bcbab0",5f);linea(c,forma,"#ffffff",3f) }
                }
                "campus_edificios" -> fondo(c,forma,"#c2b5d7","#8574a0",1f)
            }
        }
        if (seleccionandoNodo) redRuta?.let { linea(c,it,"#86948e",3f) }
        ruta?.let { linea(c,it,"#ffffff",8f);linea(c,it,"#6547bd",5f) }
        contorno?.let { linea(c,it,"#52735a",2f) }
        c.restoreToCount(guardado)
        val tamaño = 44 * densidad
        if (escala != escalaGrupos) {
            escalaGrupos = escala
            gruposBase = lista.groupBy { m ->
                floor(m.mx * escala / tamaño).toLong() to floor(m.my * escala / tamaño).toLong()
            }.values.map { ms ->
                val uno = ms.singleOrNull()?.marcador
                GrupoBase(
                    ids = ms.map { it.marcador.id },
                    mx = ms.map { it.mx }.average(),
                    my = ms.map { it.my }.average(),
                    texto = uno?.texto ?: ms.size.coerceAtMost(99).toString(),
                    color = uno?.color ?: "#263B60",
                    nombre = uno?.nombre,
                )
            }
        }
        grupos = gruposBase.map { b -> GrupoPlano(b.ids, px(b.mx), py(b.my), b.texto, b.color, b.nombre) }
        for(g in if (seleccionandoNodo) emptyList() else grupos) {
            if(g.x !in -20f..width+20f || g.y !in -20f..height+20f) continue
            pintura.style=Paint.Style.FILL;pintura.color=Color.WHITE;c.drawCircle(g.x,g.y,13*densidad,pintura)
            pintura.color=color(g.color);c.drawCircle(g.x,g.y,11*densidad,pintura)
            pintura.color=Color.WHITE;pintura.textSize=(if(g.texto.length>3) 8 else 10)*densidad;pintura.typeface=Typeface.DEFAULT_BOLD;pintura.textAlign=Paint.Align.CENTER
            c.drawText(g.texto,g.x,g.y-(pintura.ascent()+pintura.descent())/2,pintura)
        }
        // Los nombres aparecen solo al acercarse; los rótulos no esconden otros marcadores.
        if (!seleccionandoNodo && escala >= minima * 8) {
            val ocupados = grupos.map { g -> RectF(g.x-14*densidad,g.y-14*densidad,g.x+14*densidad,g.y+14*densidad) }.toMutableList()
            pintura.textSize=11*densidad; pintura.typeface=Typeface.DEFAULT; pintura.textAlign=Paint.Align.CENTER
            for (g in grupos) {
                val nombre = g.nombre?.takeIf { it.isNotBlank() } ?: continue
                val titulo = if (nombre.length <= 34) nombre else nombre.take(33) + "…"
                val mitad = pintura.measureText(titulo)/2 + 4*densidad
                val rect = RectF(g.x-mitad,g.y+15*densidad,g.x+mitad,g.y+32*densidad)
                if(rect.left<0 || rect.right>width || rect.top<0 || rect.bottom>height || ocupados.any { RectF.intersects(it,rect) }) continue
                ocupados.add(rect)
                pintura.color=color("#fffdf7"); c.drawRoundRect(rect,4*densidad,4*densidad,pintura)
                pintura.color=color("#263B60"); c.drawText(titulo,g.x,rect.centerY()-(pintura.ascent()+pintura.descent())/2,pintura)
            }
        }
        if (seleccionandoNodo) {
            pintura.style=Paint.Style.FILL; pintura.color=color("#16856a")
            nodosSeleccionables.forEach { n -> c.drawCircle(px(n.mx),py(n.my),3*densidad,pintura) }
        }
        extremos.forEach { (esOrigen,n) ->
            pintura.style=Paint.Style.FILL; pintura.color=Color.WHITE
            val x=px(n.mx); val y=py(n.my)
            c.drawCircle(x,y,11*densidad,pintura)
            pintura.color=color(if(esOrigen) "#16856a" else "#6547bd")
            c.drawCircle(x,y,8*densidad,pintura)
        }
        // Norte arriba y escala métrica aproximada de la proyección local.
        pintura.style=Paint.Style.FILL; pintura.color=color("#475569"); pintura.typeface=Typeface.DEFAULT_BOLD
        pintura.textSize=12*densidad;pintura.textAlign=Paint.Align.LEFT
        c.drawText("N ↑",12*densidad,18*densidad,pintura)
        val referencia=75*densidad/escala
        val magnitud=Math.pow(10.0,kotlin.math.floor(kotlin.math.log10(referencia)))
        val distancia=(if(referencia/magnitud >= 5) 5 else if(referencia/magnitud >= 2) 2 else 1)*magnitud
        val largo=(distancia*escala).toFloat()
        val base=height-16*densidad
        pintura.strokeWidth=2*densidad;c.drawLine(12*densidad,base,12*densidad+largo,base,pintura)
        pintura.textSize=10*densidad;c.drawText("${distancia.toInt().coerceAtLeast(1)} m",12*densidad,base-4*densidad,pintura)
        gps?.let { dato ->
            val x=px(p.x(dato.longitud));val y=py(p.y(dato.latitud))
            pintura.style=Paint.Style.FILL;pintura.color=Color.argb(38,23,102,194)
            c.drawCircle(x,y,(dato.precisionMetros*escala).toFloat(),pintura)
            pintura.color=Color.WHITE;c.drawCircle(x,y,9*densidad,pintura)
            pintura.color=color("#1766c2");c.drawCircle(x,y,7*densidad,pintura)
        }
    }
    private val zoom=ScaleGestureDetector(contexto,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(d:ScaleGestureDetector):Boolean {
            alExplorar()
            val antes=escala
            escala=(escala*d.scaleFactor).coerceIn(minima,minima*32)
            centroX+=(d.focusX-width/2.0)*(1/antes-1/escala)
            centroY+=(d.focusY-height/2.0)*(1/antes-1/escala)
            acotar();return true
        }
    })
    private val gesto=GestureDetector(contexto,object:GestureDetector.SimpleOnGestureListener(){
        override fun onDown(e:MotionEvent)=true
        override fun onScroll(e1:MotionEvent?,e2:MotionEvent,dx:Float,dy:Float):Boolean {
            if(!zoom.isInProgress) { alExplorar(); centroX+=dx/escala;centroY+=dy/escala;acotar() }; return true
        }
        override fun onDoubleTap(e:MotionEvent):Boolean {
            alExplorar()
            val antes=escala
            escala=(escala*2).coerceIn(minima,minima*32)
            centroX+=(e.x-width/2.0)*(1/antes-1/escala)
            centroY+=(e.y-height/2.0)*(1/antes-1/escala)
            acotar();return true
        }
        override fun onSingleTapConfirmed(e:MotionEvent):Boolean {
            val alcance=20*densidad
            if(seleccionandoNodo) {
                // Selección visual de un nodo real. La tolerancia nunca supera 20 m del mapa.
                val tolerancia=min(alcance.toDouble(),20.0*escala)
                val nodo=nodosSeleccionables.minByOrNull { n ->
                    val dx=px(n.mx)-e.x; val dy=py(n.my)-e.y
                    dx*dx+dy*dy
                }?.takeIf { n ->
                    val dx=px(n.mx)-e.x; val dy=py(n.my)-e.y
                    (dx*dx+dy*dy).toDouble()<=tolerancia*tolerancia
                }?.nodo
                alElegirNodo(nodo); performClick(); return true
            }
            val grupo=grupos.filter { (it.x-e.x)*(it.x-e.x)+(it.y-e.y)*(it.y-e.y)<=alcance*alcance }
                .minByOrNull { (it.x-e.x)*(it.x-e.x)+(it.y-e.y)*(it.y-e.y) }
            if(grupo!=null) { alSeleccionar(grupo.ids);performClick();return true }
            return false
        }
    })
    override fun onTouchEvent(event:MotionEvent):Boolean {
        if(event.actionMasked==MotionEvent.ACTION_DOWN)parent?.requestDisallowInterceptTouchEvent(true)
        zoom.onTouchEvent(event);gesto.onTouchEvent(event)
        if(event.actionMasked==MotionEvent.ACTION_UP||event.actionMasked==MotionEvent.ACTION_CANCEL) parent?.requestDisallowInterceptTouchEvent(false)
        return true
    }
    override fun performClick():Boolean { super.performClick();return true }
}
