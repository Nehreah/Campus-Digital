package com.campusdigital.feature.asuntos

/** Material informativo versionado; no es un directorio de personas ni una plataforma electoral. */
object CatalogoRepresentacion {
    const val revisionDocumental = "2026-12-14"
    val reglamento = CatalogoAsamblea.normativaUv
    val estatuto = FuenteAsamblea("Univalle · Estatuto General y modificaciones", "https://secretariageneral.univalle.edu.co/estatuto-general")
    val superior = FuenteAsamblea("Secretaría General · Consejo Superior", "https://secretariageneral.univalle.edu.co/consejo-superior")
    val academico = FuenteAsamblea("Secretaría General · Consejo Académico", "https://secretariageneral.univalle.edu.co/consejo-academico")
    val ingenieria = FuenteAsamblea("Facultad de Ingeniería · Representación estudiantil", "https://ingenieria.univalle.edu.co/representantes-estudiantiles-de-la-facultad-de-ingenieria")
    val elecciones = FuenteAsamblea("Secretaría General · Procesos de elección estudiantil", "https://secretariageneral.univalle.edu.co/index.php/eleccion-representante-estudiantil-cs-ca-cf")
    val programas = FuenteAsamblea("Facultad de Artes Integradas · Elección de representantes", "https://fai.univalle.edu.co/eleccion-de-representantes/11-eleccion-de-representantes")

    val consejos = listOf(
        FichaAsamblea("ceu", "Consejo Estudiantil Universitario (CEU)",
            "Espacio estudiantil reconocido por la Universidad que reúne las representaciones de los consejos Superior, Académico y de facultades, incluidos sus suplentes. Es distinto de los órganos institucionales de gobierno.", ingenieria),
        FichaAsamblea("cef", "Consejos estudiantiles de facultad",
            "Articulan las representaciones estudiantiles ante instancias colegiadas de su facultad. Ingeniería documenta la participación de representantes y suplentes de facultad, escuela, programa y currículo. La estructura específica debe consultarse en cada facultad.", ingenieria),
        FichaAsamblea("distincion", "Consejo estudiantil y cuerpo colegiado institucional",
            "Los consejos estudiantiles reúnen representaciones del estamento estudiantil. Los consejos institucionales tienen competencias propias y una composición más amplia, reguladas por el Estatuto General. La representación estudiantil es una parte de esa composición.", estatuto),
    )
    val representantes = listOf(
        FichaAsamblea("funcion", "Función de la representación",
            "El reglamento estudiantil vincula la representación con la protección de los derechos y el cumplimiento de las responsabilidades estudiantiles. Una representación no sustituye los procedimientos institucionales ni decide por sí sola los asuntos de un cuerpo colegiado.", reglamento),
        FichaAsamblea("superior", "Ante el Consejo Superior",
            "El Consejo Superior dirige el gobierno universitario y establece orientaciones institucionales, incluidas las relativas a planeación y organización administrativa, académica y financiera.", superior),
        FichaAsamblea("academico", "Ante el Consejo Académico",
            "El Consejo Académico atiende la orientación académica de la Universidad: políticas de formación, programas, investigación, extensión y asuntos de bienestar vinculados a la vida académica.", academico),
        FichaAsamblea("facultad", "Ante consejos de facultad",
            "La Universidad contempla representación estudiantil en los consejos de facultad. Su ámbito corresponde a la facultad y a las competencias previstas en la normativa institucional; no equivale al Consejo Estudiantil de Facultad.", estatuto),
        FichaAsamblea("programa", "Ante comités de programa académico",
            "También existen procesos de elección para comités de programas de pregrado y posgrado. La Facultad de Artes Integradas publica convocatorias y documentación de estos procesos; las condiciones dependen de las normas y de la convocatoria correspondiente.", programas),
        FichaAsamblea("eleccion", "Elecciones y vigencia",
            "La Secretaría General publica los actos y documentos electorales. La Resolución de Rectoría 0689 del 25 de febrero de 2026 convocó la elección para el período 2026–2028 ante los consejos Superior, Académico y de Facultad. Una convocatoria no demuestra por sí sola quién ocupa actualmente un cargo.", elecciones),
    )
    val fuentes = listOf(reglamento, estatuto, superior, academico, ingenieria, elecciones, programas)

    // M14.8: solo fuentes institucionales y contenido editorial; no directorio de miembros.
    val bienestar = FuenteAsamblea("Bienestar · Programa de Asuntos Estudiantiles", "https://vicebienestar.univalle.edu.co/desarrollo-humano-y-promocion-socioeconomica/programa-de-asuntos-estudiantiles")
    val semilleros = FuenteAsamblea("Artes Integradas · Semilleros de investigación", "https://dipfai.univalle.edu.co/investigacion-y-postgrados/semilleros-de-investigacion")
    val cultura = FuenteAsamblea("Bienestar · Área de Cultura", "https://vicebienestar.univalle.edu.co/area-de-cultura")
    val arquitectura = FuenteAsamblea("Escuela de Arquitectura · Grupos estudiantiles", "https://arquitectura.univalle.edu.co/estudiantes-arquitectura/grupos-estudiantiles")
    val comunicacion = FuenteAsamblea("Escuela de Comunicación Social · Grupos estudiantiles", "https://comunicacionsocial.univalle.edu.co/estudiantes/grupos-estudiantiles")
    val fuentesOrganizaciones = listOf(bienestar, semilleros, cultura, arquitectura, comunicacion)
    val organizaciones = listOf(
        FichaAsamblea("grupos_trabajo", "Grupos de trabajo estudiantil",
            "Bienestar describe agrupaciones autónomas que desarrollan actividades complementarias a la formación, en ámbitos académicos, deportivos, investigativos y socioculturales. No equivalen a los órganos de representación elegida.", bienestar),
        FichaAsamblea("reconocimiento", "Reconocimiento y apoyos",
            "La Universidad publica condiciones para el reconocimiento y el apoyo a grupos. Una agrupación no adquiere automáticamente un espacio físico ni recursos por existir. Las condiciones dependen de los procedimientos institucionales vigentes.", bienestar),
        FichaAsamblea("semilleros", "Semilleros de investigación",
            "Son espacios de aprendizaje de métodos y prácticas de investigación, vinculados a proyectos académicos de la Universidad. Se distinguen de una agrupación autónoma por su finalidad formativa e investigativa.", semilleros),
        FichaAsamblea("cultura", "Arte, cultura y encuentro",
            "El Área de Cultura desarrolla actividades con unidades académicas. Las experiencias artísticas y culturales ofrecen espacios de encuentro distintos de los órganos de gobierno universitario.", cultura),
        FichaAsamblea("academicas", "Experiencias académicas y creativas",
            "La Escuela de Arquitectura documenta grupos vinculados al debate académico, la creación y la función social de su disciplina. Son ejemplos de diversidad organizativa, no un listado de integrantes o actividades vigentes.", arquitectura),
        FichaAsamblea("comunicacion", "Lectura, escritura y comunicación",
            "La Escuela de Comunicación Social documenta experiencias colectivas de escritura y producción sonora. Estos ejemplos muestran que los grupos pueden organizarse alrededor de intereses creativos y formativos.", comunicacion),
    )

    fun fuentesPara(seccion: SeccionAsuntos): List<FuenteAsamblea> =
        if (seccion == SeccionAsuntos.ORGANIZACIONES) fuentesOrganizaciones else fuentes

    fun fichas(seccion: SeccionAsuntos): List<FichaAsamblea> = when (seccion) {
        SeccionAsuntos.CONSEJOS -> consejos
        SeccionAsuntos.REPRESENTANTES -> representantes
        SeccionAsuntos.ORGANIZACIONES -> organizaciones
        else -> emptyList()
    }
}
