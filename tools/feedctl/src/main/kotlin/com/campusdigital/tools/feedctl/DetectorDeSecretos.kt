package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText

/** Hallazgo de clave privada o secreto en archivos preparados para commit (plan 9.3). */
data class HallazgoDeSecreto(
    val ruta: String,
    val motivo: String,
)

/**
 * Impide subir claves privadas o material criptográfico al repositorio (plan 9.3).
 *
 * Actúa en complemento a `gitleaks` y al gancho `pre-commit` de Git.
 */
object DetectorDeSecretos {
    private val EXTENSIONES_PROHIBIDAS = setOf("key", "pem", "p12", "pfx", "jks", "keystore", "age")
    private val PATRON_NOMBRE_PRIVADO = Regex(".*(?:privad[ao]|secret|signing).*", RegexOption.IGNORE_CASE)
    private val PATRON_CABECERA = Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----")
    private val PATRON_SEMILLA_HEX = Regex("^[0-9a-fA-F]{64}$")

    fun inspeccionarRutas(rutas: List<Path>): Resultado<Unit> {
        val hallazgos = rutas.flatMap(::inspeccionarArchivo)
        return if (hallazgos.isEmpty()) {
            Resultado.Exito(Unit)
        } else {
            val primero = hallazgos.first()
            Resultado.Fallo(
                ErrorDeOperacion(
                    codigo = "secreto_detectado",
                    mensaje = "Bloqueado por seguridad (${primero.ruta}): ${primero.motivo}",
                ),
            )
        }
    }

    private fun inspeccionarArchivo(ruta: Path): List<HallazgoDeSecreto> {
        val nombre = ruta.name
        val extension = nombre.substringAfterLast('.', "").lowercase()
        if (extension in EXTENSIONES_PROHIBIDAS) {
            return listOf(HallazgoDeSecreto(ruta.toString(), "Extensión reservada para claves privadas (.$extension)."))
        }
        if (PATRON_NOMBRE_PRIVADO.matches(nombre) && !nombre.endsWith(".md")) {
            return listOf(HallazgoDeSecreto(ruta.toString(), "Nombre de archivo sospechoso de clave privada."))
        }
        if (!ruta.exists() || !ruta.isRegularFile()) return emptyList()
        val texto = runCatching { ruta.readText() }.getOrNull() ?: return emptyList()
        val motivos = mutableListOf<HallazgoDeSecreto>()
        if (PATRON_CABECERA.containsMatchIn(texto)) {
            motivos += HallazgoDeSecreto(ruta.toString(), "Contiene una cabecera de clave privada PEM.")
        }
        val esArchivoClaveHex = extension in setOf("txt", "hex", "priv") && PATRON_SEMILLA_HEX.matches(texto.trim())
        if (esArchivoClaveHex) {
            motivos += HallazgoDeSecreto(ruta.toString(), "Contiene una semilla hexadecimal de 32 bytes.")
        }
        return motivos
    }
}
