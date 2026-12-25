// Adaptado del minimapa de PsicoRuta, revisión 04.
package com.campusdigital.feature.campus.melendez

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

internal data class ManifiestoPaquete(
    val nombre: String,
    val revision: Int,
    val tamano: Long,
    val sha256: String,
)

internal object Paquete {
    const val NOMBRE = "melendez-v1.mbtiles"
    const val TAMANO = 2281472L
    const val SHA = "98490d48ac4eeefb0c1d313df6041b8572bb0cbef4bd4d9cea6f63875bcf6eb3"

    fun validarManifiesto(manifiesto: ManifiestoPaquete, soloLocal: Boolean): Boolean =
        !soloLocal &&
            manifiesto.nombre == NOMBRE &&
            manifiesto.revision >= 1 &&
            manifiesto.tamano == TAMANO &&
            manifiesto.sha256.equals(SHA, ignoreCase = true)

    fun parsearManifiesto(json: String): ManifiestoPaquete? {
        fun campo(clave: String): String? =
            Regex(""""$clave"\s*:\s*"([^"]+)"""").find(json)?.groupValues?.getOrNull(1)
        fun entero(clave: String): Long? =
            Regex(""""$clave"\s*:\s*(\d+)""").find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
        val nombre = campo("nombre") ?: return null
        val revision = entero("revision")?.toInt() ?: return null
        val tamano = entero("tamano") ?: return null
        val sha = campo("sha256") ?: return null
        return ManifiestoPaquete(nombre, revision, tamano, sha)
    }

    fun valido(f: File): Boolean {
        if (!f.isFile || f.length() != TAMANO) return false
        val sha = MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered().use { input ->
            val bytes = ByteArray(32768)
            while (true) {
                val n = input.read(bytes)
                if (n < 0) break
                sha.update(bytes,0,n)
            }
        }
        return sha.digest().joinToString("") { "%02x".format(it) } == SHA
    }

    // Solo se abre como SQLite después de verificar los bytes publicados.
    fun instalar(f: File, origen: InputStream, comprobar: (File) -> Unit, vigente: () -> Unit) {
        val temporal = File.createTempFile("mapa-", ".part", f.parentFile)
        try {
            temporal.outputStream().use { salida ->
                val bytes = ByteArray(32768)
                var total = 0L
                while (true) {
                    vigente()
                    val n = origen.read(bytes)
                    if (n < 0) break
                    total += n
                    require(total <= TAMANO)
                    salida.write(bytes,0,n)
                }
                salida.fd.sync()
            }
            require(valido(temporal))
            comprobar(temporal)
            vigente()
            val respaldo = File(f.parentFile, "${f.name}.bak")
            val teniaPrevio = f.exists()
            if (teniaPrevio) {
                respaldo.delete()
                check(f.renameTo(respaldo))
            }
            try {
                check(temporal.renameTo(f))
                respaldo.delete()
            } catch (e: Throwable) {
                if (teniaPrevio && respaldo.exists() && !f.exists()) respaldo.renameTo(f)
                throw e
            }
        } finally {
            temporal.delete()
        }
    }
}
