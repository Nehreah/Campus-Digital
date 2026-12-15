package com.campusdigital.core.data.local

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Un solo fichero publicado por movimiento atómico; nunca se sobrescribe directamente.
 * La copia temporal está en el mismo directorio y se sincroniza antes del movimiento.
 */
internal fun escribirAtomicoLocal(destino: File, escribir: (DataOutputStream) -> Unit) {
    val carpeta = requireNotNull(destino.parentFile)
    if (!carpeta.isDirectory && !carpeta.mkdirs() && !carpeta.isDirectory) throw IOException("Sin directorio local")
    val temporal = File.createTempFile("paquete-", ".tmp", carpeta)
    try {
        FileOutputStream(temporal).use { archivo ->
            val salida = DataOutputStream(archivo)
            escribir(salida)
            salida.flush()
            archivo.fd.sync()
        }
        Files.move(temporal.toPath(), destino.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
    } finally {
        temporal.delete()
    }
}

internal fun DataOutputStream.campo(bytes: ByteArray, maximo: Int) {
    require(bytes.size <= maximo)
    writeInt(bytes.size)
    write(bytes)
}

internal fun DataInputStream.campo(maximo: Int): ByteArray {
    val longitud = readInt()
    if (longitud !in 0..maximo) throw IOException("Tamaño de campo inválido")
    return ByteArray(longitud).also { readFully(it) }
}

internal fun File.leerLimitado(maximo: Int): ByteArray? {
    return try {
        if (!isFile || length() > maximo) null else inputStream().use {
            val salida = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val n = it.read(buffer)
                if (n < 0) break
                if (salida.size() + n > maximo) return null
                salida.write(buffer, 0, n)
            }
            salida.toByteArray()
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }
}

/** Segunda copia de recuperación: el archivo principal ya fue instalado. Un fallo aquí
 * no deshace la instalación ni destruye el respaldo anterior. Ambas copias se verifican al leer.
 */
internal fun respaldarAtomicoLocal(respaldo: File, escribir: (DataOutputStream) -> Unit) {
    try { escribirAtomicoLocal(respaldo, escribir) }
    catch (_: IOException) { }
    catch (_: SecurityException) { }
}
