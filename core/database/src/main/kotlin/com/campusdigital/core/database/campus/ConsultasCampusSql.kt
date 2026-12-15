package com.campusdigital.core.database.campus

import com.campusdigital.core.common.texto.NormalizadorDeBusqueda
import com.campusdigital.core.model.campus.CategoriaCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.ZonaCampus

/**
 * Construye consultas SQL y filtros sobre el esquema precargado `campus.db`
 * (`edificios` + `edificios_fts`, plan 11.4 y 12.3).
 */
object ConsultasCampusSql {
    private val SEPARADOR_ESPACIOS = Regex("\\s+")

    /**
     * Convierte una búsqueda de usuario (posiblemente con tildes o signos) en
     * expresión segura `FTS4 MATCH` con prefijos (`agora*`, `sistemas*`).
     */
    fun expresionFts(consulta: String): String? {
        val normalizada = NormalizadorDeBusqueda.normalizar(consulta.take(160))
        if (normalizada.isBlank()) return null
        val terminos = normalizada.split(SEPARADOR_ESPACIOS).filter { it.isNotBlank() }.distinct()
        if (terminos.isEmpty()) return null
        return terminos.joinToString(" AND ") { "\"$it*\"" }
    }

    fun sqlConsulta(
        tieneFts: Boolean,
        zona: ZonaCampus?,
        estado: EstadoEdificio?,
        categoria: CategoriaCampus?,
        ocultarProyectados: Boolean,
    ): Pair<String, List<String>> {
        val selects =
            "SELECT e.codigo, e.zona, e.nombre_zona, e.numero, e.nomenclatura_previa, " +
                "e.nombre_completo, e.edificio_principal, e.nombre_propio, e.estado, " +
                "e.estado_carpetas, e.categorias, e.dependencias, e.dependencias_leyenda, " +
                "e.descripcion, e.latitud, e.longitud, e.precision_geo, e.metodo_geo, e.fuentes " +
                "FROM edificios e"
        val condiciones = mutableListOf<String>()
        val args = mutableListOf<String>()
        if (tieneFts) {
            condiciones += "e.codigo IN (SELECT codigo FROM edificios_fts WHERE contenido_norm MATCH ?)"
        }
        if (zona != null) {
            condiciones += "e.zona = ?"
            args += zona.clave
        }
        if (ocultarProyectados || estado == EstadoEdificio.EXISTENTE) {
            condiciones += "e.estado = ? AND e.estado_carpetas = ?"
            args += EstadoEdificio.EXISTENTE.clave
            args += EstadoEdificio.EXISTENTE.clave
        }
        if (estado == EstadoEdificio.PROYECTADO) {
            condiciones += "(e.estado = ? OR e.estado_carpetas = ?)"
            args += EstadoEdificio.PROYECTADO.clave
            args += EstadoEdificio.PROYECTADO.clave
        }
        if (categoria != null) {
            condiciones += "instr(',' || e.categorias || ',', ?) > 0"
            args += ",${categoria.clave},"
        }
        val where = if (condiciones.isEmpty()) "" else " WHERE ${condiciones.joinToString(" AND ")}"
        return "$selects$where ORDER BY e.zona, e.numero, e.codigo" to args
    }
}

