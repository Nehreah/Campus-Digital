package com.campusdigital.platform.share

import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.domain.compartir.datosDeTarjeta
import com.campusdigital.core.model.Perfil

/**
 * Genera una tarjeta de contacto vCard 3.0 a partir del perfil (plan 8.2).
 *
 * Solo incluye los campos que el usuario activó en la tarjeta estudiantil. El
 * resultado se comparte como archivo `.vcf` y también es el contenido del
 * código QR, de modo que ambas vías muestran exactamente los mismos datos.
 */
fun tarjetaDeContacto(perfil: Perfil): String = tarjetaDeContacto(datosDeTarjeta(perfil))

/**
 * Genera una vCard 3.0 a partir de [DatosDeTarjeta] ya filtrados (plan 8.2 y 8.5).
 */
fun tarjetaDeContacto(datos: DatosDeTarjeta): String {
    val apellido = datos.apellido.orEmpty().trim()
    val nombre = datos.nombre.trim()
    val nombreCompleto = listOf(nombre, apellido).filter { it.isNotBlank() }.joinToString(" ")

    val lineas =
        buildList {
            add("BEGIN:VCARD")
            add("VERSION:3.0")
            add("N:${escapar(apellido)};${escapar(nombre)};;;")
            add("FN:${escapar(nombreCompleto)}")
            addAll(datosDeContacto(datos))
            addAll(enlacesDeContacto(datos))
            add("NOTE:${escapar(notaDeContacto(datos))}")
            add("END:VCARD")
        }

    return lineas.joinToString(CRLF) { plegar(it) } + CRLF
}

private fun datosDeContacto(datos: DatosDeTarjeta): List<String> =
    buildList {
        agregarCampo("ORG", datos.carrera)
        agregarCampo("TEL;TYPE=CELL", datos.telefono)
        agregarCampo("EMAIL;TYPE=INTERNET", datos.correo)
    }

private fun enlacesDeContacto(datos: DatosDeTarjeta): List<String> =
    buildList {
        agregarCampo("URL", datos.youtube)
        agregarCampo("URL", datos.github)
        agregarCampo("URL", datos.paginaWeb)
    }

private fun notaDeContacto(datos: DatosDeTarjeta): String =
    buildList {
        val codigo = datos.codigo?.trim().orEmpty()
        if (codigo.isNotEmpty()) add("Código: $codigo")
        add("Semestre: ${datos.semestre}")
    }.joinToString("\n")

private fun MutableList<String>.agregarCampo(
    prefijo: String,
    valor: String?,
) {
    val limpio = valor?.trim().orEmpty()
    if (limpio.isNotEmpty()) add("$prefijo:${escapar(limpio)}")
}

/**
 * Escapa los caracteres especiales de vCard (RFC 2426, sección 2.4.2).
 *
 * También convierte los saltos de línea en `\n` literal para que la nota sea
 * una sola propiedad y no rompa el archivo.
 */
internal fun escapar(valor: String): String =
    buildString(valor.length) {
        valor.forEach { caracter ->
            when (caracter) {
                '\\' -> append("\\\\")
                ';' -> append("\\;")
                ',' -> append("\\,")
                '\n' -> append("\\n")
                '\r' -> Unit
                else -> append(caracter)
            }
        }
    }

/**
 * Pliega una línea de vCard a 75 octetos como máximo (RFC 2426, sección 2.6).
 *
 * La continuación empieza con un espacio, que también cuenta para el límite.
 * Se corta por puntos de código para no partir caracteres UTF-8.
 */
internal fun plegar(linea: String): String {
    if (linea.toByteArray(Charsets.UTF_8).size <= LIMITE_DE_LINEA) return linea

    val partes = mutableListOf<String>()
    var resto = linea
    var primera = true
    while (resto.isNotEmpty()) {
        val maximo = if (primera) LIMITE_DE_LINEA else LIMITE_DE_LINEA - 1
        var bytes = 0
        var corte = 0
        while (corte < resto.length) {
            val punto = resto.codePointAt(corte)
            val tamano = String(Character.toChars(punto)).toByteArray(Charsets.UTF_8).size
            if (bytes + tamano > maximo) break
            bytes += tamano
            corte += Character.charCount(punto)
        }
        if (corte == 0) corte = resto.offsetByCodePoints(0, 1)
        partes += resto.substring(0, corte)
        resto = resto.substring(corte)
        primera = false
    }
    return partes.joinToString("$CRLF ")
}

private const val CRLF = "\r\n"
private const val LIMITE_DE_LINEA = 75
