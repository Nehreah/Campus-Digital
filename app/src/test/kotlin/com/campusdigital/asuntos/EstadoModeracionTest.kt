package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.EstadoModeracion
import com.campusdigital.feature.asuntos.formatoModeracion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EstadoModeracionTest {
    @Test fun relojMonotonicoSinDeriva() {
        val e = EstadoModeracion().iniciar(1000)
        assertEquals(170_001L, e.restante(10_999))
        assertEquals(1L, e.restante(180_999))
        assertEquals(0L, e.restante(190_000))
        assertFalse(e.actualizar(190_000).corriendo(190_000))
    }

    @Test fun pausaYReanudacion() {
        val e = EstadoModeracion().iniciar(1000).pausar(11_000)
        assertEquals(170_000L, e.restante(999_000))
        val reanudado = e.iniciar(999_000)
        assertEquals(169_000L, reanudado.restante(1_000_000))
        assertEquals(reanudado, reanudado.iniciar(1_000_000))
    }

    @Test fun extensionActivaPausadaYAgotada() {
        val e = EstadoModeracion().iniciar(0).extender(10_000)
        assertEquals(200_000L, e.restante(10_000))
        assertEquals(230_000L, e.pausar(10_000).extender(20_000).restante(90_000))
        val agotado = e.extender(999_000)
        assertEquals(30_000L, agotado.restante(999_000))
        assertFalse(agotado.corriendo(999_000))
    }

    @Test fun perfilesYReinicio() {
        val e = EstadoModeracion().elegirPerfil(2, 0).agregar().iniciar(10)
        assertEquals(e, e.elegirPerfil(5, 20))
        assertEquals(e, e.elegirPerfil(99, 20))
        assertEquals(120_000L, e.reiniciar().restante(100))
        assertEquals(listOf(2), e.reiniciar().cola)
    }

    @Test fun colaFifoSinAvanceAutomatico() {
        val e = EstadoModeracion().agregar().agregar().agregar().quitar(3).iniciar(0).actualizar(180_000)
        assertEquals(1, e.turno)
        assertEquals(listOf(2, 4), e.cola)
        val siguiente = e.siguiente()
        assertEquals(2, siguiente.turno)
        assertEquals(listOf(4), siguiente.cola)
        assertEquals(180_000L, siguiente.restante(999_000))
        assertEquals(4, siguiente.siguiente().turno)
        assertEquals(siguiente.siguiente(), siguiente.siguiente().siguiente())
    }

    @Test fun limitesYFormato() {
        var e = EstadoModeracion()
        repeat(150) { e = e.extender(0).agregar() }
        assertEquals(EstadoModeracion.MAX_MS, e.restante(0))
        assertEquals(100, e.cola.size)
        assertTrue(e.cola.distinct().size == 100)
        assertEquals("60:00", formatoModeracion(e.restante(0)))
        assertEquals("00:01", formatoModeracion(1))
        assertEquals("00:00", formatoModeracion(0))
    }
}
