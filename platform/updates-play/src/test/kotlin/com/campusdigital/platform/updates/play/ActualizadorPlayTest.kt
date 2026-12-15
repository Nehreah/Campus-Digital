package com.campusdigital.platform.updates.play

import com.campusdigital.core.domain.actualizaciones.EstadoActualizacion
import com.campusdigital.core.domain.actualizaciones.RecordatorioActualizacion
import com.campusdigital.core.domain.actualizaciones.ReglaRecordatorioActualizacion
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ActualizadorPlayTest {
    private val ahoraMs = 1_770_000_000_000L

    @Test
    fun `mapea actualizacion flexible y respeta recordar mas tarde`() {
        val resumen =
            ResumenActualizacionPlay(
                disponible = true,
                flexiblePermitido = true,
                inmediatoPermitido = false,
                versionCodigoDisponible = 5,
                descargando = false,
                descargada = false,
            )

        val disponible = EvaluadorEstadoPlay.mapear(resumen, RecordatorioActualizacion(), ahoraMs)
        assertTrue(disponible is EstadoActualizacion.Disponible)

        val pospuesto = ReglaRecordatorioActualizacion.posponer(versionCodigo = 5, ahoraEpochMs = ahoraMs)
        assertEquals(EstadoActualizacion.AlDia, EvaluadorEstadoPlay.mapear(resumen, pospuesto, ahoraMs + 60_000L))
    }

    @Test
    fun `expone estado descargada cuando lista para reiniciar e instalar`() {
        val descargada =
            ResumenActualizacionPlay(
                disponible = true,
                flexiblePermitido = true,
                inmediatoPermitido = false,
                versionCodigoDisponible = 6,
                descargando = false,
                descargada = true,
            )

        val estado = EvaluadorEstadoPlay.mapear(descargada, RecordatorioActualizacion(), ahoraMs)
        assertTrue(estado is EstadoActualizacion.Disponible)
        val disp = estado as EstadoActualizacion.Disponible
        assertTrue(disp.listaParaInstalar)
    }
}
