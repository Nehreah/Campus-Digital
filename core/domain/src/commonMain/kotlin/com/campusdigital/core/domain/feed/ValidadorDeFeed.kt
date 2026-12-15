package com.campusdigital.core.domain.feed

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.ValidadorDeUrl

/**
 * Valida las reglas de negocio del feed firmado (plan 8.10 y 9.1).
 *
 * Comprueba versión de esquema, monotonicidad frente a la última versión
 * guardada, caducidad, enlaces `https://`, metadatos de imagen y la regla de
 * «nunca datos personales» (sin correos ni teléfonos en los textos).
 */
object ValidadorDeFeed {
    const val TITULO_MAXIMO = 140
    const val RESUMEN_MAXIMO = 400
    const val CUERPO_MAXIMO = 8_000
    const val KID_MAXIMO = 64
    const val DIMENSION_IMAGEN_MAXIMA = 4096

    private val PATRON_KID = Regex("^[A-Za-z0-9._-]+$")
    private val PATRON_ID = Regex("^[A-Za-z0-9._:-]{1,80}$")
    private val PATRON_SHA256 = Regex("^[0-9a-f]{64}$")
    private val PATRON_ARCHIVO_IMAGEN = Regex("^(?:feed/)?img/[0-9a-f]{64}\\.webp$")
    private val PATRON_CORREO = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val PATRON_TELEFONO =
        Regex(
            "(?<!\\d)(?:\\+[1-9][\\d\\s().-]{6,16}\\d|" +
                "\\(?\\d{3}\\)?[\\s.-]\\d{3}[\\s.-]\\d{4}|3\\d{9})(?!\\d)",
        )

    fun validar(
        feed: FeedFirmado,
        versionGuardada: Long? = null,
        ahoraEpochSeg: Long,
        permitirExpiradoGuardado: Boolean = false,
    ): Resultado<FeedFirmado> {
        val error =
            validarCabecera(feed, versionGuardada, ahoraEpochSeg, permitirExpiradoGuardado)
                ?: validarEntradas(feed.entradas)
        return if (error == null) Resultado.Exito(feed) else Resultado.Fallo(error)
    }

    /** Devuelve solo las entradas que no han superado su fecha de vencimiento. */
    fun filtrarVigentes(
        feed: FeedFirmado,
        ahoraEpochSeg: Long,
    ): List<EntradaFeed> =
        if (feed.expiraEpochSeg != null && ahoraEpochSeg >= feed.expiraEpochSeg) emptyList()
        else feed.entradas.filter { it.venceEpochSeg == null || ahoraEpochSeg < it.venceEpochSeg }

    private fun validarCabecera(
        feed: FeedFirmado,
        versionGuardada: Long?,
        ahoraEpochSeg: Long,
        permitirExpiradoGuardado: Boolean,
    ): ErrorDeOperacion? =
        when {
            feed.schema != SCHEMA_FEED_V1 -> error("feed_schema_no_soportado", "Versión de esquema no soportada.")
            feed.version < 1 -> error("feed_version_invalida", "La versión del feed debe ser positiva.")
            versionGuardada != null && feed.version <= versionGuardada ->
                error("feed_version_no_monotona", "El feed recibido no supera la versión ya guardada.")
            feed.kid.isBlank() || feed.kid.length > KID_MAXIMO || !PATRON_KID.matches(feed.kid) ->
                error("feed_kid_invalido", "El identificador de clave del feed no es válido.")
            feed.expiraEpochSeg != null && feed.expiraEpochSeg <= feed.generadoEpochSeg ->
                error("feed_caducidad_invalida", "La caducidad debe ser posterior a la generación.")
            !permitirExpiradoGuardado && feed.expiraEpochSeg != null && ahoraEpochSeg >= feed.expiraEpochSeg ->
                error("feed_expirado", "El feed recibido está vencido.")
            feed.entradas.size > MAXIMO_ENTRADAS_FEED ->
                error("feed_demasiadas_entradas", "El feed supera el límite de $MAXIMO_ENTRADAS_FEED entradas.")
            else -> null
        }

    private fun validarEntradas(entradas: List<EntradaFeed>): ErrorDeOperacion? {
        val ids = HashSet<String>(entradas.size)
        entradas.forEach { entrada ->
            if (!PATRON_ID.matches(entrada.id)) {
                return error("entrada_id_invalido", "Identificador de entrada inválido.")
            }
            if (!ids.add(entrada.id)) {
                return error("entrada_id_duplicado", "Hay identificadores de entrada repetidos.")
            }
            val errorEntrada = validarTextosEntrada(entrada) ?: validarImagenYFechas(entrada)
            if (errorEntrada != null) return errorEntrada
        }
        return null
    }

    private fun validarTextosEntrada(entrada: EntradaFeed): ErrorDeOperacion? =
        when {
            entrada.titulo.isBlank() || entrada.titulo.length > TITULO_MAXIMO ->
                error("entrada_titulo_invalido", "El título de una entrada no cumple la longitud.")
            entrada.resumen.isBlank() || entrada.resumen.length > RESUMEN_MAXIMO ->
                error("entrada_resumen_invalido", "El resumen de una entrada no cumple la longitud.")
            entrada.cuerpo != null && (entrada.cuerpo.isBlank() || entrada.cuerpo.length > CUERPO_MAXIMO) ->
                error("entrada_cuerpo_invalido", "El cuerpo de una entrada no es válido.")
            contieneDatosPersonales(entrada) ->
                error("entrada_datos_personales", "El feed no puede contener correos ni teléfonos.")
            else -> null
        }

    private fun validarImagenYFechas(entrada: EntradaFeed): ErrorDeOperacion? {
        val enlace = entrada.enlace
        val vence = entrada.venceEpochSeg
        return when {
            enlace != null && (enlace.isBlank() || ValidadorDeUrl.validar(enlace) != null) ->
                error("entrada_enlace_invalido", "El enlace del feed debe usar https:// válido.")
            vence != null && vence <= entrada.publicadoEpochSeg ->
                error("entrada_vencimiento_invalido", "El vencimiento debe ser posterior a la publicación.")
            entrada.imagen != null -> validarImagen(entrada.imagen)
            else -> null
        }
    }

    private fun validarImagen(imagen: ImagenFeed): ErrorDeOperacion? =
        when {
            !PATRON_ARCHIVO_IMAGEN.matches(imagen.archivo) ->
                error("imagen_ruta_invalida", "La ruta de la imagen debe ser WebP bajo img/.")
            !PATRON_SHA256.matches(imagen.sha256) ->
                error("imagen_hash_invalido", "El SHA-256 de la imagen no es válido.")
            !imagen.archivo.endsWith("${imagen.sha256}.webp") ->
                error("imagen_hash_no_coincide", "El nombre de archivo debe coincidir con su SHA-256.")
            imagen.bytes !in 1..TAMANO_MAXIMO_IMAGEN_BYTES ->
                error("imagen_tamano_invalido", "La imagen supera el máximo de 300 KB.")
            imagen.ancho !in 1..DIMENSION_IMAGEN_MAXIMA || imagen.alto !in 1..DIMENSION_IMAGEN_MAXIMA ->
                error("imagen_dimension_invalida", "Las dimensiones de la imagen no son válidas.")
            imagen.alt.isBlank() || imagen.atribucion.isBlank() ->
                error("imagen_accesibilidad_faltante", "Toda imagen requiere texto alternativo y atribución.")
            else -> null
        }

    private fun contieneDatosPersonales(entrada: EntradaFeed): Boolean {
        val textos = listOfNotNull(entrada.titulo, entrada.resumen, entrada.cuerpo)
        return textos.any { texto ->
            PATRON_CORREO.containsMatchIn(texto) || PATRON_TELEFONO.containsMatchIn(texto)
        }
    }

    private fun error(
        codigo: String,
        mensaje: String,
    ): ErrorDeOperacion = ErrorDeOperacion(codigo = codigo, mensaje = mensaje)
}
