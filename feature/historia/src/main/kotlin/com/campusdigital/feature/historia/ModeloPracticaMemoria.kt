package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.JuegoMemoriaI
import com.campusdigital.core.domain.memoria.JuegoMemoriaII
import com.campusdigital.core.domain.memoria.ProgresoMemoria
import com.campusdigital.core.model.memoria.IdMemoria

/** Ejercicios originales de metodología. No son eventos, fuentes ni preguntas del catálogo histórico. */
internal enum class ModoPracticaMemoria(val titulo: String) {
    HUELLAS("Huellas del tiempo"), DETECTIVE("Detective de archivo"), CONEXIONES("Conexiones vivas"),
    FRAGMENTOS(JuegoMemoriaI.FRAGMENTOS.titulo), EPOCA(JuegoMemoriaI.EPOCA.titulo),
    PARALELAS(JuegoMemoriaI.PARALELAS.titulo), CLASIFICAR(JuegoMemoriaII.CLASIFICAR.titulo),
    FUENTES(JuegoMemoriaII.FUENTES.titulo), ANATOMIA(JuegoMemoriaII.ANATOMIA.titulo);
    val sello: IdMemoria get() = IdMemoria("practica_metodo_${name.lowercase()}_v1")
}

internal sealed interface EjercicioPracticaMemoria {
    val contexto: String
    val consigna: String
    data class Orden(override val contexto: String, override val consigna: String,
        val tarjetas: List<String>, val solucion: List<Int>, val explicacion: String) : EjercicioPracticaMemoria {
        init { require(tarjetas.size >= 3 && solucion.sorted() == tarjetas.indices.toList()) }
    }
    data class Seleccion(override val contexto: String, override val consigna: String,
        val opciones: List<String>, val correctas: Set<Int>, val explicacion: String) : EjercicioPracticaMemoria {
        init { require(opciones.size >= 2 && correctas.isNotEmpty() && correctas.all { it in opciones.indices }) }
    }
    data class Lectura(override val contexto: String, override val consigna: String,
        val perspectivas: List<Pair<String, String>>) : EjercicioPracticaMemoria {
        init { require(perspectivas.size >= 2) }
    }
}

internal fun practicasTerminadas(progreso: ProgresoMemoria?): Set<ModoPracticaMemoria> =
    ModoPracticaMemoria.entries.filter { modo -> progreso?.sellos?.any { it.id == modo.sello } == true }.toSet()

internal fun moverTarjetaPractica(orden: List<Int>, indice: Int, desplazamiento: Int): List<Int> {
    if (indice !in orden.indices || desplazamiento !in -1..1 || indice + desplazamiento !in orden.indices) return orden
    return orden.toMutableList().apply { add(indice + desplazamiento, removeAt(indice)) }
}

internal fun ejerciciosPractica(modo: ModoPracticaMemoria): List<EjercicioPracticaMemoria> {
    fun orden(c: String, p: String, t: List<String>, s: List<Int>, e: String) = EjercicioPracticaMemoria.Orden(c,p,t,s,e)
    fun elegir(c: String, p: String, o: List<String>, r: Set<Int>, e: String) = EjercicioPracticaMemoria.Seleccion(c,p,o,r,e)
    return when (modo) {
        ModoPracticaMemoria.HUELLAS -> listOf(
            orden("Archivo imaginario: tres fichas datadas el 12 de mayo, el 3 de abril y el 8 de junio del mismo año.",
                "Ordena de más antigua a más reciente.", listOf("12 de mayo","8 de junio","3 de abril"), listOf(2,0,1),
                "Abril precede a mayo y mayo a junio."),
            orden("Un expediente simulado contiene un borrador de 1996, una publicación de 1998 y una reseña posterior de 2001.",
                "Reconstruye la secuencia.", listOf("Reseña de 2001","Borrador de 1996","Publicación de 1998"),listOf(1,2,0),
                "Distingue la fecha de producción de la fecha de circulación y de la de revisión."))
        ModoPracticaMemoria.DETECTIVE -> listOf(
            elegir("Expediente imaginario: una hoja registra asistentes, acuerdos y firmas de cierre.",
                "¿Qué tipo de documento describe mejor la pista?",listOf("Afiche","Acta de reunión","Plano"),setOf(1),
                "Un acta deja constancia de la reunión y sus acuerdos; las firmas ayudan a identificar a quienes la suscriben."),
            elegir("Una ficha sin autor indica un lugar; otra ficha fechada identifica autor y lugar.",
                "¿Qué documento permite comprobar mejor su procedencia?",listOf("Ficha fechada con autor","Ficha anónima","Ninguno, siempre son equivalentes"),setOf(0),
                "Los datos de autoría y fecha ayudan a evaluar procedencia. No garantizan por sí solos la veracidad."))
        ModoPracticaMemoria.CONEXIONES -> listOf(
            elegir("Escena ficticia: un grupo de lectura crea una biblioteca compartida e inventaría sus libros.",
                "Selecciona un concepto directamente vinculado con la escena.",listOf("Conservación documental","Meteorología","Tipografía móvil"),setOf(0),
                "El inventario y la conservación facilitan la consulta de documentos."),
            elegir("Dos colectivos ficticios registran acuerdos a través de reuniones abiertas.",
                "¿Qué concepto permite comparar ambas prácticas?",listOf("Cartografía","Participación colectiva","Cronometría"),setOf(1),
                "La participación colectiva permite comparar los procedimientos de decisión sin afirmar que un grupo influyó en el otro."))
        ModoPracticaMemoria.FRAGMENTOS -> listOf(
            elegir("En una ficha de archivo, la procedencia identifica el origen del documento.",
                "Completa: La procedencia identifica el […] del documento.",listOf("tamaño","precio","origen"),setOf(2),
                "La procedencia vincula un documento con su origen y contexto de producción."),
            elegir("Una cronología ordena acontecimientos por su ubicación temporal.",
                "Completa: Una cronología organiza acontecimientos según su ubicación […].",listOf("temporal","alfabética","cromática"),setOf(0),
                "Para una cronología importan las fechas y su grado de certeza."))
        ModoPracticaMemoria.EPOCA -> listOf(
            elegir("Ficha ficticia de una colección: año 1987.", "¿A qué década pertenece?",listOf("1970–1979","1980–1989","1990–1999"),setOf(1),
                "1987 está entre 1980 y 1989, ambos incluidos."),
            elegir("Ficha ficticia cuyo intervalo documentado es 2002–2006.", "¿En qué década se sitúa todo el intervalo?",listOf("1990–1999","2010–2019","2000–2009"),setOf(2),
                "Ambos extremos pertenecen a la década de 2000."))
        ModoPracticaMemoria.PARALELAS -> listOf(
            elegir("Archivo ficticio A: un grupo abre una sala de lectura comunitaria.",
                "¿Qué ficha comparte el tema de acceso a materiales de lectura?",listOf("Colección de instrumentos de medición","Archivo B: préstamo comunitario de libros","Registro de lluvias"),setOf(1),
                "Hay una relación temática entre la sala y el préstamo; no demuestra causalidad."),
            elegir("Dos expedientes ficticios tienen año de creación 1995, pero no indican contacto.",
                "¿Qué relación puede afirmarse con esos datos?",listOf("Coincidencia temporal","Influencia directa","Autoría compartida"),setOf(0),
                "Compartir año solo respalda una coincidencia temporal. Las otras relaciones requieren evidencia adicional."))
        ModoPracticaMemoria.CLASIFICAR -> listOf(
            elegir("Texto de ejemplo: «Recuerdo que la sala se llenó rápidamente», afirma una persona entrevistada en un ejercicio simulado.",
                "¿Qué clase de afirmación es?",listOf("Hipótesis","Dato de inventario","Testimonio"),setOf(2),
                "Es un relato de una experiencia; debe contrastarse con otras fuentes cuando se utilice como evidencia."),
            elegir("Texto de ejemplo: «Es posible que la difusión del cartel explique la asistencia», sin datos que lo confirmen.",
                "¿Cómo se clasifica la afirmación?",listOf("Hipótesis","Hecho comprobado","Testimonio"),setOf(0),
                "Propone una explicación que todavía necesita contrastación."))
        ModoPracticaMemoria.FUENTES -> listOf(
            elegir("Afirmación simulada: el catálogo de libros tenía 42 registros el 10 de marzo.",
                "¿Cuál de estas fuentes permite comprobar más directamente la cifra?",listOf("Plano del edificio","Inventario fechado del 10 de marzo con 42 registros","Fotografía sin fecha del exterior"),setOf(1),
                "El inventario correspondiente a la fecha aporta evidencia directa para esa cifra."),
            elegir("Afirmación simulada: una reunión acordó prestar libros cada viernes.",
                "Elige una fuente que pueda respaldar el acuerdo.",listOf("Acta fechada que registra ese acuerdo","Una lista de colores","Un plano de carreteras"),setOf(0),
                "El acta registra el contenido del acuerdo; comprobar su autoría y contexto sigue siendo necesario."))
        ModoPracticaMemoria.ANATOMIA -> listOf(
            EjercicioPracticaMemoria.Lectura("Escena ficticia: estudiantes organizan un espacio compartido de lectura.",
                "Explora todas las perspectivas. No hay respuesta correcta.", listOf(
                    "Participación" to "Permite estudiar quiénes intervienen y cómo se toman las decisiones.",
                    "Recursos" to "Permite analizar disponibilidad de materiales y condiciones de acceso.",
                    "Memoria" to "Permite examinar qué testimonios y registros se conservan.")),
            EjercicioPracticaMemoria.Lectura("Escena ficticia: una comunidad recopila recuerdos de una actividad.",
                "Explora diferentes preguntas de análisis.", listOf(
                    "Perspectivas" to "¿Qué experiencias distintas aparecen y cuáles están ausentes?",
                    "Fuentes" to "¿Qué documentos permitirían contrastar los recuerdos?",
                    "Contexto" to "¿En qué circunstancias se recopilaron esos relatos?")))
    }
}
