package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.Resultado
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FragmentacionBleTest {
    @Test
    fun `fragmenta y reensambla con el MTU minimo de BLE`() {
        val carga = ByteArray(105) { indice -> (indice * 7).toByte() }
        val fragmentacion = FragmentadorBle.fragmentar(TipoDeMensajeBle.TARJETA_CIFRADA, carga, MTU_MINIMO_BLE)
        val fragmentos = assertIs<Resultado.Exito<List<ByteArray>>>(fragmentacion).valor

        assertTrue(fragmentos.size > 1)
        assertTrue(fragmentos.all { it.size <= MTU_MINIMO_BLE - CABECERA_ATT_BLE })

        val reensamblador = ReensambladorBle()
        var completado: MensajeReensamblado? = null
        fragmentos.forEachIndexed { indice, paquete ->
            val paso = assertIs<Resultado.Exito<MensajeReensamblado?>>(reensamblador.recibirFragmento(paquete))
            if (indice < fragmentos.lastIndex) {
                assertNull(paso.valor)
            } else {
                completado = paso.valor
            }
        }

        val mensaje = completado ?: error("Debía completarse en el último fragmento")
        assertEquals(TipoDeMensajeBle.TARJETA_CIFRADA, mensaje.tipo)
        assertContentEquals(carga, mensaje.carga)
    }

    @Test
    fun `reensambla fragmentos aunque lleguen fuera de orden`() {
        val carga = ByteArray(90) { it.toByte() }
        val fragmentos =
            (FragmentadorBle.fragmentar(TipoDeMensajeBle.SALUDO_EMISOR, carga, MTU_MINIMO_BLE) as Resultado.Exito)
                .valor

        val reensamblador = ReensambladorBle()
        fragmentos.reversed().dropLast(1).forEach { paquete ->
            val paso = assertIs<Resultado.Exito<MensajeReensamblado?>>(reensamblador.recibirFragmento(paquete))
            assertNull(paso.valor)
        }
        val ultimo =
            assertIs<Resultado.Exito<MensajeReensamblado?>>(reensamblador.recibirFragmento(fragmentos.first()))
        assertContentEquals(carga, ultimo.valor?.carga)
    }

    @Test
    fun `rechaza MTU menor al minimo y cargas vacias o excesivas`() {
        assertIs<Resultado.Fallo>(FragmentadorBle.fragmentar(TipoDeMensajeBle.SALUDO_EMISOR, byteArrayOf(1), 22))
        assertIs<Resultado.Fallo>(
            FragmentadorBle.fragmentar(TipoDeMensajeBle.SALUDO_EMISOR, ByteArray(0), MTU_MINIMO_BLE),
        )
        assertIs<Resultado.Fallo>(
            FragmentadorBle.fragmentar(
                TipoDeMensajeBle.TARJETA_CIFRADA,
                ByteArray(TAMANO_MAXIMO_CARGA_BLE + 1),
                MTU_MAXIMO_UTILES_BLE,
            ),
        )
    }

    @Test
    fun `rechaza version distinta, duplicados e inconsistencias`() {
        val fragmentos =
            (
                FragmentadorBle.fragmentar(
                    TipoDeMensajeBle.TARJETA_CIFRADA,
                    ByteArray(40) { 3 },
                    MTU_MINIMO_BLE,
                ) as Resultado.Exito
            ).valor

        val conOtraVersion = fragmentos.first().copyOf().apply { this[0] = 99 }
        assertIs<Resultado.Fallo>(ReensambladorBle().recibirFragmento(conOtraVersion))

        val reensamblador = ReensambladorBle()
        assertIs<Resultado.Exito<MensajeReensamblado?>>(reensamblador.recibirFragmento(fragmentos[0]))
        assertIs<Resultado.Fallo>(reensamblador.recibirFragmento(fragmentos[0]))

        val otroTipo = fragmentos[1].copyOf().apply { this[1] = TipoDeMensajeBle.SALUDO_EMISOR.codigo }
        assertIs<Resultado.Fallo>(reensamblador.recibirFragmento(otroTipo))
    }
}
