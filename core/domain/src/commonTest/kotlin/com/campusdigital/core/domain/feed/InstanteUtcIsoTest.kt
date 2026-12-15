package com.campusdigital.core.domain.feed

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class InstanteUtcIsoTest {
    @Test
    fun `convierte marcas ISO-8601 UTC y con desplazamiento horario`() {
        assertEquals(0L, InstanteUtcIso.aEpochSegundos("1970-01-01T00:00:00Z"))
        assertEquals(
            InstanteUtcIso.aEpochSegundos("2026-12-13T17:00:00Z"),
            InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00-05:00"),
        )
        assertNotNull(InstanteUtcIso.aEpochSegundos("2024-02-29T23:59:59Z"))
    }

    @Test
    fun `rechaza fechas invalidas o sin zona horaria`() {
        assertNull(InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00"))
        assertNull(InstanteUtcIso.aEpochSegundos("2025-02-29T12:00:00Z"))
        assertNull(InstanteUtcIso.aEpochSegundos("2026-13-01T00:00:00Z"))
        assertNull(InstanteUtcIso.aEpochSegundos("2026-12-13T25:00:00Z"))
        assertNull(InstanteUtcIso.aEpochSegundos("2026-12-13T12:00:00+25:00"))
    }
}
