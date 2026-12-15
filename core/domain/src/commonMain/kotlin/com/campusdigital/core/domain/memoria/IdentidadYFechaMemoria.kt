package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*

/** Clave para ordenar, no fecha inventada. Ausencia de mes/día = 0, nunca se muestra como fecha. */
fun FechaParcial.claveOrden(): Int = anio * 10000 + (mes ?: 0) * 100 + (dia ?: 0)

/** Comprueba que el fin no sea inequívocamente anterior al inicio. */
fun FechaHistorica.intervaloValido(): Boolean {
    val i = inicio ?: return fin == null
    val f = fin ?: return true
    // Cota superior de una fecha imprecisa; 31 aquí es centinela de comparación, no un día real.
    val maxFin = f.anio * 10000 + (f.mes ?: 12) * 100 + (f.dia ?: 31)
    return i.claveOrden() <= maxFin
}

val ordenCronologicoMemoria: Comparator<AcontecimientoMemoria> =
    compareBy<AcontecimientoMemoria> { it.fecha.inicio?.claveOrden() ?: Int.MAX_VALUE }
        .thenBy { it.id.valor }

/** Requiere catálogo validado. Los IDs retirados siguen siendo resolubles. */
fun CatalogoMemoria.resolverAcontecimiento(idOriginal: String): IdMemoria? {
    val directos = acontecimientos.filter { it.id.valor == idOriginal }
    val aliases = alias.filter { it.original == idOriginal }
    if (directos.size == 1 && aliases.isEmpty()) return directos.single().id
    if (directos.isNotEmpty() || aliases.size != 1) return null
    val destino = aliases.single().destino
    return destino.takeIf { acontecimientos.count { e -> e.id == destino } == 1 }
}
