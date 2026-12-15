package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.objetos.ARCHIVO_OBJETOS
import com.campusdigital.core.domain.objetos.AnalizadorObjetos
import com.campusdigital.core.domain.objetos.MAX_BYTES_OBJETOS
import com.campusdigital.core.domain.objetos.esWebPObjeto
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.time.Instant
import java.util.HexFormat

/** Publicación explícita: claves privadas externas al repositorio y firma sobre bytes exactos. */
internal fun ejecutarObjetos(args: Array<String>): Int {
    fun uso(): Int {
        System.err.println("Uso: feedctl objetos validar <objetos_perdidos.json> [version-anterior] | " +
            "firmar <json> <privada.key> <publica.pub> <kid> [version-anterior] | verificar <json> <publica.pub> <kid>")
        return 2
    }
    val accion = args.getOrNull(1) ?: return uso()
    if (when (accion) {
        "validar" -> args.size !in 3..4
        "firmar" -> args.size !in 6..7
        "verificar" -> args.size != 5
        else -> true
    }) return uso()
    return try {
        val ruta = Path.of(args[2]).toAbsolutePath().normalize()
        require(ruta.fileName.toString() == ARCHIVO_OBJETOS) { "Nombre del catálogo incorrecto." }
        val bytes = leerAcotado(ruta, MAX_BYTES_OBJETOS)
        val anteriorTexto = if (accion == "validar") args.getOrNull(3) else if (accion == "firmar") args.getOrNull(6) else null
        val anterior = anteriorTexto?.let { requireNotNull(it.toLongOrNull()?.takeIf { n -> n >= 1 }) { "Versión anterior inválida." } }
        val rutaFirma = ruta.resolveSibling("$ARCHIVO_OBJETOS.sig")
        val publica = if (accion == "validar") null else clave(Path.of(args[if (accion == "firmar") 4 else 3]))
        if (accion == "verificar") {
            val firma = valor(ClavesEd25519Jvm.decodificarFirmaBase64(leerAcotado(rutaFirma, 1024).decodeToString()))
            require(ClavesEd25519Jvm.verificar(bytes, firma, requireNotNull(publica))) { "Firma inválida." }
        }
        val catalogo = valor(AnalizadorObjetos.analizar(bytes, Instant.now().epochSecond, anterior))
        if (accion != "validar") require(catalogo.kid == args[if (accion == "firmar") 5 else 4]) { "kid inesperado." }
        val raiz = ruta.parent.toRealPath()
        catalogo.imagenes.forEach { img ->
            val archivo = raiz.resolve(img.archivo).toRealPath()
            require(archivo.startsWith(raiz)) { "Imagen fuera del catálogo." }
            val contenido = leerAcotado(archivo, img.bytes)
            val hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido))
            require(contenido.size == img.bytes && esWebPObjeto(contenido) && hash == img.sha256) { "Imagen inválida." }
        }
        if (accion == "firmar") {
            val firma = valor(ClavesEd25519Jvm.firmar(bytes, clave(Path.of(args[3]))))
            require(ClavesEd25519Jvm.verificar(bytes, firma, requireNotNull(publica))) { "Las claves no corresponden." }
            val temp = Files.createTempFile(raiz, "objetos-", ".sig.tmp")
            try {
                Files.writeString(temp, ClavesEd25519Jvm.codificarFirmaBase64(firma) + "\n")
                Files.move(temp, rutaFirma, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            } finally { Files.deleteIfExists(temp) }
        }
        println("Catálogo válido: versión ${catalogo.version}, ${catalogo.objetos.size} objetos ($accion).")
        0
    } catch (e: IllegalArgumentException) {
        System.err.println(e.message ?: "Catálogo inválido."); 1
    } catch (_: java.io.IOException) {
        System.err.println("No se pudo leer o publicar el catálogo."); 1
    }
}

private fun leerAcotado(ruta: Path, max: Int): ByteArray = Files.newInputStream(ruta).use {
    it.readNBytes(max + 1).also { bytes -> require(bytes.size in 1..max) { "Archivo vacío o demasiado grande." } }
}

private fun clave(ruta: Path): ByteArray = valor(ClavesEd25519Jvm.decodificarClave(leerAcotado(ruta, 256).decodeToString()))
private fun <T> valor(res: Resultado<T>): T = when (res) {
    is Resultado.Exito -> res.valor
    is Resultado.Fallo -> throw IllegalArgumentException(res.error.mensaje)
}
