package com.campusdigital.feature.campus

/** Instantánea efímera. No se serializa, persiste ni transmite. */
data class PosicionCampusLocal(
    val latitud: Double,
    val longitud: Double,
    val precisionMetros: Float,
    val instanteNanos: Long,
)

enum class EvaluacionPosicionCampus { INVALIDA, ANTIGUA, IMPRECISA, FUERA, DENTRO }

fun evaluarPosicionCampus(
    posicion: PosicionCampusLocal,
    ahoraNanos: Long,
    limites: ArchivoMapaCampus.Cabecera,
): EvaluacionPosicionCampus {
    if (!posicion.latitud.isFinite() || posicion.latitud !in -90.0..90.0 ||
        !posicion.longitud.isFinite() || posicion.longitud !in -180.0..180.0 ||
        !posicion.precisionMetros.isFinite() || posicion.precisionMetros <= 0f ||
        posicion.instanteNanos <= 0L || ahoraNanos < posicion.instanteNanos
    ) return EvaluacionPosicionCampus.INVALIDA
    if (ahoraNanos - posicion.instanteNanos > 30_000_000_000L) return EvaluacionPosicionCampus.ANTIGUA
    // Umbral editorial para no dar una impresión falsa de precisión dentro del campus.
    if (posicion.precisionMetros > 150f) return EvaluacionPosicionCampus.IMPRECISA
    return if (posicion.latitud in limites.sur..limites.norte && posicion.longitud in limites.oeste..limites.este)
        EvaluacionPosicionCampus.DENTRO else EvaluacionPosicionCampus.FUERA
}
