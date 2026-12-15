package com.campusdigital.core.data.memoria

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Caché privada atómica con digest para detectar corrupción accidental (no una firma). */
class AlmacenAndroidMemoria(context: Context) : AlmacenCatalogoMemoria {
    private val app = context.applicationContext
    private val archivo = AtomicFile(File(app.noBackupFilesDir, "memoria_catalogo_v1.cache"))
    override fun leerEmpaquetado() = app.assets.open("memoria/catalogo_publico.json").use { limitado(it, DecodificadorMemoria.MAX_BYTES) }
    override fun leerCache(): ByteArray? {
        val datos = archivo.openRead().use { limitado(it, DecodificadorMemoria.MAX_BYTES + 32) }
        require(datos.size > 32)
        val bytes = datos.copyOfRange(32, datos.size)
        require(MessageDigest.isEqual(datos.copyOfRange(0, 32), hash(bytes)))
        return bytes
    }
    override fun guardarCache(bytes: ByteArray) {
        require(bytes.size in 1..DecodificadorMemoria.MAX_BYTES)
        val out = archivo.startWrite()
        try { out.write(hash(bytes)); out.write(bytes); archivo.finishWrite(out) }
        catch (e: Exception) { archivo.failWrite(out); throw e }
    }
    private fun hash(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
    private fun limitado(input: InputStream, max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            require(out.size() + n <= max)
            out.write(buffer, 0, n)
        }
        return out.toByteArray()
    }
}
