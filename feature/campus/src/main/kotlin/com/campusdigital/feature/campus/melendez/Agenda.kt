package com.campusdigital.feature.campus.melendez

import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.feature.campus.esProyectadoOPendiente
import com.campusdigital.feature.campus.resolverEdificioCampus
import java.time.LocalDateTime
import java.time.YearMonth

internal fun identificar(texto: String?, catalogo: List<EdificioCampus>): String? {
    val valor = texto?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val clave = codigo(valor) ?: valor
    val edificio = resolverEdificioCampus(catalogo, clave)
    if (edificio != null) return edificio.takeUnless { it.esProyectadoOPendiente() }?.codigo
    return codigo(valor)?.takeIf { catalogo.isEmpty() }
}

internal data class Sesion(
    val nombre: String,
    val edificio: String?,
    val inicio: LocalDateTime,
    val enCurso: Boolean,
    val fin: LocalDateTime,
    val aula: String?,
    val grupo: String,
    val referencia: String?,
)

internal fun agenda(
    bloques: List<BloqueHorario>,
    catalogo: List<EdificioCampus>,
    ahora: LocalDateTime,
): List<Sesion> = bloques.mapNotNull { bloque ->
    val dia = bloque.dia ?: return@mapNotNull null
    val inicio = bloque.inicio ?: return@mapNotNull null
    val fin = bloque.fin ?: return@mapNotNull null
    if (inicio !in 0..23 || fin !in (inicio + 1)..24) return@mapNotNull null
    val fecha = ahora.toLocalDate().plusDays(((dia.ordinal + 1 - ahora.dayOfWeek.value + 7) % 7).toLong())
    val fechaClase = if (!fecha.atStartOfDay().plusHours(fin.toLong()).isAfter(ahora)) fecha.plusWeeks(1) else fecha
    val p = bloque.periodo
    val periodo = YearMonth.of(p.anioInicio, p.mesInicio.numero)..YearMonth.of(p.anioFin, p.mesFin.numero)
    if (YearMonth.from(fechaClase) !in periodo) return@mapNotNull null
    val hora = fechaClase.atTime(inicio, 0)
    val lugar = bloque.edificio?.takeIf { it.isNotBlank() }
        ?: bloque.aula?.takeIf { codigo(it) != null }
    Sesion(bloque.asignatura, identificar(lugar, catalogo), hora, !hora.isAfter(ahora),
        fechaClase.atStartOfDay().plusHours(fin.toLong()), bloque.aula, bloque.grupo, lugar)
}.distinct().sortedBy { it.inicio }


private val horaClase = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
private val fechaClase = java.time.format.DateTimeFormatter.ofPattern("EEE dd/MM", java.util.Locale("es","CO"))

internal fun Sesion.detalle(): String = listOfNotNull(
    "${inicio.format(fechaClase)} · ${inicio.format(horaClase)}–${fin.format(horaClase)}",
    edificio ?: referencia ?: "Edificio por confirmar",
    aula?.takeIf { it.isNotBlank() && it != referencia }?.let { "Aula $it" },
    grupo.takeIf { it.isNotBlank() }?.let { "Gr. $it" },
).joinToString(" · ")
