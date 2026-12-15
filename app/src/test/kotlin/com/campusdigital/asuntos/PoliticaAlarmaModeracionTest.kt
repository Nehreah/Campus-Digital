package com.campusdigital.asuntos

import com.campusdigital.platform.notifications.DecisionAlarmaModeracion.*
import com.campusdigital.platform.notifications.RegistroAlarmaModeracion
import com.campusdigital.platform.notifications.decidirAlarmaModeracion
import org.junit.Assert.assertEquals
import org.junit.Test

class PoliticaAlarmaModeracionTest {
    private val r = RegistroAlarmaModeracion("actual", 100_000, 7)
    @Test fun avisoTempranoSeReprograma() { assertEquals(REPROGRAMAR, decidirAlarmaModeracion(r, "actual", 99_999, 7)) }
    @Test fun vencimientoExacto() { assertEquals(ENTREGAR, decidirAlarmaModeracion(r, "actual", 100_000, 7)) }
    @Test fun tokenAnteriorNoSuena() { assertEquals(IGNORAR, decidirAlarmaModeracion(r, "anterior", 100_000, 7)) }
    @Test fun cancelacionOConsumo() { assertEquals(IGNORAR, decidirAlarmaModeracion(null, "actual", 100_000, 7)) }
    @Test fun reinicioInvalidaAlarma() { assertEquals(IGNORAR, decidirAlarmaModeracion(r, "actual", 100_000, 8)) }
    @Test fun avisoTardioSeDescarta() { assertEquals(IGNORAR, decidirAlarmaModeracion(r, "actual", 400_001, 7)) }
    @Test fun arranqueDesconocidoSeDescarta() { assertEquals(IGNORAR, decidirAlarmaModeracion(r, "actual", 100_000, -1)) }
}
