package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.IdMemoria
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotEquals

class ProgresoPrivadoTest {
    @Test fun `claves e invariantes del progreso`() {
        val clave = ClaveContenidoMemoria(IdMemoria("evento_uno"), TipoContenidoMemoria.ACONTECIMIENTO)
        assertNotEquals(clave, clave.copy(tipo = TipoContenidoMemoria.LECTURA))
        assertEquals(10L, ExploracionMemoria(clave, 0, 10).ultima)
        assertFails { ExploracionMemoria(clave, 10, 0) }
        assertFails { MarcadorMemoria(clave, -1) }
        assertFails { SelloMemoria(IdMemoria("sello"), 253402300800000L) }
        assertEquals(0, IntentoMemoria(IdMemoria("intento"), IdMemoria("reto"), 0, 0, 1).aciertos)
        assertFails { IntentoMemoria(IdMemoria("intento"), IdMemoria("reto"), 0, 2, 1) }
        assertFails { IdMemoria("a__b") }
    }
}
