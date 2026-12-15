package com.campusdigital.platform.notifications

import androidx.work.NetworkType
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgramadorDeFeedTest {
    @Test
    fun `acota el intervalo entre 6 y 12 horas y exige red y bateria suficiente`() {
        val muyCorto = ProgramadorDeFeed.construirSolicitud(1)
        assertEquals(TimeUnit.HOURS.toMillis(6), muyCorto.workSpec.intervalDuration)
        assertEquals(NetworkType.CONNECTED, muyCorto.workSpec.constraints.requiredNetworkType)
        assertTrue(muyCorto.workSpec.constraints.requiresBatteryNotLow())

        val muyLargo = ProgramadorDeFeed.construirSolicitud(24)
        assertEquals(TimeUnit.HOURS.toMillis(12), muyLargo.workSpec.intervalDuration)
    }
}
