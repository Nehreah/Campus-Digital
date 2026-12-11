package com.campusdigital.feature.tasks

import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.tareas.PrioridadDeTarea
import com.campusdigital.core.model.academico.tareas.TipoDeTarea

/**
 * Textos compartidos por la pantalla del semestre y la de una asignatura
 * (plan 6.9 y 6.10). Se mantienen fuera de Compose para poder probarlos y para
 * que ambas pantallas hablen igual.
 */
internal fun textoDeClase(bloque: BloqueHorario): String {
    val partes = mutableListOf(nombreCorto(bloque.dia), "${horaDe(bloque.inicio)}–${horaDe(bloque.fin)}")
    val espacio = espacioDe(bloque)
    if (espacio.isNotEmpty()) partes += espacio
    return partes.joinToString(" · ")
}

/** Edificio y aula en una sola línea; vacío si la fuente no trae ninguno. */
internal fun espacioDe(bloque: BloqueHorario): String =
    listOfNotNull(bloque.edificio, bloque.aula)
        .map(String::trim)
        .filter(String::isNotEmpty)
        .joinToString(" · ")

internal fun nombreCorto(dia: DiaDeHorario?): String =
    when (dia) {
        DiaDeHorario.LUNES -> "Lun"
        DiaDeHorario.MARTES -> "Mar"
        DiaDeHorario.MIERCOLES -> "Mié"
        DiaDeHorario.JUEVES -> "Jue"
        DiaDeHorario.VIERNES -> "Vie"
        DiaDeHorario.SABADO -> "Sáb"
        null -> ""
    }

internal fun nombreDia(dia: DiaDeHorario?): String =
    when (dia) {
        DiaDeHorario.LUNES -> "Lunes"
        DiaDeHorario.MARTES -> "Martes"
        DiaDeHorario.MIERCOLES -> "Miércoles"
        DiaDeHorario.JUEVES -> "Jueves"
        DiaDeHorario.VIERNES -> "Viernes"
        DiaDeHorario.SABADO -> "Sábado"
        null -> "Sin día"
    }

internal fun horaDe(hora: Int?): String =
    hora
        ?.toString()
        ?.padStart(2, '0')
        ?.plus(":00")
        .orEmpty()

/** Fecha ISO local (`AAAA-MM-DDTHH:MM`) en formato breve: «20 oct · 23:59». */
internal fun fechaCorta(iso: String): String {
    if (iso.length < 16) return iso
    val dia = iso.substring(8, 10).trimStart('0').ifBlank { "0" }
    val mes = MESES.getOrNull(iso.substring(5, 7).toIntOrNull()?.minus(1) ?: -1).orEmpty()
    return "$dia $mes · ${iso.substring(11, 16)}"
}

internal fun etiquetaTipo(tipo: TipoDeTarea): String =
    when (tipo) {
        TipoDeTarea.TALLER -> "Taller"
        TipoDeTarea.QUIZ -> "Quiz"
        TipoDeTarea.PARCIAL -> "Parcial"
        TipoDeTarea.PROYECTO -> "Proyecto"
        TipoDeTarea.LECTURA -> "Lectura"
        TipoDeTarea.LABORATORIO -> "Laboratorio"
        TipoDeTarea.OTRO -> "Otro"
    }

internal fun etiquetaPrioridad(prioridad: PrioridadDeTarea): String =
    when (prioridad) {
        PrioridadDeTarea.BAJA -> "Prioridad baja"
        PrioridadDeTarea.MEDIA -> "Prioridad media"
        PrioridadDeTarea.ALTA -> "Prioridad alta"
    }

/** Indicador de la fila: «Con 1 compañero» o «Con N compañeros». */
internal fun textoDeCompaneros(cantidad: Int): String =
    if (cantidad == 1) "Con 1 compañero" else "Con $cantidad compañeros"

private val MESES =
    listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
