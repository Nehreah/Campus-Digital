package com.campusdigital.feature.asuntos

/** Configuración editorial versionada, independiente de las pantallas. No es un reglamento oficial. */
data class FuenteAsamblea(val titulo: String, val url: String)

data class FichaAsamblea(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val fuente: FuenteAsamblea,
)

class CatalogoAsamblea(val fichas: List<FichaAsamblea>, val mociones: List<FichaAsamblea>) {
    init {
        val todas = fichas + mociones
        require(todas.map { it.id }.distinct().size == todas.size)
        require(todas.all {
            it.id.matches(Regex("[a-z_]+")) && it.titulo.isNotBlank() &&
                it.descripcion.isNotBlank() && it.fuente.titulo.isNotBlank() &&
                it.fuente.url.startsWith("https://")
        })
    }

    companion object {
        val normativaUv = FuenteAsamblea(
            "Univalle · Reglamento estudiantil de pregrado",
            "https://secretariageneral.univalle.edu.co/reglamento-estudiantil-pregrado",
        )
        val preguntasRobert = FuenteAsamblea(
            "Robert’s Rules of Order · Preguntas frecuentes (12.ª ed.)",
            "https://robertsrules.com/frequently-asked-questions/",
        )
        val guiaUtd = FuenteAsamblea(
            "University of Texas at Dallas · Robert’s Rules of Order",
            "https://hr.utdallas.edu/employees/erg/roberts-rules/",
        )

        // Modificar estas listas para adaptar la edición a un reglamento local revisado.
        val orientativo = CatalogoAsamblea(
            fichas = listOf(
                FichaAsamblea(
                    "asamblea", "¿Qué es una asamblea?",
                    "Reunión deliberativa donde un grupo examina asuntos comunes y, si corresponde, adopta " +
                        "decisiones. Antes de decidir conviene aclarar quién puede participar, las reglas, " +
                        "el quórum y la agenda. No toda reunión tiene facultades institucionales.", preguntasRobert,
                ),
                FichaAsamblea(
                    "moderacion", "Moderación",
                    "La persona moderadora facilita la reunión, mantiene el orden de los temas y procura " +
                        "que las intervenciones se escuchen con respeto. Aplica las reglas acordadas sin " +
                        "confundir su opinión personal con una decisión del grupo.", preguntasRobert,
                ),
                FichaAsamblea(
                    "relatoria", "Relatoría",
                    "Registra acuerdos, propuestas, resultados y asuntos pendientes de forma fiel. " +
                        "Distingue las notas de discusión del acta formal y evita divulgar información " +
                        "personal innecesaria. La forma de aprobación depende de las reglas locales.", preguntasRobert,
                ),
                FichaAsamblea(
                    "mociones", "¿Qué es una moción?",
                    "Es una propuesta formal relativa a un asunto o al procedimiento de una reunión. " +
                        "Su trámite depende del reglamento adoptado; no existe una lista universal.", guiaUtd,
                ),
            ),
            mociones = listOf(
                FichaAsamblea("principal", "Propuesta principal", "Presenta un asunto para consideración del grupo.", guiaUtd),
                FichaAsamblea("enmienda", "Enmienda", "Propone modificar el texto de una propuesta pendiente.", guiaUtd),
                FichaAsamblea("aplazar", "Aplazamiento", "Propone continuar el asunto en otro momento definido.", guiaUtd),
                FichaAsamblea("receso", "Receso", "Propone una pausa temporal de la reunión.", guiaUtd),
                FichaAsamblea("orden", "Cuestión de orden", "Señala una posible infracción del procedimiento vigente.", guiaUtd),
                FichaAsamblea("informacion", "Solicitud de información", "Solicita aclarar información pertinente para entender el asunto.", guiaUtd),
                FichaAsamblea("cierre", "Cierre de sesión", "Propone terminar la reunión conforme a las reglas aplicables.", guiaUtd),
            ),
        )
    }
}
