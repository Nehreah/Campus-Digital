package com.campusdigital.tools.horario

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.exists
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class GenerarHorarioTest {
    @Test
    fun `el paquete ordena los bloques y publica el hash de sus bytes`(
        @TempDir carpeta: Path,
    ) {
        val antes = fila("7–9")
        val despues = fila("14-15")
        val primera = carpeta.resolve("primera")
        val segunda = carpeta.resolve("segunda")

        val informe = generarHorario("[$despues,$antes]", primera)
        generarHorario("[$antes,$despues]", segunda)

        val tabla = primera.resolve("horarios/II-2026/bloques.json").readBytes()
        val manifiesto = primera.resolve("horarios/II-2026/manifiesto.json").readText()
        val sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(tabla))
        val datos = Json.parseToJsonElement(manifiesto).jsonObject
        assertEquals(InformeDeHorario("II-2026", 2, 1, 1, 1), informe)
        assertEquals(sha256, datos.getValue("sha256").jsonPrimitive.content)
        assertContentEquals(tabla, segunda.resolve("horarios/II-2026/bloques.json").readBytes())
        assertEquals(manifiesto, segunda.resolve("horarios/II-2026/manifiesto.json").readText())
    }

    @Test
    fun `no genera archivos si la clave es invalida o repetida`(
        @TempDir carpeta: Path,
    ) {
        val fila = fila("7–9")
        val sinSufijo = fila.replace("402181M", "402181")
        assertFailsWith<IllegalArgumentException> { generarHorario("[$sinSufijo]", carpeta) }
        val mismaClave = fila.replace("7–9", "7-10")
        assertFailsWith<IllegalArgumentException> { generarHorario("[$fila,$mismaClave]", carpeta) }

        assertFalse(carpeta.resolve("horarios").exists())
    }

    private fun fila(hora: String): String =
        """
        {
          "Periodo": "AGOSTO/2026 - DICIEMBRE/2026",
          "Código": "402181M",
          "Asignatura": "Psicología",
          "Grupo": "01",
          "Día": "MAR",
          "Hora": "$hora",
          "Espacio": "E23-SALA 2"
        }
        """.trimIndent()
}
