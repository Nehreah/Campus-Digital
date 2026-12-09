package com.campusdigital.core.security.preferencias

/**
 * Preferencias de privacidad que afectan a la protección de la app (plan 2.4).
 *
 * Parten apagadas: la app no bloquea ni impide capturas hasta que el usuario
 * lo pide explícitamente. Se guardan en DataStore, no en la base cifrada,
 * porque no contienen datos personales.
 */
data class PreferenciasDeSeguridad(
    val bloqueoBiometrico: Boolean = false,
    val capturasBloqueadas: Boolean = false,
)
