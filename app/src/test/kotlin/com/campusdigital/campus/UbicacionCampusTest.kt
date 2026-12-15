package com.campusdigital.campus

import com.campusdigital.feature.campus.*
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class UbicacionCampusTest {
    private val limites = ArchivoMapaCampus.Cabecera(-76.55, 3.35, -76.50, 3.40, 14, 20, 0, 1, 1)
    private val ahora = 100_000_000_000L
    private val base = PosicionCampusLocal(3.374, -76.531, 15f, ahora - 1_000_000_000L)
    private fun evaluar(p: PosicionCampusLocal) = evaluarPosicionCampus(p, ahora, limites)

    @Test fun lecturaRecienteEnCampus() = assertEquals(EvaluacionPosicionCampus.DENTRO, evaluar(base))
    @Test fun coordenadasInvalidas() {
        listOf(base.copy(latitud = Double.NaN), base.copy(longitud = -181.0), base.copy(precisionMetros = Float.NaN), base.copy(precisionMetros = 0f)).forEach {
            assertEquals(EvaluacionPosicionCampus.INVALIDA, evaluar(it))
        }
    }
    @Test fun tiempoMonotonico() {
        assertEquals(EvaluacionPosicionCampus.INVALIDA, evaluar(base.copy(instanteNanos = ahora + 1)))
        assertEquals(EvaluacionPosicionCampus.INVALIDA, evaluar(base.copy(instanteNanos = 0)))
        assertEquals(EvaluacionPosicionCampus.ANTIGUA, evaluar(base.copy(instanteNanos = ahora - 30_000_000_001L)))
        assertEquals(EvaluacionPosicionCampus.DENTRO, evaluar(base.copy(instanteNanos = ahora - 30_000_000_000L)))
    }
    @Test fun lecturaImprecisa() {
        assertEquals(EvaluacionPosicionCampus.IMPRECISA, evaluar(base.copy(precisionMetros = 151f)))
        assertEquals(EvaluacionPosicionCampus.DENTRO, evaluar(base.copy(precisionMetros = 150f)))
    }
    @Test fun coberturaLocal() {
        assertEquals(EvaluacionPosicionCampus.FUERA, evaluar(base.copy(latitud = 3.41)))
        assertEquals(EvaluacionPosicionCampus.FUERA, evaluar(base.copy(longitud = -76.56)))
        assertEquals(EvaluacionPosicionCampus.DENTRO, evaluar(base.copy(latitud = limites.sur, longitud = limites.oeste)))
    }
}
