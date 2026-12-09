package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion

/**
 * Valida enlaces del perfil (plan 3.1 y 8.2).
 *
 * Solo se admiten URLs `https://` con un dominio con punto; para GitHub y
 * YouTube se exige además el dominio esperado. No se usa `java.net.URI`
 * porque el dominio es multiplataforma y debe seguir siendo Kotlin puro.
 */
object ValidadorDeUrl {
    private const val LARGO_MAXIMO = 2048

    private const val ETIQUETA = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"

    private val urlHttps =
        Regex(
            "^https://($ETIQUETA(?:\\.$ETIQUETA)+)" +
                "(?::([0-9]{1,5}))?(?:[/?#][^\\s]*)?$",
            RegexOption.IGNORE_CASE,
        )

    fun validar(
        url: String,
        dominiosPermitidos: Set<String> = emptySet(),
    ): ErrorDeOperacion? {
        if (url.isBlank()) {
            return null
        }
        if (url.length > LARGO_MAXIMO || url.any { it.isISOControl() }) {
            return urlInvalida()
        }
        if (!url.startsWith("https://", ignoreCase = true)) {
            return soloHttps()
        }

        val coincidencia = urlHttps.matchEntire(url) ?: return urlInvalida()
        return validarPuerto(coincidencia.groupValues[2])
            ?: validarDominio(coincidencia.groupValues[1], dominiosPermitidos)
    }

    private fun validarPuerto(puerto: String): ErrorDeOperacion? {
        if (puerto.isEmpty()) {
            return null
        }
        val numero = puerto.toIntOrNull()
        return if (numero == null || numero !in 1..65535) urlInvalida() else null
    }

    private fun validarDominio(
        dominio: String,
        permitidos: Set<String>,
    ): ErrorDeOperacion? {
        if (permitidos.isEmpty()) {
            return null
        }
        return if (dominio.lowercase() in permitidos) null else dominioEsperado()
    }

    private fun urlInvalida() =
        ErrorDeOperacion(
            codigo = "url_invalida",
            mensaje = "Escribe un enlace válido.",
        )

    private fun soloHttps() =
        ErrorDeOperacion(
            codigo = "url_solo_https",
            mensaje = "El enlace debe empezar por https://.",
        )

    private fun dominioEsperado() =
        ErrorDeOperacion(
            codigo = "dominio_esperado",
            mensaje = "El enlace no pertenece al sitio esperado.",
        )
}
