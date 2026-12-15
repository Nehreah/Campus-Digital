package com.campusdigital.feature.asuntos

import java.text.Normalizer
import java.util.Locale

enum class EstadoObjetoUi(val etiqueta: String) {
    PERDIDO("Perdido"), ENCONTRADO("Encontrado"), ENTREGADO("Entregado")
}

data class ObjetoUi(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val lugar: String?,
    val fecha: String?,
    val estado: EstadoObjetoUi,
    val foto: FotoObjetoUi? = null,
)

class FotoObjetoUi(val hash: String, val ancho: Int, val alto: Int, val alt: String,
                   val atribucion: String, val bytes: () -> ByteArray?)

data class CatalogoObjetosUi(val objetos: List<ObjetoUi>, val expira: Long,
                            val desdeCache: Boolean, val aviso: Boolean)

sealed interface ResultadoObjetosUi {
    data class Disponible(val catalogo: CatalogoObjetosUi) : ResultadoObjetosUi
    data class NoDisponible(val mensaje: String) : ResultadoObjetosUi
}

/** Puerto de pantalla: la app configura el origen firmado y aplica la política de red. */
interface AccesoObjetosUi {
    val correo: String?
    val catalogoConfigurado: Boolean
    suspend fun cargar(actualizar: Boolean): ResultadoObjetosUi
}

private fun normalizarObjeto(texto: String): String = Normalizer.normalize(texto, Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)

fun filtrarObjetos(objetos: List<ObjetoUi>, consulta: String, estado: EstadoObjetoUi?): List<ObjetoUi> {
    val palabras = normalizarObjeto(consulta.take(160)).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return objetos.filter { objeto ->
        val texto = normalizarObjeto(listOfNotNull(objeto.titulo, objeto.descripcion, objeto.lugar,
            objeto.fecha, objeto.id).joinToString(" "))
        (estado == null || objeto.estado == estado) && palabras.all { it in texto }
    }.sortedWith(compareByDescending<ObjetoUi> { it.fecha.orEmpty() }.thenBy { it.id })
}

/** Borrador genérico: no incorpora perfil, ubicación, imágenes ni datos personales automáticamente. */
fun plantillaReporteObjeto(estado: EstadoObjetoUi): Pair<String, String> {
    require(estado != EstadoObjetoUi.ENTREGADO)
    return "Reporte de objeto ${estado.etiqueta.lowercase(Locale.ROOT)}" to
        "Tipo: ${estado.etiqueta}\nObjeto (descripción general):\nFecha aproximada:\nLugar aproximado:\n" +
        "\nNo incluir documentos de identidad, direcciones personales, números de contacto ni fotografías identificables."
}
