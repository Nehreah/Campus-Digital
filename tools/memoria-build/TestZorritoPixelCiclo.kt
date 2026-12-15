package com.campusdigital.feature.historia

/** Ejecutar junto a ZorritoPixelCiclo.kt mediante kotlinc (sin Android). */
fun main() {
    for (estado in ZorritoPixelEstado.values()) {
        var frame = 0
        val frames = mutableListOf<Int>()
        repeat(estado.cantidad) {
            frames.add(frame)
            check(estado.duracion(frame) > 0)
            val siguiente = estado.siguiente(frame)
            if (it == estado.cantidad - 1) {
                check(siguiente == if (estado.repetible) 0 else null)
            } else frame = checkNotNull(siguiente)
        }
        check(frames == (0 until estado.cantidad).toList())
        check(estado.estable in frames)
    }
    check(ZorritoPixelEstado.HALLAZGO.estable == 5)
    check(ZorritoPixelEstado.HALLAZGO.duracionTotal == 970)
    for ((a, b, e) in listOf(Triple(47,48,0),Triple(48,48,1),Triple(95,150,1),Triple(96,144,2),Triple(200,144,3),Triple(0,0,0))) {
        check(escalaZorritoPixel(a,b)==e)
    }
    println("4 ciclos y 6 casos de escala entera: OK")
}
