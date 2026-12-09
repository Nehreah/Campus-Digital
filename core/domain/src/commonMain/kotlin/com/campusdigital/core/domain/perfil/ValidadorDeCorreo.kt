package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion

/**
 * Valida el correo del perfil (plan 3.1 y 8.2).
 *
 * El campo es opcional: vacío o solo con espacios se acepta. Se exige una
 * única arroba, un dominio con al menos un punto y nada de espacios. No se
 * intenta comprobar que el buzón exista: eso solo lo sabe el servidor.
 */
object ValidadorDeCorreo {
    private const val LARGO_MAXIMO = 254
    private const val LARGO_MAXIMO_LOCAL = 64

    private val localPermitido =
        Regex("^[A-Za-z0-9!#$%&'*+/=?^_`{|}~.-]+$")
    private val dominioPermitido =
        Regex("^(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\\.)+[A-Za-z]{2,63}$")

    fun validar(correo: String): ErrorDeOperacion? {
        if (correo.isBlank()) {
            return null
        }
        if (correo.length > LARGO_MAXIMO || correo.count { it == '@' } != 1) {
            return correoInvalido()
        }
        if (correo.any { it.isISOControl() || it.isWhitespace() }) {
            return correoInvalido()
        }

        val (local, dominio) = correo.split('@')
        val localValido =
            local.length in 1..LARGO_MAXIMO_LOCAL &&
                localPermitido.matches(local) &&
                !local.startsWith('.') &&
                !local.endsWith('.') &&
                !local.contains("..")
        if (!localValido || !dominioPermitido.matches(dominio)) {
            return correoInvalido()
        }
        return null
    }

    private fun correoInvalido() =
        ErrorDeOperacion(
            codigo = "correo_invalido",
            mensaje = "Escribe un correo válido.",
        )
}
