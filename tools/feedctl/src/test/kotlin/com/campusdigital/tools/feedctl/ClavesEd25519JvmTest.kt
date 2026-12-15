package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import java.util.HexFormat
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Comprueba compatibilidad RFC 8032 con el verificador Tink de la app (plan 9.2).
 */
class ClavesEd25519JvmTest {
    @Test
    fun `reproduce y verifica el vector oficial RFC 8032 seccion 7_1`() {
        val privada =
            HexFormat.of().parseHex(
                "9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60",
            )
        val publicaEsperada =
            HexFormat.of().parseHex(
                "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            )
        val firmaEsperada =
            HexFormat.of().parseHex(
                "e5564300c360ac729086e2cc806e828a84877f1eb8e5d974d873e06522490155" +
                    "5fb8821590a33bacc61e39701cf9b46bd25bf5f0595bbe24655141438e7a100b",
            )

        val firma = assertIs<Resultado.Exito<ByteArray>>(ClavesEd25519Jvm.firmar(ByteArray(0), privada)).valor
        assertContentEquals(firmaEsperada, firma)
        assertTrue(ClavesEd25519Jvm.verificar(ByteArray(0), firma, publicaEsperada))
    }

    @Test
    fun `genera par, firma y detecta alteracion del mensaje`() {
        val par = ClavesEd25519Jvm.generarPar()
        val mensaje = "{\"version\":1}".encodeToByteArray()

        val firma = assertIs<Resultado.Exito<ByteArray>>(ClavesEd25519Jvm.firmar(mensaje, par.privadaCruda)).valor
        assertTrue(ClavesEd25519Jvm.verificar(mensaje, firma, par.publicaCruda))
        assertFalse(ClavesEd25519Jvm.verificar("{\"version\":2}".encodeToByteArray(), firma, par.publicaCruda))
    }
}
