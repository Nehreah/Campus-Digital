package com.campusdigital.platform.pdf

/**
 * Límites de seguridad del lector (plan 4.2).
 *
 * El tabulado real del SIRA pesa 182 KB y tiene 2 páginas; estos valores dejan
 * margen para tabulados más largos sin permitir que un archivo enorme agote la
 * memoria o bloquee la interfaz.
 */
data class LimitesDePdf(
    val tamanoMaximoBytes: Int = 16 * 1024 * 1024,
    val paginasMaximas: Int = 40,
    val tiempoMaximoMs: Long = 20_000,
) {
    init {
        require(tamanoMaximoBytes > 0) { "El tamaño máximo debe ser positivo." }
        require(paginasMaximas > 0) { "El número de páginas debe ser positivo." }
        require(tiempoMaximoMs > 0) { "El tiempo máximo debe ser positivo." }
    }
}
