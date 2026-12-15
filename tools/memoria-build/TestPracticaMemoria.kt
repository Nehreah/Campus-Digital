package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.domain.memoria.SelloMemoria
import com.campusdigital.core.model.memoria.IdMemoria

fun main() {
    val modos = ModoPracticaMemoria.entries
    check(modos.size == 9 && modos.map { it.sello }.distinct().size == 9)
    check(modos.sumOf { ejerciciosPractica(it).size } == 18)
    for (modo in modos) {
        val ejercicios = ejerciciosPractica(modo)
        check(ejercicios.size == 2)
        for (e in ejercicios) {
            check(e.contexto.isNotBlank() && e.consigna.isNotBlank())
            when (e) {
                is EjercicioPracticaMemoria.Orden -> {
                    check(e.solucion.sorted() == e.tarjetas.indices.toList())
                    check(e.solucion != e.tarjetas.indices.toList())
                    check(e.explicacion.isNotBlank())
                }
                is EjercicioPracticaMemoria.Seleccion -> {
                    check(e.correctas.size == 1 && e.correctas.all { it in e.opciones.indices })
                    check(e.opciones.distinct().size == e.opciones.size && e.explicacion.isNotBlank())
                }
                is EjercicioPracticaMemoria.Lectura -> check(e.perspectivas.size >= 2)
            }
        }
    }
    check(moverTarjetaPractica(listOf(0,1,2), 0, -1) == listOf(0,1,2))
    check(moverTarjetaPractica(listOf(0,1,2), 1, -1) == listOf(1,0,2))
    check(moverTarjetaPractica(listOf(0,1,2), 1, 1) == listOf(0,2,1))
    check(moverTarjetaPractica(listOf(0,1,2), 2, 1) == listOf(0,1,2))
    check(practicasTerminadas(null).isEmpty())
    val sello = SelloMemoria(modos.first().sello, 1)
    val progreso = ProgresoMemoria(sellos = listOf(sello, sello, SelloMemoria(IdMemoria("otro_sello"), 2)))
    check(practicasTerminadas(progreso) == setOf(modos.first()))
    println("Prácticas de Memoria: 9 modos, 18 ejercicios y progreso aislado.")
}
