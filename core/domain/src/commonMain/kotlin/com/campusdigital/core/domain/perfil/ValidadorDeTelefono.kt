package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion

/**
 * Valida el teléfono en formato internacional (plan 3.1 y 8.2).
 *
 * Acepta un `+` opcional y entre 7 y 15 dígitos, que es el rango de E.164.
 * Los espacios, guiones, puntos y paréntesis se ignoran para que el usuario
 * pueda pegar el número como lo escribe normalmente; las letras y los signos
 * raros se rechazan.
 */
object ValidadorDeTelefono {
    private const val DIGITOS_MINIMOS = 7
    private const val DIGITOS_MAXIMOS = 15
    private const val LARGO_MAXIMO = 24

    fun validar(telefono: String): ErrorDeOperacion? {
        if (telefono.isBlank()) {
            return null
        }
        if (telefono.length > LARGO_MAXIMO || telefono.any { it.isISOControl() }) {
            return telefonoInvalido()
        }

        val normalizado = telefono.filterNot { it in " -()." }
        val patron = Regex("^\\+?[0-9]+$")
        if (!patron.matches(normalizado)) {
            return telefonoInvalido()
        }

        val digitos = normalizado.removePrefix("+")
        if (digitos.length !in DIGITOS_MINIMOS..DIGITOS_MAXIMOS) {
            return telefonoInvalido()
        }
        return null
    }

    private fun telefonoInvalido() =
        ErrorDeOperacion(
            codigo = "telefono_invalido",
            mensaje = "Escribe un teléfono de 7 a 15 dígitos.",
        )
}
