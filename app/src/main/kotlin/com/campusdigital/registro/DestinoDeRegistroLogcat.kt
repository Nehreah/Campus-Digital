package com.campusdigital.registro

import android.util.Log
import com.campusdigital.core.common.registro.DestinoDeRegistro
import com.campusdigital.core.common.registro.NivelRegistro

/**
 * Entrega a Logcat los registros que [com.campusdigital.core.common.registro.RegistroSeguro]
 * ya saneó. Este módulo no decide qué es un dato personal: solo escribe lo que
 * recibe, que por construcción no lo es.
 */
class DestinoDeRegistroLogcat(
    private val etiqueta: String = "CampusDigital",
) : DestinoDeRegistro {
    override fun registrar(
        nivel: NivelRegistro,
        evento: String,
        campos: Map<String, String>,
    ) {
        val texto =
            buildString {
                append(evento)
                campos.forEach { (clave, valor) ->
                    append(" | ").append(clave).append('=').append(valor)
                }
            }
        when (nivel) {
            NivelRegistro.DEBUG -> Log.d(etiqueta, texto)
            NivelRegistro.INFO -> Log.i(etiqueta, texto)
            NivelRegistro.AVISO -> Log.w(etiqueta, texto)
            NivelRegistro.ERROR -> Log.e(etiqueta, texto)
        }
    }
}
