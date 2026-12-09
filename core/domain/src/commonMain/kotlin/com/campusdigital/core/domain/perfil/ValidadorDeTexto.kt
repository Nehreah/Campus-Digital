package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion

/**
 * Reglas comunes de los textos del perfil (plan 3.1).
 *
 * Un texto vacío o solo con espacios se considera opcional y no falla; la
 * obligatoriedad la decide [ValidadorDePerfil] para el nombre. Los controles
 * (saltos de línea, tabuladores, caracteres nulos) no se aceptan porque
 * romperían la tarjeta y el registro seguro.
 */
object ValidadorDeTexto {
    fun validar(
        valor: String,
        maximo: Int,
    ): ErrorDeOperacion? {
        if (valor.isBlank()) {
            return null
        }
        if (valor.length > maximo) {
            return ErrorDeOperacion(
                codigo = "texto_muy_largo",
                mensaje = "El texto no puede superar $maximo caracteres.",
            )
        }
        if (valor.any { it.isISOControl() }) {
            return ErrorDeOperacion(
                codigo = "texto_invalido",
                mensaje = "El texto contiene caracteres no permitidos.",
            )
        }
        return null
    }
}
