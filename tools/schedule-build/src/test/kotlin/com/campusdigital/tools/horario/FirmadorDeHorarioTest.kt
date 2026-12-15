package com.campusdigital.tools.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.tools.feedctl.ClavesEd25519Jvm
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readBytes
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class FirmadorDeHorarioTest {
    @Test
    fun `firma el paquete de horario y rechaza manifiestos o tablas adulteradas`(
        @TempDir carpeta: Path,
    ) {
        generarHorario("[$FILA_EJEMPLO]", carpeta, version = 3L)
        val paquete = carpeta.resolve("horarios/II-2026")
        val claves = ClavesEd25519Jvm.generarPar()

        FirmadorDeHorario.firmarCarpeta(paquete, claves.privadaHex)

        val bytesManifiesto = paquete.resolve("manifiesto.json").readBytes()
        val firmaTexto = paquete.resolve("manifiesto.json.sig").readText()
        val firmaCruda = assertIs<Resultado.Exito<ByteArray>>(ClavesEd25519Jvm.decodificarFirmaBase64(firmaTexto)).valor
        assertTrue(ClavesEd25519Jvm.verificar(bytesManifiesto, firmaCruda, claves.publicaCruda))

        paquete.resolve("bloques.json").writeText("[]\n")
        assertFailsWith<IllegalArgumentException> {
            FirmadorDeHorario.firmarCarpeta(paquete, claves.privadaHex)
        }
    }

    private companion object {
        val FILA_EJEMPLO =
            """
            {
              "Periodo": "AGOSTO/2026 - DICIEMBRE/2026",
              "Código": "402181M",
              "Asignatura": "Psicología",
              "Grupo": "01",
              "Día": "MAR",
              "Hora": "7–9",
              "Espacio": "E23-SALA 2"
            }
            """.trimIndent()
    }
}
