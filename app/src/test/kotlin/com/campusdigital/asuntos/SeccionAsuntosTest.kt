package com.campusdigital.asuntos

import com.campusdigital.feature.asuntos.SeccionAsuntos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SeccionAsuntosTest {
    @Test
    fun portadaTieneCuatroOpciones() {
        assertEquals(
            listOf(SeccionAsuntos.DENUNCIAS, SeccionAsuntos.CONSEJERIA, SeccionAsuntos.AUTOSUFICIENCIA, SeccionAsuntos.OBJETOS),
            SeccionAsuntos.INICIO.hijos,
        )
        assertNull(SeccionAsuntos.INICIO.padre)
    }

    @Test
    fun autosuficienciaTieneCuatroSecciones() {
        assertEquals(
            listOf(
                SeccionAsuntos.ASAMBLEA,
                SeccionAsuntos.CONSEJOS,
                SeccionAsuntos.REPRESENTANTES,
                SeccionAsuntos.ORGANIZACIONES,
            ),
            SeccionAsuntos.AUTOSUFICIENCIA.hijos,
        )
    }

    @Test
    fun serviciosNoOperativosCarecenDeSubpantallas() {
        for (seccion in listOf(SeccionAsuntos.DENUNCIAS, SeccionAsuntos.CONSEJERIA)) {
            assertTrue(seccion.enConstruccion)
            assertTrue(seccion.hijos.isEmpty())
        }
        assertFalse(SeccionAsuntos.AUTOSUFICIENCIA.enConstruccion)
    }

    @Test
    fun identificadoresUnicosYRestaurables() {
        assertEquals(SeccionAsuntos.entries.size, SeccionAsuntos.entries.map { it.id }.toSet().size)
        for (seccion in SeccionAsuntos.entries) assertEquals(seccion, SeccionAsuntos.desdeId(seccion.id))
        assertEquals(SeccionAsuntos.INICIO, SeccionAsuntos.desdeId("desconocida"))
        assertEquals(SeccionAsuntos.INICIO, SeccionAsuntos.desdeId(null))
    }

    @Test
    fun regresoConsistenteDesdeCadaSubseccion() {
        for (seccion in SeccionAsuntos.entries.filter { it != SeccionAsuntos.INICIO }) {
            val padre = checkNotNull(seccion.padre)
            assertTrue(seccion in padre.hijos)
            assertTrue(padre == SeccionAsuntos.INICIO || padre.padre == SeccionAsuntos.INICIO)
        }
    }
}
