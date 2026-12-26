package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.AnalizadorDePeriodo
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Lee las filas de un solo periodo del JSON plano del SIRA (plan 8.6). */
object AnalizadorDeHorario {
    private val HORAS = Regex("""(\d{1,2})\s*[-–]\s*(\d{1,2})""")
    private const val HORA_MAXIMA = 23
    private const val HORAS_DE_PRACTICA = 8

    private val DIAS =
        mapOf(
            "LUN" to DiaDeHorario.LUNES,
            "MAR" to DiaDeHorario.MARTES,
            "MIE" to DiaDeHorario.MIERCOLES,
            "MIÉ" to DiaDeHorario.MIERCOLES,
            "JUE" to DiaDeHorario.JUEVES,
            "VIE" to DiaDeHorario.VIERNES,
            "SAB" to DiaDeHorario.SABADO,
            "SÁB" to DiaDeHorario.SABADO,
        )

    fun analizar(texto: String): Resultado<List<BloqueHorario>> {
        val filas = leerLista(texto)
        if (filas.isNullOrEmpty()) {
            return fallo("horario_json_invalido", "El horario debe ser una lista JSON con al menos una fila.")
        }

        val bloques = ArrayList<BloqueHorario>(filas.size)
        filas.forEachIndexed { indice, elemento ->
            val bloque =
                try {
                    val fila = elemento as? JsonObject ?: throw FilaInvalida("Se esperaba un objeto.")
                    leerFila(JsonObject(fila.mapKeys { normalizarNfc(it.key) }))
                } catch (error: FilaInvalida) {
                    return fallo("horario_fila_invalida", "Fila ${indice + 1}: ${error.message}")
                }
            bloques += bloque
        }
        val periodoMasReciente = bloques.maxOfWith(ORDEN_PERIODO) { it.periodo }
        return Resultado.Exito(bloques.filter { it.periodo == periodoMasReciente })
    }

    private val ORDEN_PERIODO =
        compareBy<PeriodoAcademico>(
            { it.anioInicio },
            { it.mesInicio.numero },
            { it.anioFin },
            { it.mesFin.numero },
        )

    private fun leerLista(texto: String): JsonArray? =
        try {
            Json.parseToJsonElement(texto.removePrefix("\uFEFF")) as? JsonArray
        } catch (_: SerializationException) {
            null
        }

    private fun leerFila(fila: JsonObject): BloqueHorario {
        val periodo =
            when (val resultado = AnalizadorDePeriodo.analizar(fila.texto("Periodo"))) {
                is Resultado.Exito -> resultado.valor
                is Resultado.Fallo -> throw FilaInvalida(resultado.error.mensaje)
            }
        val dia = leerDia(fila.texto("Día", "Dia"))
        val horas = leerHoras(fila.texto("Hora"))
        if ((dia == null) != (horas == null)) throw FilaInvalida("Día y Hora deben aparecer juntos.")
        val (edificio, aula) = leerEspacio(fila.texto("Espacio"))
        return BloqueHorario(
            periodo = periodo,
            codigo = fila.obligatorio("Código", "Codigo").uppercase(),
            grupo = fila.obligatorio("Grupo"),
            asignatura = fila.obligatorio("Asignatura"),
            dia = dia,
            inicio = horas?.first,
            fin = horas?.second,
            edificio = edificio,
            aula = aula,
            tipo = tipoDeBloque(horas),
        )
    }

    private fun leerDia(texto: String): DiaDeHorario? {
        if (texto.sinDato()) return null
        return DIAS[texto.uppercase()] ?: throw FilaInvalida("Día no reconocido.")
    }

    private fun leerHoras(texto: String): Pair<Int, Int>? {
        if (texto.sinDato()) return null
        val (desde, hasta) =
            HORAS.matchEntire(texto)?.destructured ?: throw FilaInvalida("Hora no tiene formato inicio-fin.")
        val inicio = desde.toInt()
        val fin = hasta.toInt()
        if (fin > HORA_MAXIMA || inicio >= fin) throw FilaInvalida("La hora debe ser un rango ascendente de 0 a 23.")
        return inicio to fin
    }

    private fun leerEspacio(texto: String): Pair<String?, String?> {
        if (texto.sinDato() || texto.equals("Sin espacio", ignoreCase = true)) return null to null
        val espacio = texto.split('-', limit = 2).map(String::trim)
        if (espacio.size != 2 || espacio.any(String::isEmpty)) {
            throw FilaInvalida("Espacio no tiene formato edificio-aula.")
        }
        return espacio[0].uppercase() to espacio[1]
    }

    private fun tipoDeBloque(horas: Pair<Int, Int>?): TipoDeBloqueHorario =
        when {
            horas == null -> TipoDeBloqueHorario.SIN_HORARIO
            horas.second - horas.first >= HORAS_DE_PRACTICA -> TipoDeBloqueHorario.PRACTICA
            else -> TipoDeBloqueHorario.AULA
        }
}

private class FilaInvalida(
    mensaje: String,
) : IllegalArgumentException(mensaje)

private fun JsonObject.obligatorio(
    nombre: String,
    variante: String? = null,
): String = texto(nombre, variante).ifBlank { throw FilaInvalida("$nombre no puede estar vacío.") }

private fun JsonObject.texto(
    nombre: String,
    variante: String? = null,
): String {
    val campo = (get(nombre) ?: variante?.let(::get)) as? JsonPrimitive
    if (campo == null || !campo.isString) throw FilaInvalida("$nombre debe ser texto.")
    return normalizarNfc(campo.content.trim())
}

private fun String.sinDato(): Boolean = this in setOf("", "—", "–", "-")

private fun fallo(
    codigo: String,
    mensaje: String,
): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
