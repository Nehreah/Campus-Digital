package com.campusdigital.platform.bluetooth

import com.campusdigital.core.domain.compartir.MTU_MAXIMO_UTILES_BLE
import com.campusdigital.core.domain.compartir.MTU_MINIMO_BLE
import kotlin.test.Test
import kotlin.test.assertEquals

class FiltroDescubrimientoBleTest {
    @Test
    fun `deduplica por direccion, ordena por RSSI y asigna nombre por defecto`() {
        val filtro = FiltroDescubrimientoBle(limite = 2)
        filtro.registrar("AA:01", "   ", -75)
        filtro.registrar("AA:02", "Moto G", -50)
        val lista = filtro.registrar("AA:01", null, -40)

        assertEquals(2, lista.size)
        assertEquals("AA:01", lista[0].direccion)
        assertEquals("Teléfono CampusDigital", lista[0].nombreVisible)
        assertEquals(-40, lista[0].rssi)
        assertEquals("AA:02", lista[1].direccion)
    }

    @Test
    fun `ajusta el MTU al rango valido del protocolo`() {
        assertEquals(MTU_MINIMO_BLE, FiltroDescubrimientoBle.ajustarMtu(null))
        assertEquals(MTU_MINIMO_BLE, FiltroDescubrimientoBle.ajustarMtu(12))
        assertEquals(185, FiltroDescubrimientoBle.ajustarMtu(185))
        assertEquals(MTU_MAXIMO_UTILES_BLE, FiltroDescubrimientoBle.ajustarMtu(1024))
    }
}
