package com.campusdigital.tools.campus

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class InventarioLicenciasCampusTest {
    @Test
    fun `rechaza metadatos pendientes y enlaces inseguros`() {
        for (valor in listOf("", " ", "pendiente", "DESCONOCIDO", "sin licencia", "n/a", "a\nb")) {
            assertThrows<IllegalArgumentException> { InventarioLicenciasCampus.validarCampo("licencia", valor) }
        }
        for (url in listOf("javascript:alert(1)", "file:///tmp/a", "https:///foto", "https://u:p@example.org/a")) {
            assertThrows<IllegalArgumentException> { InventarioLicenciasCampus.validarUrl(url) }
        }
        assertEquals("https://example.org/foto", InventarioLicenciasCampus.validarUrl(" https://example.org/foto "))
        assertTrue(InventarioLicenciasCampus.aCsv(emptyList()).startsWith("codigo,archivo_original,"))
    }
}
