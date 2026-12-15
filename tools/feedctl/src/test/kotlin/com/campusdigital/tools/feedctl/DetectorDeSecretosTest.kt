package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DetectorDeSecretosTest {
    @Test
    fun `rechaza archivos de clave privada, cabeceras PEM y semillas hex`(
        @TempDir carpeta: Path,
    ) {
        val archivoKey = carpeta.resolve("ed25519.key").apply { writeText("0".repeat(64)) }
        assertEquals(
            "secreto_detectado",
            assertIs<Resultado.Fallo>(DetectorDeSecretos.inspeccionarRutas(listOf(archivoKey))).error.codigo,
        )

        val archivoPem =
            carpeta.resolve("respaldo.txt").apply {
                writeText("-----BEGIN PRIVATE KEY-----\nabc\n-----END PRIVATE KEY-----\n")
            }
        assertEquals(
            "secreto_detectado",
            assertIs<Resultado.Fallo>(DetectorDeSecretos.inspeccionarRutas(listOf(archivoPem))).error.codigo,
        )

        val semillaTxt = carpeta.resolve("semilla.txt").apply { writeText("a".repeat(64)) }
        assertEquals(
            "secreto_detectado",
            assertIs<Resultado.Fallo>(DetectorDeSecretos.inspeccionarRutas(listOf(semillaTxt))).error.codigo,
        )
    }

    @Test
    fun `permite archivos normales y claves publicas`() {
        val rutas = listOf(Path.of("feed/feed.json"), Path.of("docs/k1.pub"), Path.of("ROTACION_CLAVES.md"))
        assertIs<Resultado.Exito<Unit>>(DetectorDeSecretos.inspeccionarRutas(rutas))
    }
}
