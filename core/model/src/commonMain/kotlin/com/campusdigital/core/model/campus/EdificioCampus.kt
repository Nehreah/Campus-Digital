package com.campusdigital.core.model.campus

/** Zona oficial del Campus Meléndez según el plano de zonificación 2024. */
enum class ZonaCampus(
    val clave: String,
    val descripcion: String,
) {
    A("A", "Área de proyección y desarrollo cultural"),
    B("B", "Jardín Botánico / Parque tecnológico / Estación experimental"),
    C("C", "Centro deportivo universitario"),
    D("D", "Facultades, docencia e investigación"),
    E("E", "Bienestar, administración y servicios centrales"),
    ;

    companion object {
        fun desdeClave(clave: String): ZonaCampus? = entries.firstOrNull { it.clave.equals(clave.trim(), true) }
    }
}

/** Estado físico del registro en el inventario del campus. */
enum class EstadoEdificio(
    val clave: String,
) {
    EXISTENTE("Existente"),
    PROYECTADO("Proyectado"),
    ;

    companion object {
        fun desdeTexto(texto: String): EstadoEdificio =
            if (texto.trim().equals("Proyectado", ignoreCase = true)) PROYECTADO else EXISTENTE
    }
}

/** Categorías funcionales derivadas para la navegación de Campus (plan 8.7). */
enum class CategoriaCampus(
    val clave: String,
    val etiqueta: String,
) {
    DEPORTE("deporte", "Deporte"),
    ARTE_Y_CULTURA("arte_cultura", "Arte y Cultura"),
    ACADEMICO("academico", "Académico"),
    SALUD("salud", "Salud"),
    INVESTIGACION("investigacion", "Investigación"),
    SERVICIOS("servicios", "Servicios y Bienestar"),
}

/** Coordenadas geográficas aproximadas cuando el plano aporta punto identificable. */
data class UbicacionCampus(
    val latitud: Double,
    val longitud: Double,
    val precision: String,
    val metodo: String,
)

/** Registro canónico de un edificio o espacio del campus identificado por [codigo]. */
data class EdificioCampus(
    val codigo: String,
    val zona: ZonaCampus,
    val nombreZona: String,
    val numero: Int,
    val nomenclaturaPrevia: String?,
    val nombreCompleto: String,
    val edificioPrincipal: String,
    val nombrePropio: String?,
    val estado: EstadoEdificio,
    val estadoSegunCarpetas: EstadoEdificio,
    val dependencias: List<String>,
    val dependenciasLeyenda: List<String>,
    val descripcion: String,
    val categorias: List<CategoriaCampus>,
    val ubicacion: UbicacionCampus? = null,
    val fuentes: List<String> = emptyList(),
)

/** Contenedor versionado de `edificios.json` generado en build (plan 11.1). */
data class CatalogoEdificiosCampus(
    val schema: Int = 1,
    val totalRegistros: Int,
    val edificios: List<EdificioCampus>,
)
