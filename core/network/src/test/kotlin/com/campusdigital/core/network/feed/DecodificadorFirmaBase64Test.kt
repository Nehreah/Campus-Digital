package com.campusdigital.core.network.feed

import com.campusdigital.core.common.resultado.Resultado
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DecodificadorFirmaBase64Test {
    @Test
    fun `decodifica una firma Ed25519 valida de 64 bytes`() {
        val original = ByteArray(64) { indice -> (indice + 1).toByte() }
        val base64 = Base64.getEncoder().encodeToString(original)

        val resultado = DecodificadorFirmaBase64.decodificar("  $base64 \n")

        val decodificada = assertIs<Resultado.Exito<ByteArray>>(resultado).valor
        assertContentEquals(original, decodificada)
    }

    @Test
    fun `rechaza firma vacia, base64 invalido o longitud incorrecta`() {
        assertEquals(
            "firma_vacia",
            assertIs<Resultado.Fallo>(DecodificadorFirmaBase64.decodificar("   ")).error.codigo,
        )
        assertEquals(
            "firma_base64_invalida",
            assertIs<Resultado.Fallo>(DecodificadorFirmaBase64.decodificar("no*es*base64")).error.codigo,
        )
        val corta = Base64.getEncoder().encodeToString(ByteArray(63))
        assertEquals(
            "firma_tamano_invalido",
            assertIs<Resultado.Fallo>(DecodificadorFirmaBase64.decodificar(corta)).error.codigo,
        )
    }
}
