package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RotacionYHookTest {
    @Test
    fun `rota la clave y actualiza el kid del feed`(
        @TempDir carpeta: Path,
    ) {
        val feedJson =
            carpeta.resolve("feed.json").apply {
                writeText(
                    """
                    {
                      "schema": 1,
                      "version": 1,
                      "generado": "2026-12-13T10:00:00Z",
                      "kid": "k1",
                      "entradas": []
                    }
                    """.trimIndent(),
                )
            }
        val privada = carpeta.resolve("segura/k2.key")
        val publica = carpeta.resolve("segura/k2.pub")

        val rotacion =
            assertIs<Resultado.Exito<ResultadoRotacion>>(
                RotacionDeClaves.rotar("k2", privada, publica, feedJson),
            ).valor

        assertEquals("k2", rotacion.kid)
        assertEquals("k1", rotacion.kidAnterior)
        assertTrue(privada.exists())
        assertTrue(publica.exists())
        assertTrue(feedJson.readText().contains("\"kid\": \"k2\""))
    }

    @Test
    fun `el gancho pre-commit rechaza una clave privada preparada para commit`(
        @TempDir repo: Path,
    ) {
        val hook = encontrarHook()
        assertTrue(hook.exists(), "Debe existir el hook en $hook")

        assertEquals(0, ejecutar(repo, "git", "init"))
        repo.resolve("privada.key").writeText("a".repeat(64))
        assertEquals(0, ejecutar(repo, "git", "add", "privada.key"))

        val codigoHook = ejecutar(repo, "bash", hook.toString())
        assertNotEquals(0, codigoHook, "El gancho pre-commit debe bloquear claves privadas.")

        assertEquals(0, ejecutar(repo, "git", "rm", "--cached", "privada.key"))
        repo.resolve("feed.json").writeText("{\"schema\":1}")
        assertEquals(0, ejecutar(repo, "git", "add", "feed.json"))
        assertEquals(0, ejecutar(repo, "bash", hook.toString()))
    }

    private fun encontrarHook(): Path {
        var actual: Path? = Path.of("").toAbsolutePath()
        while (actual != null) {
            val candidato = actual.resolve(".githooks/pre-commit")
            if (candidato.exists()) return candidato
            actual = actual.parent
        }
        return Path.of(".githooks/pre-commit").toAbsolutePath()
    }

    private fun ejecutar(
        directorio: Path,
        vararg comando: String,
    ): Int =
        ProcessBuilder(*comando)
            .directory(directorio.toFile())
            .redirectErrorStream(true)
            .start()
            .waitFor()
}
