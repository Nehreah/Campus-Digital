package com.campusdigital.tiempo

import com.campusdigital.core.domain.tiempo.Reloj
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.tiempo.MomentoLocal
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Reloj real de la app (plan 6.9).
 *
 * Usa siempre America/Bogota, igual que las fechas de las tareas, para que el
 * conteo de vencidas no dependa de la zona del teléfono.
 */
class RelojDelSistema(
    private val zona: ZoneId = ZONA,
) : Reloj {
    override fun ahora(): MomentoLocal {
        val instante = ZonedDateTime.now(zona)
        return MomentoLocal(
            fechaHora = instante.format(FORMATO),
            anio = instante.year,
            mes = requireNotNull(MesAcademico.desdeNumero(instante.monthValue)),
            indiceDia = instante.dayOfWeek.value - 1,
            hora = instante.hour,
            minuto = instante.minute,
        )
    }

    private companion object {
        val ZONA: ZoneId = ZoneId.of("America/Bogota")
        val FORMATO: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")
    }
}
