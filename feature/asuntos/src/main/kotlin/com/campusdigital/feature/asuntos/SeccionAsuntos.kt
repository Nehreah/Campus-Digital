package com.campusdigital.feature.asuntos

/** Destinos locales. Los IDs se guardan en el estado de navegación, no en una base de datos. */
enum class SeccionAsuntos(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val padreId: String?,
    val enConstruccion: Boolean = false,
) {
    INICIO("inicio", "Asuntos estudiantiles", "Comunidad y participación", null),
    DENUNCIAS(
        "denuncias",
        "Denuncias estudiantiles",
        "Este espacio necesita a la comunidad para empezar a operar. Queremos construir una herramienta " +
            "responsable para orientar a estudiantes. Por ahora no recibe, registra ni envía denuncias.",
        "inicio",
        true,
    ),
    CONSEJERIA(
        "consejeria",
        "Consejería estudiantil",
        "Tejer comunidad es construir universidad. Esta propuesta necesita la participación de la comunidad " +
            "para empezar a operar. Por ahora no presta atención ni recibe solicitudes de consejería.",
        "inicio",
        true,
    ),
    AUTOSUFICIENCIA(
        "autosuficiencia",
        "Autosuficiencia estudiantil",
        "Conoce los espacios, las herramientas y las formas de participación universitaria.",
        "inicio",
    ),
    OBJETOS(
        "objetos", "Objetos perdidos", "Consulta avisos de objetos perdidos, encontrados y entregados.", "inicio",
    ),
    ASAMBLEA(
        "asamblea",
        "La Asamblea",
        "Material informativo y herramientas de moderación y relatoría.",
        "autosuficiencia",
    ),
    CONSEJOS(
        "consejos",
        "Consejos estudiantiles",
        "Información sobre los espacios de deliberación y representación.",
        "autosuficiencia",
    ),
    REPRESENTANTES(
        "representantes",
        "Representantes estudiantiles",
        "Información sobre la representación estudiantil.",
        "autosuficiencia",
    ),
    ORGANIZACIONES(
        "organizaciones",
        "Organizaciones estudiantiles",
        "Información sobre colectivos y organizaciones.",
        "autosuficiencia",
    ),
    ;

    val hijos: List<SeccionAsuntos>
        get() = entries.filter { it.padreId == id }

    val padre: SeccionAsuntos?
        get() = padreId?.let { idPadre -> entries.firstOrNull { it.id == idPadre } }

    companion object {
        fun desdeId(id: String?): SeccionAsuntos = entries.firstOrNull { it.id == id } ?: INICIO
    }
}
