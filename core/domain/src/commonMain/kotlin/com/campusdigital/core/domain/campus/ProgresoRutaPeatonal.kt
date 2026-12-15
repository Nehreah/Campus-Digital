package com.campusdigital.core.domain.campus

import kotlin.math.*

enum class GiroRutaPeatonal { IZQUIERDA, DERECHA, RETORNO }

sealed interface ProgresoRutaPeatonal {
    data object SinPrecision : ProgresoRutaPeatonal
    data object Ambiguo : ProgresoRutaPeatonal
    data class Fuera(val distanciaMetros: Double) : ProgresoRutaPeatonal
    data class EnRuta(
        val restantesMetros: Double,
        val distanciaLateralMetros: Double,
        val proximoGiro: GiroRutaPeatonal?,
        val hastaGiroMetros: Double?,
        val cercaDestino: Boolean,
    ) : ProgresoRutaPeatonal
}

/** Proyección referencial sobre una ruta existente. No cambia la posición GPS ni crea conexiones.
 * Los giros se expresan respecto del sentido origen-destino (no respecto de la brújula del teléfono).
 */
fun estimarProgresoRuta(
    ruta: ResultadoRutaPeatonal.Encontrada,
    longitud: Double,
    latitud: Double,
    precisionMetros: Double,
): ProgresoRutaPeatonal {
    if (longitud !in -180.0..180.0 || latitud !in -90.0..90.0 ||
        precisionMetros !in 0.01..20.0 || ruta.nodos.isEmpty()) return ProgresoRutaPeatonal.SinPrecision
    val k = 111195.0
    val kx = k * cos(latitud * PI / 180)
    fun xy(n: NodoPeatonal) = (n.longitud-longitud)*kx to (n.latitud-latitud)*k
    val pts = ruta.nodos.map(::xy)
    val final = pts.last()
    val distanciaFinal = hypot(final.first, final.second)
    val limite = max(12.0, precisionMetros + 6)
    if (ruta.pasos.isEmpty()) {
        return if (distanciaFinal > limite) ProgresoRutaPeatonal.Fuera(distanciaFinal)
        else ProgresoRutaPeatonal.EnRuta(0.0,distanciaFinal,null,null,distanciaFinal<=8 && precisionMetros<=10)
    }
    if (ruta.pasos.size != pts.lastIndex) return ProgresoRutaPeatonal.SinPrecision
    data class Candidato(val indice: Int, val distancia: Double, val recorrido: Double)
    val acumulados = mutableListOf(0.0)
    val opciones = pts.zipWithNext().mapIndexed { i,(a,b) ->
        val dx=b.first-a.first; val dy=b.second-a.second
        val den=dx*dx+dy*dy
        val t=if(den>0) (-(a.first*dx+a.second*dy)/den).coerceIn(0.0,1.0) else 0.0
        val peso=ruta.pasos[i].tramo.milimetros/1000.0
        val inicio=acumulados.last()
        acumulados.add(inicio+peso)
        Candidato(i,hypot(a.first+t*dx,a.second+t*dy),inicio+t*peso)
    }
    val mejor=opciones.minByOrNull { it.distancia } ?: return ProgresoRutaPeatonal.SinPrecision
    if(mejor.distancia>limite) return ProgresoRutaPeatonal.Fuera(mejor.distancia)
    // En lazos o senderos paralelos una sola lectura no permite distinguir tramos lejanos.
    if(opciones.any { abs(it.recorrido-mejor.recorrido)>max(30.0,2*precisionMetros) &&
                it.distancia<=min(limite,mejor.distancia+max(3.0,precisionMetros/2)) }) return ProgresoRutaPeatonal.Ambiguo
    val restante=(ruta.metros-mejor.recorrido).coerceAtLeast(0.0)
    var giro: GiroRutaPeatonal? = null
    var hasta: Double? = null
    for(i in mejor.indice+1 until pts.lastIndex) {
        val a=pts[i-1]; val b=pts[i]; val c=pts[i+1]
        val ux=b.first-a.first; val uy=b.second-a.second
        val vx=c.first-b.first; val vy=c.second-b.second
        if(hypot(ux,uy)<5 || hypot(vx,vy)<5) continue
        val distancia=acumulados[i]-mejor.recorrido
        if(distancia<max(5.0,precisionMetros/2)) continue
        val angulo=atan2(ux*vy-uy*vx,ux*vx+uy*vy)*180/PI
        if(abs(angulo)<35) continue
        giro=when {
            abs(angulo)>=150 -> GiroRutaPeatonal.RETORNO
            angulo>0 -> GiroRutaPeatonal.IZQUIERDA
            else -> GiroRutaPeatonal.DERECHA
        }
        hasta=distancia
        break
    }
    return ProgresoRutaPeatonal.EnRuta(restante,mejor.distancia,giro,hasta,
        restante<=10 && distanciaFinal<=8 && precisionMetros<=10)
}
