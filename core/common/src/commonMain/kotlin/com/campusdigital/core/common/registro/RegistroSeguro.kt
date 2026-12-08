package com.campusdigital.core.common.registro

/** Nivel de severidad de un registro. */
enum class NivelRegistro { DEBUG, INFO, AVISO, ERROR }

/**
 * Recibe los registros ya saneados. Ninguna implementación debe volver a
 * procesar los valores: si llegan aquí, ya se comprobó que no son datos
 * personales.
 */
fun interface DestinoDeRegistro {
    fun registrar(
        nivel: NivelRegistro,
        evento: String,
        campos: Map<String, String>,
    )
}

/** Destino que descarta todo; sirve como valor por defecto. */
object DestinoDeRegistroNulo : DestinoDeRegistro {
    override fun registrar(
        nivel: NivelRegistro,
        evento: String,
        campos: Map<String, String>,
    ) = Unit
}

/** Sustituto de cualquier dato personal que intente pasar. */
const val VALOR_RECHAZADO: String = "«dato personal rechazado»"

/** Evento sustituido cuando el identificador en sí parecía un dato personal. */
const val EVENTO_RECHAZADO: String = "evento.rechazado"

/**
 * Claves que nunca escriben su valor: si la clave las contiene, se rechaza el
 * valor completo. La comprobación es por subcadena para que variantes como
 * `correoInstitucional`, `TELÉFONO` o `cedulaEstudiante` también caigan.
 *
 * El criterio es a propósito conservador («falla cerrado»): si una clave no es
 * claramente inofensiva, se rechaza.
 */
private val CLAVES_SENSIBLES =
    listOf(
        "correo",
        "email",
        "mail",
        "telefono",
        "celular",
        "direccion",
        "nombre",
        "apellido",
        "codigo",
        "cedula",
        "documento",
        "identificacion",
        "usuario",
        "clave",
        "password",
        "contrasena",
        "pin",
        "token",
        "secreto",
        "nota",
        "calificacion",
        "promedio",
    )

private val EXPRESION_CORREO =
    Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")

/** 7 cifras o más seguidas: teléfonos y cédulas colombianas. */
private val EXPRESION_CIFRAS = Regex("\\d{7,}")

private val ACENTOS =
    mapOf(
        'á' to 'a',
        'à' to 'a',
        'ä' to 'a',
        'é' to 'e',
        'è' to 'e',
        'ë' to 'e',
        'í' to 'i',
        'ì' to 'i',
        'ï' to 'i',
        'ó' to 'o',
        'ò' to 'o',
        'ö' to 'o',
        'ú' to 'u',
        'ù' to 'u',
        'ü' to 'u',
        'ñ' to 'n',
        'ç' to 'c',
    )

/**
 * Registro sin datos personales (plan 2.1).
 *
 * Recibe campos estructurados —no texto libre— y sanea cada valor antes de
 * entregarlo al [DestinoDeRegistro]: rechaza el valor si la clave parece
 * sensible o si el contenido parece un correo, un teléfono o una identificación.
 * Un campo rechazado no aborta el registro; solo deja de escribir el dato.
 *
 * El mensaje (`evento`) es un identificador estable en minúsculas, no una
 * frase con datos interpolados.
 */
class RegistroSeguro(
    private val destino: DestinoDeRegistro,
) {
    fun registrar(
        nivel: NivelRegistro,
        evento: String,
        campos: Map<String, Any?> = emptyMap(),
    ) {
        val eventoSaneado =
            if (esValorSensible(evento)) EVENTO_RECHAZADO else evento
        val camposSaneados = campos.mapValues { (clave, valor) -> sanar(clave, valor) }
        destino.registrar(nivel, eventoSaneado, camposSaneados)
    }

    private fun sanar(
        clave: String,
        valor: Any?,
    ): String {
        val texto = valor?.toString() ?: return "«sin valor»"
        return if (esClaveSensible(clave) || esValorSensible(texto)) {
            VALOR_RECHAZADO
        } else {
            texto
        }
    }

    companion object {
        /** `true` si la clave contiene un término personal o académico sensible. */
        fun esClaveSensible(clave: String): Boolean {
            val normal = normalizar(clave)
            return CLAVES_SENSIBLES.any { normal.contains(it) }
        }

        /** `true` si el texto parece un correo, un teléfono o una identificación. */
        fun esValorSensible(valor: String): Boolean =
            EXPRESION_CORREO.containsMatchIn(valor) ||
                EXPRESION_CIFRAS.containsMatchIn(valor)

        private fun normalizar(texto: String): String =
            texto
                .lowercase()
                .map { caracter -> ACENTOS[caracter] ?: caracter }
                .joinToString("")
                .filter { caracter -> caracter.isLetterOrDigit() }
    }
}
