// Adaptado del minimapa de PsicoRuta, revisión 04.
package com.campusdigital.feature.campus.melendez

/**
 * El control sólo vive durante una sesión visible. Los tiempos se miden con el
 * reloj monotónico del dispositivo para ignorar lecturas atrasadas del GPS.
 */
internal class Seguimiento(private val campus: Campus) {
    private var ultima = -1L
    private var exteriorPendiente = false
    private var llegadaDesde: Long? = null

    var punto: Punto? = null
        private set

    fun registrar(p: Punto, precision: Float, instante: Long, ahora: Long): Boolean {
        if (instante <= ultima || ahora - instante !in 0L..15000L ||
            !precision.isFinite() || precision <= 0f || precision > 25f || !p.x.isFinite() || !p.y.isFinite()) return false
        ultima = instante
        // Evitar un salto a la portería por una única medición fuera del límite.
        val saliendo = punto?.let(campus::dentro) == true && !campus.dentro(p)
        if (saliendo && !exteriorPendiente) {
            exteriorPendiente = true
            llegadaDesde = null
            return false
        }
        exteriorPendiente = false
        punto = p
        return true
    }

    fun pausaExterior(): Long {
        val p = punto ?: return 0L
        if (campus.dentro(p)) return 0L
        val metros = campus.puertas.minOf { campus.puntos[it.nodo].distancia(p) }
        return when {
            metros < 100 -> 15000L
            metros < 500 -> 45000L
            else -> 120000L
        }
    }

    fun llegada(destino: Punto, precision: Float, instante: Long): Boolean {
        val p = punto
        if (p == null || !campus.dentro(p) || precision > 12f || p.distancia(destino) > 12) {
            llegadaDesde = null
            return false
        }
        val previo = llegadaDesde
        if (previo == null || instante - previo > 30000L) {
            llegadaDesde = instante
            return false
        }
        return instante - previo >= 4000L
    }
}
