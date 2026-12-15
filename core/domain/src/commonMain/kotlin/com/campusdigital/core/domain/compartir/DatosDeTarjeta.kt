package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil

/**
 * Datos que viajan por Bluetooth al compartir la tarjeta (plan 8.3 y 8.9).
 *
 * Solo contiene los campos con el interruptor activo. El nombre y el semestre
 * siempre viajan; el resto se omite cuando está vacío o apagado. Los
 * compañeros de tareas nunca forman parte de este mensaje.
 */
data class DatosDeTarjeta(
    val nombre: String,
    val apellido: String? = null,
    val carrera: String? = null,
    val codigo: String? = null,
    val correo: String? = null,
    val telefono: String? = null,
    val youtube: String? = null,
    val github: String? = null,
    val paginaWeb: String? = null,
    val semestre: Int,
) {
    /**
     * Codifica los datos en un formato binario estable y acotado.
     *
     * Cabecera `CDT1`, seguida de campos `[id][largo en 2 bytes][UTF-8]` y un
     * cierre con id 0. No se usa JSON para no depender de un plugin de
     * serialización y para que el receptor pueda rechazar tamaños y campos
     * desconocidos antes de interpretar nada.
     */
    fun aBytes(): ByteArray {
        val campos =
            buildList {
                add(CAMPO_NOMBRE to nombre)
                apellido?.let { add(CAMPO_APELLIDO to it) }
                carrera?.let { add(CAMPO_CARRERA to it) }
                codigo?.let { add(CAMPO_CODIGO to it) }
                correo?.let { add(CAMPO_CORREO to it) }
                telefono?.let { add(CAMPO_TELEFONO to it) }
                youtube?.let { add(CAMPO_YOUTUBE to it) }
                github?.let { add(CAMPO_GITHUB to it) }
                paginaWeb?.let { add(CAMPO_PAGINA_WEB to it) }
                add(CAMPO_SEMESTRE to semestre.toString())
            }
        val codificados = campos.map { (id, texto) -> id to texto.encodeToByteArray() }
        val tamano = CABECERA.size + codificados.sumOf { 1 + 2 + it.second.size } + 1
        val salida = ByteArray(tamano)
        CABECERA.copyInto(salida)
        var posicion = CABECERA.size
        codificados.forEach { (id, contenido) ->
            salida[posicion++] = id.toByte()
            salida[posicion++] = (contenido.size ushr 8).toByte()
            salida[posicion++] = contenido.size.toByte()
            contenido.copyInto(salida, posicion)
            posicion += contenido.size
        }
        salida[posicion] = 0
        return salida
    }

    companion object {
        /** Interpreta los bytes recibidos y valida versión, tamaños y campos. */
        fun desdeBytes(bytes: ByteArray): Resultado<DatosDeTarjeta> {
            if (bytes.size > MAXIMO_DE_MENSAJE) return fallo("mensaje_demasiado_grande")
            val campos = leerCampos(bytes)
            if (campos is Resultado.Fallo) return campos
            return construir((campos as Resultado.Exito).valor)
        }

        private fun leerCampos(bytes: ByteArray): Resultado<Map<Int, String>> {
            if (bytes.size <= CABECERA.size || !bytes.copyOfRange(0, CABECERA.size).contentEquals(CABECERA)) {
                return fallo("cabecera_invalida")
            }
            val campos = linkedMapOf<Int, String>()
            var posicion = CABECERA.size
            var error: ErrorDeOperacion? = null
            while (posicion < bytes.size && error == null) {
                val id = bytes[posicion++].toInt() and 0xFF
                if (id == CAMPO_FIN) break
                val lectura = leerCampo(bytes, id, posicion, campos)
                when (lectura) {
                    is Resultado.Fallo -> error = lectura.error
                    is Resultado.Exito -> {
                        campos[id] = lectura.valor.first
                        posicion = lectura.valor.second
                    }
                }
            }
            return when {
                error != null -> Resultado.Fallo(error)
                posicion != bytes.size -> fallo("bytes_sobrantes")
                CAMPO_NOMBRE !in campos -> fallo("sin_nombre")
                CAMPO_SEMESTRE !in campos -> fallo("sin_semestre")
                else -> Resultado.Exito(campos)
            }
        }

        private fun leerCampo(
            bytes: ByteArray,
            id: Int,
            posicion: Int,
            campos: Map<Int, String>,
        ): Resultado<Pair<String, Int>> {
            val errorValidacion =
                when {
                    id !in CAMPOS_VALIDOS -> errorDe("campo_desconocido")
                    id in campos -> errorDe("campo_duplicado")
                    campos.size >= CAMPOS_VALIDOS.size -> errorDe("demasiados_campos")
                    posicion + 2 > bytes.size -> errorDe("mensaje_truncado")
                    else -> null
                }
            if (errorValidacion != null) return Resultado.Fallo(errorValidacion)

            val largo = ((bytes[posicion].toInt() and 0xFF) shl 8) or (bytes[posicion + 1].toInt() and 0xFF)
            val inicio = posicion + 2
            if (inicio + largo > bytes.size) return fallo("mensaje_truncado")

            val texto =
                try {
                    bytes.decodeToString(inicio, inicio + largo, throwOnInvalidSequence = true)
                } catch (_: CharacterCodingException) {
                    return fallo("texto_invalido")
                }
            return if (texto.encodeToByteArray().size != largo) {
                fallo("texto_invalido")
            } else {
                Resultado.Exito(texto to (inicio + largo))
            }
        }

        private fun construir(campos: Map<Int, String>): Resultado<DatosDeTarjeta> {
            val nombre = campos.getValue(CAMPO_NOMBRE).trim()
            val semestre = campos.getValue(CAMPO_SEMESTRE).toIntOrNull() ?: return fallo("semestre_invalido")
            if (nombre.isBlank()) return fallo("sin_nombre")
            if (semestre !in 1..MAXIMO_DE_SEMESTRE) return fallo("semestre_invalido")
            val textos = campos.values.filter { it.encodeToByteArray().size > MAXIMO_DE_CAMPO }
            if (textos.isNotEmpty()) return fallo("campo_demasiado_largo")
            return Resultado.Exito(
                DatosDeTarjeta(
                    nombre = nombre,
                    apellido = campos[CAMPO_APELLIDO]?.trim()?.ifBlank { null },
                    carrera = campos[CAMPO_CARRERA]?.trim()?.ifBlank { null },
                    codigo = campos[CAMPO_CODIGO]?.trim()?.ifBlank { null },
                    correo = campos[CAMPO_CORREO]?.trim()?.ifBlank { null },
                    telefono = campos[CAMPO_TELEFONO]?.trim()?.ifBlank { null },
                    youtube = campos[CAMPO_YOUTUBE]?.trim()?.ifBlank { null },
                    github = campos[CAMPO_GITHUB]?.trim()?.ifBlank { null },
                    paginaWeb = campos[CAMPO_PAGINA_WEB]?.trim()?.ifBlank { null },
                    semestre = semestre,
                ),
            )
        }
    }
}

/**
 * Construye los datos compartidos respetando los interruptores de la tarjeta.
 *
 * El teléfono y el correo parten apagados. Los campos vacíos no se envían.
 */
fun datosDeTarjeta(perfil: Perfil): DatosDeTarjeta {
    val preferencias = perfil.tarjeta
    return DatosDeTarjeta(
        nombre = perfil.nombre.trim(),
        apellido = if (preferencias.mostrarApellido) textoOVacio(perfil.apellido) else null,
        carrera = if (preferencias.mostrarCarrera) textoOVacio(perfil.carrera) else null,
        codigo = if (preferencias.mostrarCodigo) textoOVacio(perfil.codigo) else null,
        correo = if (preferencias.mostrarCorreo) textoOVacio(perfil.correo) else null,
        telefono = if (preferencias.mostrarTelefono) textoOVacio(perfil.telefono) else null,
        youtube = if (preferencias.mostrarYoutube) textoOVacio(perfil.youtube) else null,
        github = if (preferencias.mostrarGithub) textoOVacio(perfil.github) else null,
        paginaWeb = if (preferencias.mostrarPaginaWeb) textoOVacio(perfil.paginaWeb) else null,
        semestre = perfil.semestre,
    )
}

private fun textoOVacio(valor: String): String? = valor.trim().ifBlank { null }

private fun errorDe(codigo: String): ErrorDeOperacion =
    ErrorDeOperacion(codigo = codigo, mensaje = "El mensaje de la tarjeta no es válido.")

private fun fallo(codigo: String): Resultado.Fallo = Resultado.Fallo(errorDe(codigo))

private val CABECERA = byteArrayOf('C'.code.toByte(), 'D'.code.toByte(), 'T'.code.toByte(), '1'.code.toByte())

private const val CAMPO_FIN = 0
private const val CAMPO_NOMBRE = 1
private const val CAMPO_APELLIDO = 2
private const val CAMPO_CARRERA = 3
private const val CAMPO_CODIGO = 4
private const val CAMPO_CORREO = 5
private const val CAMPO_TELEFONO = 6
private const val CAMPO_YOUTUBE = 7
private const val CAMPO_GITHUB = 8
private const val CAMPO_PAGINA_WEB = 9
private const val CAMPO_SEMESTRE = 10

private val CAMPOS_VALIDOS = setOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)

/** Tope del mensaje ya codificado; el protocolo cifrado usa el mismo límite. */
const val MAXIMO_DE_MENSAJE = 4096

/** Tope de cada campo de texto después de la codificación UTF-8. */
const val MAXIMO_DE_CAMPO = 200

/** Semestre máximo aceptado al recibir datos de otro teléfono. */
const val MAXIMO_DE_SEMESTRE = 100
