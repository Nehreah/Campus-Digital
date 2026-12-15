package com.campusdigital.platform.notifications

/** Un aviso corresponde a una sola programación, no a un turno o identidad personal. */
data class RegistroAlarmaModeracion(val token: String, val vence: Long, val arranque: Int)
enum class DecisionAlarmaModeracion { IGNORAR, REPROGRAMAR, ENTREGAR }

fun decidirAlarmaModeracion(registro: RegistroAlarmaModeracion?, token: String?, ahora: Long, arranque: Int): DecisionAlarmaModeracion {
    if (registro == null || token != registro.token || arranque < 0 || registro.arranque != arranque || ahora < 0) return DecisionAlarmaModeracion.IGNORAR
    if (ahora < registro.vence) return if (registro.vence - ahora <= 3_600_000L) DecisionAlarmaModeracion.REPROGRAMAR else DecisionAlarmaModeracion.IGNORAR
    return if (ahora - registro.vence <= 300_000L) DecisionAlarmaModeracion.ENTREGAR else DecisionAlarmaModeracion.IGNORAR
}
