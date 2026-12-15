package com.campusdigital.tools.campus

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText

class CorreccionesCatalogoCampusTest {
    @Test
    fun `aplica correcciones sin perder estados originales`(@TempDir origen: Path) {
        preparar(origen)
        val archivo = origen.resolve("_fuentes_datos/correcciones_catalogo.json")
        archivo.writeText(
            """{"schema":1,"correcciones":{"A1":{"descripcion":"Revisada","nombrePropio":null,"ubicacion":null,"categorias":["salud"]}}}""",
        )
        val e = LectorFuentesCampus.leer(origen).edificios.single()
        assertEquals("Revisada", e.descripcion)
        assertEquals("A1", e.codigo)
        assertEquals("Existente", e.estado.clave)
        assertEquals("Proyectado", e.estadoSegunCarpetas.clave)
        assertNull(e.ubicacion)
        assertNull(e.nombrePropio)
        assertEquals(listOf("salud"), e.categorias.map { it.clave })
    }

    @Test
    fun `rechaza cambios de identidad estados y coordenadas invalidas`(@TempDir origen: Path) {
        preparar(origen)
        val archivo = origen.resolve("_fuentes_datos/correcciones_catalogo.json")
        val invalidos =
            listOf(
                """{"estado":"Existente"}""",
                """{"codigo":"A2"}""",
                """{"categorias":["inventada"]}""",
                """{"ubicacion":{"latitud":10,"longitud":-76.53,"precision":"","metodo":""}}""",
                """{"fuentes":["javascript:alert(1)"]}""",
                """{"descripcion":null}""",
            )
        invalidos.forEach { parche ->
            archivo.writeText("""{"schema":1,"correcciones":{"A1":$parche}}""")
            assertThrows<IllegalArgumentException> { LectorFuentesCampus.leer(origen) }
        }
        archivo.writeText("""{"schema":1,"correcciones":{"A2":{"descripcion":"Nueva"}}}""")
        assertThrows<IllegalArgumentException> { LectorFuentesCampus.leer(origen) }
    }

    private fun preparar(origen: Path) {
        val datos = origen.resolve("_fuentes_datos").createDirectories()
        datos.resolve("indice_edificios.csv").writeText("codigo,estado\nA1,Existente\n")
        datos.resolve("datos_edificios.json").writeText(
            """
            [{"codigo":"A1","zona":"A","nombre_zona":"Cultural","numero":1,
              "nombre_completo":"Ágora","edificio_principal":"Ágora","nombre_propio":"Ágora",
              "estado":"Existente","latitud":3.38,"longitud":-76.53}]
            """.trimIndent(),
        )
        origen.resolve("A1 - Ágora [PROYECTADO]").createDirectories().resolve("info.txt").writeText("#Descripción\nOriginal\n")
    }
}
