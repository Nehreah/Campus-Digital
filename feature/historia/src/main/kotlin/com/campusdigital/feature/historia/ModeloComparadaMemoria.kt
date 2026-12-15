package com.campusdigital.feature.historia

import com.campusdigital.core.model.memoria.*

/** Día ordinal gregoriano, usado solo como coordenada. No transforma fechas parciales en hechos. */
fun diaOrdinalMemoria(anio: Int, mes: Int = 1, dia: Int = 1): Int {
    val a = anio - 1
    val bisiesto = anio % 4 == 0 && (anio % 100 != 0 || anio % 400 == 0)
    val meses = intArrayOf(31, if (bisiesto) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    return 365 * a + a / 4 - a / 100 + a / 400 + meses.take(mes - 1).sum() + dia - 1
}

private fun FechaParcial.cotaInicial() = diaOrdinalMemoria(anio, mes ?: 1, dia ?: 1)
private fun FechaParcial.cotaFinal(): Int {
    val m = mes
    return when {
        dia != null -> cotaInicial()
        m == null -> diaOrdinalMemoria(anio + 1) - 1
        m == 12 -> diaOrdinalMemoria(anio + 1) - 1
        else -> diaOrdinalMemoria(anio, m + 1) - 1
    }
}

data class BandaComparada(val evento: AcontecimientoMemoria, val inicio: Int, val fin: Int)
data class VentanaComparada(val inicio: Int, val fin: Int) {
    init { require(fin > inicio) }
    val amplitud get() = fin - inicio
    fun posicion(dia: Int): Float = (dia - inicio).toFloat() / amplitud
    fun incluye(banda: BandaComparada) = banda.inicio <= fin && banda.fin >= inicio
    fun mover(pasos: Int, total: VentanaComparada): VentanaComparada {
        val ancho = minOf(amplitud, total.amplitud)
        val nuevo = (inicio.toLong() + pasos.toLong() * maxOf(1, ancho / 2)).coerceIn(total.inicio.toLong(), (total.fin - ancho).toLong()).toInt()
        return VentanaComparada(nuevo, nuevo + ancho)
    }
    fun zoom(factor: Int, total: VentanaComparada): VentanaComparada {
        require(factor in 1..16)
        val ancho = maxOf(1, total.amplitud / factor)
        val centro = inicio + amplitud / 2
        val nuevo = (centro - ancho / 2).coerceIn(total.inicio, total.fin - ancho)
        return VentanaComparada(nuevo, nuevo + ancho)
    }
}

data class CronologiaComparada(val bandas: List<BandaComparada>, val sinFecha: List<AcontecimientoMemoria>, val escala: VentanaComparada?)
fun CatalogoMemoria.comparada(): CronologiaComparada {
    val eventos = cronologia()
    val bandas = eventos.mapNotNull { e ->
        val fechaInicio = e.fecha.inicio ?: return@mapNotNull null
        val inicio = fechaInicio.cotaInicial()
        val fin = (e.fecha.fin ?: fechaInicio).cotaFinal()
        if (fin < inicio) null else BandaComparada(e, inicio, fin)
    }
    val escala = if (bandas.isEmpty()) null else {
        val inicio = bandas.minOf { it.inicio }; val fin = bandas.maxOf { it.fin }
        if (inicio == fin && fin == diaOrdinalMemoria(10000) - 1) VentanaComparada(inicio - 1, fin)
        else VentanaComparada(inicio, maxOf(inicio + 1, fin))
    }
    return CronologiaComparada(bandas, eventos.filter { e -> bandas.none { it.evento.id == e.id } }, escala)
}

/** Inversión de la coordenada para rotular el eje, no para datar acontecimientos. */
fun etiquetaEjeComparada(dia: Int): String {
    var bajo = 1; var alto = 10000
    while (bajo + 1 < alto) {
        val medio = (bajo + alto) / 2
        if (diaOrdinalMemoria(medio) <= dia) bajo = medio else alto = medio
    }
    val mes = (1..12).last { diaOrdinalMemoria(bajo, it) <= dia }
    return "${dia - diaOrdinalMemoria(bajo, mes) + 1}/${mes}/$bajo"
}

enum class TipoNodoConstelacion { ACONTECIMIENTO, CONCEPTO }
data class NodoConstelacion(val id: IdMemoria, val tipo: TipoNodoConstelacion, val titulo: String)
data class AristaConstelacion(val desde: NodoConstelacion, val hacia: NodoConstelacion, val tipo: String, val fundamento: String, val fuentes: List<FuenteMemoria>)
data class ConstelacionMemoria(val nodos: List<NodoConstelacion>, val aristas: List<AristaConstelacion>) {
    fun conexiones(nodo: NodoConstelacion) = aristas.filter { it.desde == nodo || it.hacia == nodo }
}

/** Reutiliza las defensas de detalle y rutas. No crea aristas por proximidad ni coincidencia. */
fun CatalogoMemoria.constelacion(): ConstelacionMemoria {
    val detalles = cronologia().mapNotNull { detalle(it.id) }.associateBy { it.evento.id }
    val eventos = detalles.values.associate { it.evento.id to NodoConstelacion(it.evento.id, TipoNodoConstelacion.ACONTECIMIENTO, it.evento.titulo) }
    val rutas = rutasTematicas()
    val temas = rutas.associate { it.concepto.id to NodoConstelacion(it.concepto.id, TipoNodoConstelacion.CONCEPTO, it.concepto.titulo) }
    val aristas = detalles.values.flatMap { d -> d.relaciones.mapNotNull { r ->
        val desde = eventos[r.relacion.desdeId] ?: return@mapNotNull null
        val hacia = eventos[r.relacion.haciaId] ?: return@mapNotNull null
        AristaConstelacion(desde, hacia, etiquetaRelacion(r.relacion.tipo), r.relacion.fundamento, r.fuentes.distinctBy { it.id })
    } }.distinct() + rutas.flatMap { ruta -> ruta.pasos.mapNotNull { paso ->
        val desde = eventos[paso.evento.id] ?: return@mapNotNull null
        val hacia = temas[ruta.concepto.id] ?: return@mapNotNull null
        AristaConstelacion(desde, hacia, "Vínculo conceptual · ${etiquetaAfirmacion(paso.afirmacion.afirmacion.tipo)}", paso.vinculo.explicacion,
            (listOf(ruta.fuente) + paso.afirmacion.evidencias.map { it.fuente }).distinctBy { it.id })
    } }
    return ConstelacionMemoria((eventos.values + temas.values).sortedWith(compareBy<NodoConstelacion> { it.tipo.name }.thenBy { it.id.valor }), aristas.distinct())
}
