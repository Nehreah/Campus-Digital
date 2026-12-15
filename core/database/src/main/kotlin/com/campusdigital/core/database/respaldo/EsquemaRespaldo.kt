package com.campusdigital.core.database.respaldo

internal data class Columna(val nombre: String, val tipo: Char, val admiteNulo: Boolean)
internal data class Tabla(val nombre: String, val columnas: List<Columna>) {
    val seleccion = "SELECT ${columnas.joinToString { it.nombre }} FROM $nombre ORDER BY rowid"
    val insercion = "INSERT INTO $nombre (${columnas.joinToString { it.nombre }}) VALUES (${columnas.joinToString { "?" }})"
}

// Prefijo histórico del respaldo v1 (esquema 7). Mantener índices y orden.
internal val tablasRespaldoOriginales = listOf(
    Tabla("perfil", listOf(
        Columna("id", 'I', false),
        Columna("nombre", 'T', false),
        Columna("apellido", 'T', false),
        Columna("carrera", 'T', false),
        Columna("codigo", 'T', false),
        Columna("correo", 'T', false),
        Columna("telefono", 'T', false),
        Columna("youtube", 'T', false),
        Columna("github", 'T', false),
        Columna("pagina_web", 'T', false),
        Columna("semestre", 'I', false),
        Columna("mostrar_apellido", 'I', false),
        Columna("mostrar_carrera", 'I', false),
        Columna("mostrar_codigo", 'I', false),
        Columna("mostrar_correo", 'I', false),
        Columna("mostrar_telefono", 'I', false),
        Columna("mostrar_youtube", 'I', false),
        Columna("mostrar_github", 'I', false),
        Columna("mostrar_pagina_web", 'I', false),
    )),
    Tabla("periodo", listOf(
        Columna("clave", 'T', false),
        Columna("anio_inicio", 'I', false),
        Columna("mes_inicio", 'I', false),
        Columna("anio_fin", 'I', false),
        Columna("mes_fin", 'I', false),
    )),
    Tabla("programa", listOf(
        Columna("codigo", 'T', false),
        Columna("jornada", 'T', false),
        Columna("nombre", 'T', false),
    )),
    Tabla("matricula", listOf(
        Columna("periodo_clave", 'T', false),
        Columna("programa_codigo", 'T', false),
        Columna("creditos_matriculados", 'I', false),
        Columna("creditos_aprobados", 'I', false),
        Columna("creditos_acumulados", 'I', false),
        Columna("promedio_semestral", 'R', true),
        Columna("promedio_acumulado", 'R', true),
        Columna("estimulo_puesto", 'I', true),
    )),
    Tabla("asignatura_cursada", listOf(
        Columna("periodo_clave", 'T', false),
        Columna("programa_codigo", 'T', false),
        Columna("codigo", 'T', false),
        Columna("grupo", 'T', false),
        Columna("nombre", 'T', false),
        Columna("creditos", 'I', false),
        Columna("nota", 'R', true),
        Columna("estado", 'T', false),
        Columna("fecha_cancelacion", 'T', true),
        Columna("estimulo_puesto", 'I', true),
        Columna("editado_manual", 'I', false),
        Columna("presente_para_tareas", 'I', false),
    )),
    Tabla("tarea", listOf(
        Columna("id", 'T', false),
        Columna("periodo_clave", 'T', false),
        Columna("programa_codigo", 'T', false),
        Columna("codigo", 'T', false),
        Columna("grupo", 'T', false),
        Columna("titulo", 'T', false),
        Columna("fecha_entrega", 'T', false),
        Columna("descripcion", 'T', false),
        Columna("tipo", 'T', false),
        Columna("prioridad", 'T', false),
        Columna("estado", 'T', false),
        Columna("modalidad", 'T', false),
        Columna("peso_porcentaje", 'I', true),
        Columna("nota", 'R', true),
        Columna("fecha_entrega_real", 'T', true),
        Columna("recordatorio", 'T', false),
        Columna("archivada", 'I', false),
        Columna("fecha_recordatorio", 'T', true),
    )),
    Tabla("companero_de_tarea", listOf(
        Columna("tarea_id", 'T', false),
        Columna("posicion", 'I', false),
        Columna("nombre", 'T', false),
        Columna("telefono", 'T', true),
        Columna("correo", 'T', true),
    )),
    Tabla("archivo_anexo", listOf(
        Columna("id", 'T', false),
        Columna("tarea_id", 'T', false),
        Columna("nombre", 'T', false),
        Columna("mime", 'T', false),
        Columna("tamano", 'I', false),
    )),
    Tabla("fragmento_de_anexo", listOf(
        Columna("archivo_id", 'T', false),
        Columna("posicion", 'I', false),
        Columna("datos", 'B', false),
    )),
    Tabla("anexo_de_tarea", listOf(
        Columna("tarea_id", 'T', false),
        Columna("posicion", 'I', false),
        Columna("tipo", 'T', false),
        Columna("titulo", 'T', true),
        Columna("nombre_archivo", 'T', true),
        Columna("url", 'T', true),
        Columna("tamano_bytes", 'I', false),
        Columna("archivo_id", 'T', true),
    )),
)

// Extensión autenticada del contenido lógico: los respaldos antiguos terminan antes de estas tablas.
internal val tablasProgresoMemoria = listOf(
    Tabla("memoria_exploracion", listOf(Columna("contenido_id", 'T', false), Columna("tipo", 'T', false), Columna("primera_vez", 'I', false), Columna("ultima_vez", 'I', false))),
    Tabla("memoria_marcador", listOf(Columna("contenido_id", 'T', false), Columna("tipo", 'T', false), Columna("creado", 'I', false))),
    Tabla("memoria_intento", listOf(Columna("intento_id", 'T', false), Columna("actividad_id", 'T', false), Columna("realizado", 'I', false), Columna("aciertos", 'I', false), Columna("total", 'I', false))),
    Tabla("memoria_sello", listOf(Columna("sello_id", 'T', false), Columna("obtenido", 'I', false))),
)
internal val tablasRespaldo = tablasRespaldoOriginales + tablasProgresoMemoria
