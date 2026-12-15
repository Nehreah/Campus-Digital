package com.campusdigital.feature.campus

import com.campusdigital.core.model.campus.FotoCampus
import java.net.URI

/** Solo rutas relativas emitidas por el generador; no se admiten archivos de otros edificios. */
fun rutaFotoCampus(codigo: String, archivo: String): String? {
    if (!codigo.matches(Regex("[A-E][0-9]+"))) return null
    val patron = Regex("${Regex.escape(codigo)}/${Regex.escape(codigo)}_[0-9]+(?:\\.thumb)?\\.webp")
    return if (patron.matches(archivo)) "campus/imagenes/$archivo" else null
}

/** La fuente se abre únicamente por decisión del usuario; no se cargan imágenes remotas. */
fun enlaceFuenteCampus(texto: String): String? = runCatching {
    val uri = URI(texto.trim())
    require(uri.scheme.equals("https", true) || uri.scheme.equals("http", true))
    require(!uri.host.isNullOrBlank() && uri.rawUserInfo == null)
    uri.toASCIIString()
}.getOrNull()

fun fotosDeEdificio(codigo: String, fotos: List<FotoCampus>): List<FotoCampus> = fotos.filter {
    it.codigoEdificio == codigo && rutaFotoCampus(codigo, it.archivoDetalle) != null &&
        rutaFotoCampus(codigo, it.archivoMiniatura) != null &&
        listOf(it.autor, it.licencia, it.fuente, it.fecha).all(String::isNotBlank) &&
        enlaceFuenteCampus(it.urlFuente) != null
}.distinctBy { it.archivoDetalle }
