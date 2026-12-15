package com.campusdigital.core.data.memoria

import kotlin.test.*

class DecodificadorMemoriaTest {
    private val vacio = """{"versionEsquema":1,"revisionContenido":1,"acontecimientos":[],"fuentes":[],"afirmaciones":[],"evidencias":[],"medios":[],"lugares":[],"conceptos":[],"vinculosConceptos":[],"vinculosLugares":[],"relaciones":[],"alias":[]}"""
    @Test fun valido() { assertEquals(1, DecodificadorMemoria.leer(vacio.encodeToByteArray()).revisionContenido) }
    @Test fun version() { assertFails { DecodificadorMemoria.leer(vacio.replace("\"versionEsquema\":1", "\"versionEsquema\":2").encodeToByteArray()) } }
    @Test fun extra() { assertFails { DecodificadorMemoria.leer(vacio.replace("{", "{\"borrador\":true,").encodeToByteArray()) } }
    @Test fun tipos() { assertFails { DecodificadorMemoria.leer(vacio.replace("\"revisionContenido\":1", "\"revisionContenido\":\"1\"").encodeToByteArray()) } }
    @Test fun familiasNoHabilitadas() { assertFails { DecodificadorMemoria.leer(vacio.replace("\"medios\":[]", "\"medios\":[{}]").encodeToByteArray()) } }
    @Test fun malformado() { assertFails { DecodificadorMemoria.leer(vacio.dropLast(1).encodeToByteArray()) } }
}
