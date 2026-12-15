package com.campusdigital.tools.campus

import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.EstadoEdificio
import com.campusdigital.core.model.campus.ZonaCampus

/**
 * Informe de auditoría sobre las fuentes crudas del campus (plan 11.2):
 * verifica `95/36` frente a `88/43` (`B6`–`B12`), huecos de numeración como `D11`
 * y registros sin coordenadas.
 */
internal data class InformeCampus(
    val totalRegistros: Int,
    val existentesJson: Int,
    val proyectadosJson: Int,
    val existentesCarpetas: Int,
    val proyectadosCarpetas: Int,
    val divergenciasEstado: List<String>,
    val huecosNumeracion: List<String>,
    val sinCoordenadas: List<String>,
    val soloEnJson: Set<String>,
    val soloEnCsv: Set<String>,
    val soloEnCarpetas: Set<String>,
    val conteoPorZona: Map<String, Int>,
) {
    fun aMarkdown(): String =
        buildString {
            appendLine("# Informe de contenido del Campus Meléndez")
            appendLine()
            appendLine("- **Total de registros validados:** $totalRegistros")
            appendLine("- **Estado en JSON/CSV:** $existentesJson existentes / $proyectadosJson proyectados")
            appendLine(
                "- **Estado en carpetas (`[EXISTENTE]`/`[PROYECTADO]`):** " +
                    "$existentesCarpetas existentes / $proyectadosCarpetas proyectados",
            )
            appendLine(
                "- **Registros con estado divergente:** " +
                    if (divergenciasEstado.isEmpty()) "ninguno" else divergenciasEstado.joinToString(", "),
            )
            appendLine(
                "- **Huecos de numeración por zona:** " +
                    if (huecosNumeracion.isEmpty()) "ninguno" else huecosNumeracion.joinToString(", "),
            )
            appendLine("- **Registros sin coordenadas:** ${sinCoordenadas.size} (${sinCoordenadas.joinToString(", ")})")
            appendLine()
            appendLine("## Conteo por zona")
            conteoPorZona.forEach { (zona, total) ->
                appendLine("- Zona $zona: $total registro(s)")
            }
        }
}

/** Audita las fuentes del campus e identifica inconsistencias documentadas. */
internal object AuditorDeCampus {
    fun auditar(leidas: FuentesCampusLeidas): InformeCampus {
        val lista = leidas.edificios
        val existentesJson = lista.count { it.estado == EstadoEdificio.EXISTENTE }
        val proyectadosJson = lista.count { it.estado == EstadoEdificio.PROYECTADO }
        val existentesCarpetas = lista.count { it.estadoSegunCarpetas == EstadoEdificio.EXISTENTE }
        val proyectadosCarpetas = lista.count { it.estadoSegunCarpetas == EstadoEdificio.PROYECTADO }
        val divergencias =
            lista
                .filter { it.estado != it.estadoSegunCarpetas }
                .map { it.codigo }
        val huecos = detectarHuecos(lista)
        val sinCoords = lista.filter { it.ubicacion == null }.map { it.codigo }
        val conteoZona =
            ZonaCampus.entries.associate { zona ->
                zona.clave to lista.count { it.zona == zona }
            }
        return InformeCampus(
            totalRegistros = lista.size,
            existentesJson = existentesJson,
            proyectadosJson = proyectadosJson,
            existentesCarpetas = existentesCarpetas,
            proyectadosCarpetas = proyectadosCarpetas,
            divergenciasEstado = divergencias,
            huecosNumeracion = huecos,
            sinCoordenadas = sinCoords,
            soloEnJson = leidas.codigosJson - leidas.codigosCsv,
            soloEnCsv = leidas.codigosCsv - leidas.codigosJson,
            soloEnCarpetas = leidas.codigosCarpetas - leidas.codigosJson,
            conteoPorZona = conteoZona,
        )
    }

    private fun detectarHuecos(lista: List<EdificioCampus>): List<String> {
        val huecos = mutableListOf<String>()
        for (zona in ZonaCampus.entries) {
            val numeros = lista.filter { it.zona == zona }.map { it.numero }.toSet()
            val maximo = numeros.maxOrNull() ?: continue
            for (n in 1..maximo) {
                if (n !in numeros) huecos += "${zona.clave}$n"
            }
        }
        return huecos
    }
}
