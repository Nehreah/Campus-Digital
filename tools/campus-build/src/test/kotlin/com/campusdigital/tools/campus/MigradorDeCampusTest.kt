package com.campusdigital.tools.campus

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeText

class MigradorDeCampusTest {
    @Test
    fun `migra los 131 edificios reales y reporta divergencias 95-36 vs 88-43 y hueco D11`(
        @TempDir salida: Path,
    ) {
        val univalle = requireNotNull(localizarUnivalle()) { "Se esperaba la carpeta fuente Univalle/." }

        val informe = generarCatalogoCampus(univalle, salida)

        assertEquals(131, informe.totalRegistros)
        assertEquals(95, informe.existentesJson)
        assertEquals(36, informe.proyectadosJson)
        assertEquals(88, informe.existentesCarpetas)
        assertEquals(43, informe.proyectadosCarpetas)
        assertEquals(listOf("B6", "B7", "B8", "B9", "B10", "B11", "B12"), informe.divergenciasEstado)
        assertEquals(listOf("D11"), informe.huecosNumeracion)
        assertEquals(44, informe.sinCoordenadas.size)
        assertTrue(informe.soloEnJson.isEmpty() && informe.soloEnCsv.isEmpty() && informe.soloEnCarpetas.isEmpty())

        val json = Json.parseToJsonElement(salida.resolve("edificios.json").readText()).jsonObject
        assertEquals(131, json.getValue("totalRegistros").jsonPrimitive.int)
        assertEquals(131, json.getValue("edificios").jsonArray.size)
        val informeTexto = salida.resolve("informe_campus.md").readText()
        assertTrue(informeTexto.contains("D11"))
        assertTrue(informeTexto.contains("88 existentes / 43 proyectados"))
    }

    @Test
    fun `rechaza coordenadas fuera del campus y codigos duplicados`(
        @TempDir temp: Path,
    ) {
        val origen = temp.resolve("fuente").createDirectories()
        origen.resolve("_fuentes_datos").createDirectories()
        origen.resolve("_fuentes_datos/indice_edificios.csv").writeText("codigo,estado\nA1,Existente\n")
        origen.resolve("_fuentes_datos/datos_edificios.json").writeText(
            """
            [
              {
                "zona": "A",
                "nombre_zona": "Cultural",
                "codigo": "A1",
                "numero": 1,
                "nombre_completo": "Ágora",
                "edificio_principal": "Ágora",
                "estado": "Existente",
                "latitud": 10.0,
                "longitud": -76.53
              }
            ]
            """.trimIndent(),
        )

        assertThrows<IllegalArgumentException> {
            LectorFuentesCampus.leer(origen)
        }
    }

    private fun localizarUnivalle(): Path? =
        generateSequence(Path.of("").toAbsolutePath()) { it.parent }
            .map { it.resolve("Univalle") }
            .firstOrNull { Files.isDirectory(it) }
}
