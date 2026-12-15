package com.campusdigital.core.network.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import java.util.Base64

/**
 * Decodifica el archivo `.sig` en Base64 y exige longitud Ed25519 de 64 bytes (plan 8.10 y 9.1).
 */
object DecodificadorFirmaBase64 {
    private const val TAMANO_FIRMA_ED25519 = 64

    fun decodificar(textoBase64: String): Resultado<ByteArray> {
        val limpio = textoBase64.trim()
        if (limpio.isEmpty()) return fallo("firma_vacia", "El archivo de firma está vacío.")
        val bytes =
            try {
                Base64.getDecoder().decode(limpio)
            } catch (_: IllegalArgumentException) {
                return fallo("firma_base64_invalida", "La firma no tiene un formato Base64 válido.")
            }
        return if (bytes.size != TAMANO_FIRMA_ED25519) {
            fallo("firma_tamano_invalido", "La firma Ed25519 debe medir 64 bytes.")
        } else {
            Resultado.Exito(bytes)
        }
    }

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo = codigo, mensaje = mensaje))
}
