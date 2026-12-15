package com.campusdigital.feature.historia

/** Rutas internas estables, sin parámetros libres ni contenido editorial en los argumentos. */
enum class SeccionMemoria(val ruta: String, val titulo: String, val disponible: Boolean = false) {
    INICIO("historia/inicio", "Memoria", true),
    ATLAS("historia/atlas", "Atlas histórico", true),
    CRONOLOGIAS("historia/cronologias", "Cronologías", true),
    BIBLIOTECA("historia/biblioteca", "Biblioteca", true),
    LECTURAS("historia/lecturas", "Lecturas", true),
    RUTAS("historia/rutas", "Rutas temáticas", true),
    RETOS("historia/retos", "Retos", true),
    ARCHIVO("historia/archivo", "Archivo", true),
    PASAPORTE("historia/pasaporte", "Pasaporte", true);

    companion object {
        val accesos: List<SeccionMemoria> get() = entries.filter { it != INICIO }
        fun desdeRuta(ruta: String?): SeccionMemoria? = entries.firstOrNull { it.ruta == ruta }
    }
}
