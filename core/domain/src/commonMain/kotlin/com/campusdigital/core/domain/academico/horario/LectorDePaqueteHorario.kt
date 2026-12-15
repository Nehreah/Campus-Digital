package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/** Paquete de horario generado en el build (plan 6.2 y 6.4). */
data class PaqueteDeHorario(
    val periodo: PeriodoAcademico,
    val bloques: List<BloqueHorario>,
    val sha256: String? = null,
    val version: Long = 1L,
)

/**
 * Lee la tabla normalizada y el manifiesto que genera `:app:generarHorario`.
 *
 * El paquete es de un solo periodo y no guarda el texto original del SIRA: la
 * pantalla recibe bloques ya separados en edificio, aula, día y horas.
 */
object LectorDePaqueteHorario {
    private const val ESQUEMA_ACTUAL = 1

    fun leer(
        manifiesto: String,
        tabla: String,
    ): Resultado<PaqueteDeHorario> =
        try {
            Resultado.Exito(leerPaquete(manifiesto, tabla))
        } catch (error: PaqueteInvalido) {
            fallo(error.message.orEmpty())
        } catch (_: SerializationException) {
            fallo("El paquete del horario no es un JSON válido.")
        } catch (_: IllegalArgumentException) {
            fallo("El paquete del horario no es un JSON válido.")
        }

    private fun leerPaquete(
        manifiesto: String,
        tabla: String,
    ): PaqueteDeHorario {
        val datos = leerManifiesto(objetoDe(manifiesto, "El manifiesto"))
        val filas = listaDe(tabla)
        exigir(filas.isNotEmpty(), "La tabla del horario está vacía.")
        val bloques =
            filas.mapIndexed { indice, elemento ->
                try {
                    leerBloque(elemento, datos.periodo)
                } catch (error: PaqueteInvalido) {
                    throw PaqueteInvalido("Fila ${indice + 1}: ${error.message}", error)
                }
            }
        return PaqueteDeHorario(
            periodo = datos.periodo,
            bloques = bloques,
            sha256 = datos.sha256,
            version = datos.version,
        )
    }

    private fun leerManifiesto(manifiesto: JsonObject): DatosDelManifiesto {
        exigir(manifiesto.entero("esquema") == ESQUEMA_ACTUAL, "Versión de esquema no soportada.")
        val anioInicio = manifiesto.entero("anioInicio")
        val anioFin = manifiesto.entero("anioFin")
        val mesInicio = MesAcademico.desdeNumero(manifiesto.entero("mesInicio"))
        val mesFin = MesAcademico.desdeNumero(manifiesto.entero("mesFin"))
        exigir(mesInicio != null && mesFin != null, "Mes del periodo no reconocido.")
        val periodo = PeriodoAcademico(anioInicio, requireNotNull(mesInicio), anioFin, requireNotNull(mesFin))
        exigir(
            manifiesto.texto("periodo") == periodo.clave,
            "El periodo del manifiesto no coincide con sus fechas.",
        )
        val version = manifiesto.largoOpcional("version") ?: 1L
        exigir(version >= 1L, "La versión del paquete debe ser positiva.")
        val sha256 = manifiesto.textoOpcional("sha256")?.lowercase()
        return DatosDelManifiesto(periodo = periodo, sha256 = sha256, version = version)
    }

    private fun leerBloque(
        elemento: JsonElement,
        periodo: PeriodoAcademico,
    ): BloqueHorario {
        val fila = elemento as? JsonObject ?: throw PaqueteInvalido("Se esperaba un objeto.")
        val tipo = enumDe<TipoDeBloqueHorario>("Tipo de bloque", fila.texto("tipo"))
        val dia = fila.textoOpcional("dia")?.let { texto -> enumDe<DiaDeHorario>("Día", texto) }
        val inicio = fila.enteroOpcional("inicio")
        val fin = fila.enteroOpcional("fin")
        validarHoras(tipo, dia, inicio, fin)
        return BloqueHorario(
            periodo = periodo,
            codigo = fila.obligatorio("codigo"),
            grupo = fila.obligatorio("grupo"),
            asignatura = fila.obligatorio("asignatura"),
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = fila.textoOpcional("edificio"),
            aula = fila.textoOpcional("aula"),
            tipo = tipo,
        )
    }

    private fun validarHoras(
        tipo: TipoDeBloqueHorario,
        dia: DiaDeHorario?,
        inicio: Int?,
        fin: Int?,
    ) {
        if (tipo == TipoDeBloqueHorario.SIN_HORARIO) {
            exigir(dia == null && inicio == null && fin == null, "Un bloque sin horario no puede tener día ni horas.")
            return
        }
        exigir(dia != null && inicio != null && fin != null, "El bloque necesita día, inicio y fin.")
        val desde = requireNotNull(inicio)
        val hasta = requireNotNull(fin)
        exigir(desde >= 0 && hasta <= 24 && desde < hasta, "Las horas deben ser un rango ascendente dentro del día.")
    }

    private fun objetoDe(
        texto: String,
        nombre: String,
    ): JsonObject =
        Json.parseToJsonElement(texto.removePrefix("\uFEFF")) as? JsonObject
            ?: throw PaqueteInvalido("$nombre debe ser un objeto JSON.")

    private fun listaDe(texto: String): JsonArray =
        Json.parseToJsonElement(texto.removePrefix("\uFEFF")) as? JsonArray
            ?: throw PaqueteInvalido("La tabla debe ser una lista JSON.")

    private fun fallo(mensaje: String): Resultado.Fallo =
        Resultado.Fallo(ErrorDeOperacion("horario_paquete_invalido", mensaje))

    private data class DatosDelManifiesto(
        val periodo: PeriodoAcademico,
        val sha256: String?,
        val version: Long,
    )
}

private class PaqueteInvalido(
    mensaje: String,
    causa: Throwable? = null,
) : IllegalArgumentException(mensaje, causa)

private fun exigir(
    condicion: Boolean,
    mensaje: String,
) {
    if (!condicion) throw PaqueteInvalido(mensaje)
}

private inline fun <reified T : Enum<T>> enumDe(
    nombre: String,
    texto: String,
): T {
    val valor = enumValues<T>().firstOrNull { it.name == texto }
    if (valor == null) throw PaqueteInvalido("$nombre no reconocido.")
    return valor
}

private fun JsonObject.texto(nombre: String): String =
    (get(nombre) as? JsonPrimitive)
        ?.takeIf(JsonPrimitive::isString)
        ?.content
        ?.trim()
        ?.takeIf(String::isNotEmpty)
        ?: throw PaqueteInvalido("$nombre debe ser texto no vacío.")

private fun JsonObject.textoOpcional(nombre: String): String? {
    val campo = get(nombre) ?: return null
    if (campo is JsonNull) return null
    val primitivo = campo as? JsonPrimitive ?: throw PaqueteInvalido("$nombre debe ser texto.")
    if (!primitivo.isString) throw PaqueteInvalido("$nombre debe ser texto.")
    return primitivo.content.trim().takeIf(String::isNotEmpty)
}

private fun JsonObject.entero(nombre: String): Int =
    (get(nombre) as? JsonPrimitive)?.intOrNull
        ?: throw PaqueteInvalido("$nombre debe ser un número entero.")

private fun JsonObject.enteroOpcional(nombre: String): Int? {
    val campo = get(nombre) ?: return null
    if (campo is JsonNull) return null
    val primitivo = campo as? JsonPrimitive ?: throw PaqueteInvalido("$nombre debe ser un número entero.")
    return primitivo.intOrNull ?: throw PaqueteInvalido("$nombre debe ser un número entero.")
}

private fun JsonObject.largoOpcional(nombre: String): Long? {
    val campo = get(nombre) ?: return null
    if (campo is JsonNull) return null
    val primitivo = campo as? JsonPrimitive ?: throw PaqueteInvalido("$nombre debe ser un número entero.")
    return primitivo.longOrNull ?: throw PaqueteInvalido("$nombre debe ser un número entero.")
}

private fun JsonObject.obligatorio(nombre: String): String {
    val campo = get(nombre) as? JsonPrimitive
    if (campo == null || !campo.isString) throw PaqueteInvalido("$nombre debe ser texto.")
    return campo.content.trim().ifBlank { throw PaqueteInvalido("$nombre no puede estar vacío.") }
}
