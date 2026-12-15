package com.campusdigital.core.data.feed

import com.campusdigital.core.security.firma.VerificadorDeFirma
import com.campusdigital.core.security.firma.VerificadorEd25519

/**
 * Conjunto de claves públicas confiables del feed (principal y respaldo, plan 7.2 y 9.4).
 *
 * Permite rotar la clave sin dejar sin servicio a versiones anteriores ni
 * aceptar firmas ajenas. La verificación ocurre sobre los bytes exactos antes
 * de analizar el JSON.
 */
class ClavesPublicasFeed(
    private val verificadoresPorKid: Map<String, VerificadorDeFirma>,
) {
    init {
        require(verificadoresPorKid.isNotEmpty()) { "Debe haber al menos una clave pública para el feed." }
    }

    /** Devuelve el `kid` cuya clave verifica la firma sobre [bytes], o `null`. */
    fun verificarSobreBytes(
        bytes: ByteArray,
        firmaCruda: ByteArray,
    ): String? =
        verificadoresPorKid.entries
            .firstOrNull { (_, verificador) -> verificador.verificar(bytes, firmaCruda) }
            ?.key

    companion object {
        fun desdeClavesCrudas(clavesPorKid: Map<String, ByteArray>): ClavesPublicasFeed =
            ClavesPublicasFeed(clavesPorKid.mapValues { (_, clave) -> VerificadorEd25519(clave) })
    }
}
