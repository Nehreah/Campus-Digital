package com.campusdigital.tools.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.horario.AnalizadorDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.createDirectories
import kotlin.io.path.readText
import kotlin.io.path.writeBytes
import kotlin.io.path.writeText

private const val VERSION_DEL_ESQUEMA = 1
private const val TABLA = "bloques.json"
private const val MANIFIESTO = "manifiesto.json"
private val CODIGO = Regex("[0-9]+[MC]")
private val GRUPO = Regex("[0-9]+")
private val ORDEN = compareBy<BloqueHorario>({ it.codigo }, { it.grupo }, { it.dia }, { it.inicio })

fun main(argumentos: Array<String>) {
    require(argumentos.size == 2) { "Uso: generarHorario <json del SIRA> <directorio de salida>" }
    val informe = generarHorario(Path.of(argumentos[0]).readText(), Path.of(argumentos[1]))
    println(
        "Horario ${informe.periodo}: ${informe.filas} filas, ${informe.asignaturas} asignaturas, " +
            "${informe.grupos} grupos y ${informe.edificios} edificios.",
    )
}

internal data class InformeDeHorario(
    val periodo: String,
    val filas: Int,
    val asignaturas: Int,
    val grupos: Int,
    val edificios: Int,
)

internal fun generarHorario(
    entrada: String,
    destino: Path,
): InformeDeHorario {
    val bloques =
        when (val resultado = AnalizadorDeHorario.analizar(entrada)) {
            is Resultado.Exito -> resultado.valor
            is Resultado.Fallo -> throw IllegalArgumentException(resultado.error.mensaje)
        }
    validarClaves(bloques)
    val periodo = bloques.first().periodo
    val informe = informeDe(periodo, bloques)
    val tabla =
        buildJsonArray {
            bloques.sortedWith(ORDEN).forEach { add(it.filaNormalizada()) }
        }
    val bytes = "$tabla\n".encodeToByteArray()
    val sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes))
    val carpeta = destino.resolve("horarios").resolve(periodo.clave).createDirectories()
    carpeta.resolve(TABLA).writeBytes(bytes)
    carpeta.resolve(MANIFIESTO).writeText("${manifiesto(periodo, informe, sha256)}\n")
    return informe
}

private fun validarClaves(bloques: List<BloqueHorario>) {
    val claves = mutableSetOf<String>()
    bloques.forEachIndexed { indice, bloque ->
        require(CODIGO.matches(bloque.codigo)) { "Fila ${indice + 1}: código de asignatura inválido." }
        require(GRUPO.matches(bloque.grupo)) { "Fila ${indice + 1}: grupo inválido." }
        val clave = "${bloque.codigo}/${bloque.grupo}/${bloque.dia?.name.orEmpty()}/${bloque.inicio ?: ""}"
        require(claves.add(clave)) { "Fila ${indice + 1}: la clave del bloque está repetida ($clave)." }
    }
}

private fun informeDe(
    periodo: PeriodoAcademico,
    bloques: List<BloqueHorario>,
): InformeDeHorario =
    InformeDeHorario(
        periodo = periodo.clave,
        filas = bloques.size,
        asignaturas = bloques.map { it.codigo }.distinct().size,
        grupos = bloques.map { it.codigo to it.grupo }.distinct().size,
        edificios = bloques.mapNotNull { it.edificio }.distinct().size,
    )

private fun BloqueHorario.filaNormalizada(): JsonObject =
    buildJsonObject {
        put("codigo", codigo)
        put("grupo", grupo)
        put("asignatura", asignatura)
        put("dia", dia?.name)
        put("inicio", inicio)
        put("fin", fin)
        put("edificio", edificio)
        put("aula", aula)
        put("tipo", tipo.name)
    }

private fun manifiesto(
    periodo: PeriodoAcademico,
    informe: InformeDeHorario,
    sha256: String,
): JsonObject =
    buildJsonObject {
        put("esquema", VERSION_DEL_ESQUEMA)
        put("periodo", periodo.clave)
        put("anioInicio", periodo.anioInicio)
        put("mesInicio", periodo.mesInicio.numero)
        put("anioFin", periodo.anioFin)
        put("mesFin", periodo.mesFin.numero)
        put("tabla", TABLA)
        put("sha256", sha256)
        put("filas", informe.filas)
        put("asignaturas", informe.asignaturas)
        put("grupos", informe.grupos)
        put("edificios", informe.edificios)
    }
