package com.campusdigital.platform.bluetooth

import com.campusdigital.core.domain.compartir.MTU_MAXIMO_UTILES_BLE
import com.campusdigital.core.domain.compartir.MTU_MINIMO_BLE

/**
 * Normaliza y ordena los dispositivos encontrados durante el escaneo BLE (plan 8.4).
 *
 * Mantiene una única entrada por dirección MAC, sustituye nombres vacíos por
 * una etiqueta segura y prioriza la señal más fuerte.
 */
internal class FiltroDescubrimientoBle(
    private val limite: Int = MAXIMO_DISPOSITIVOS,
) {
    private val dispositivos = linkedMapOf<String, DispositivoBleEncontrado>()

    fun registrar(
        direccion: String,
        nombreCrudo: String?,
        rssi: Int,
    ): List<DispositivoBleEncontrado> {
        val nombre = nombreCrudo?.trim().orEmpty().ifBlank { NOMBRE_POR_DEFECTO }
        dispositivos[direccion] = DispositivoBleEncontrado(direccion, nombre, rssi)
        return dispositivos.values
            .sortedByDescending { it.rssi }
            .take(limite)
    }

    fun limpiar() {
        dispositivos.clear()
    }

    companion object {
        private const val MAXIMO_DISPOSITIVOS = 20
        private const val NOMBRE_POR_DEFECTO = "Teléfono CampusDigital"

        /** Ajusta cualquier MTU reportado por Android al rango seguro del protocolo. */
        fun ajustarMtu(mtuReportado: Int?): Int =
            (mtuReportado ?: MTU_MINIMO_BLE).coerceIn(MTU_MINIMO_BLE, MTU_MAXIMO_UTILES_BLE)
    }
}
