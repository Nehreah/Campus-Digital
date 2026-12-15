package com.campusdigital.feature.asuntos

/** Puerto de avisos suministrado por app; la feature no depende de AlarmManager. */
interface AvisosModeracion {
    fun programar(vence: Long): String
    fun cancelar()
    fun vencer(vence: Long)
    fun vigente(vence: Long): Boolean
    fun estado(): String
    fun solicitarNotificaciones()
    fun configurarExactitud()
}
