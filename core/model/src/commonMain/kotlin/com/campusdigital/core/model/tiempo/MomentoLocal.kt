package com.campusdigital.core.model.tiempo

import com.campusdigital.core.model.academico.MesAcademico

/**
 * Instante local del dispositivo en America/Bogota (plan 6.9).
 *
 * [fechaHora] usa el mismo formato que las tareas (`AAAA-MM-DDTHH:MM`), así que
 * se puede comparar como texto. [indiceDia] sigue el orden de clase: 0 lunes,
 * 1 martes, …, 5 sábado y 6 domingo. La app lo construye con el reloj del
 * sistema; las pruebas usan un valor fijo.
 */
data class MomentoLocal(
    val fechaHora: String,
    val anio: Int,
    val mes: MesAcademico,
    val indiceDia: Int,
    val hora: Int,
    val minuto: Int,
) {
    init {
        require(indiceDia in 0..6) { "El día debe estar entre lunes (0) y domingo (6)." }
        require(hora in 0..23) { "La hora debe estar entre 0 y 23." }
        require(minuto in 0..59) { "El minuto debe estar entre 0 y 59." }
    }

    /** Minutos transcurridos desde la medianoche. */
    val minutoDelDia: Int
        get() = hora * 60 + minuto
}
