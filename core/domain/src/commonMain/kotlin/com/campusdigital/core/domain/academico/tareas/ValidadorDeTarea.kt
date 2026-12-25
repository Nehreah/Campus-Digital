package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.ValidadorDeCorreo
import com.campusdigital.core.domain.perfil.ValidadorDeTelefono
import com.campusdigital.core.domain.perfil.ValidadorDeUrl
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.ModalidadDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea

/**
 * Valida una tarea antes de guardarla (plan 8.5.3).
 *
 * Los límites son los del plan: título de 120 caracteres, descripción de
 * 4 000, hasta 10 compañeros, peso de 0 a 100 y nota de 0,0 a 5,0. Los anexos
 * respetan 10 MB por archivo y 100 MB en total; los enlaces deben ser https.
 * Las tareas archivadas son de solo lectura: [TransicionesDeTarea] impide
 * cambiarlas y la fase 6.14 las saca del conteo de activas.
 */
object ValidadorDeTarea {
    const val TITULO_MAXIMO = 120
    const val DESCRIPCION_MAXIMA = 4000
    const val COMPANEROS_MAXIMOS = 10
    const val NOMBRE_COMPANERO_MAXIMO = 80
    const val PESO_MINIMO = 0
    const val PESO_MAXIMO = 100
    const val NOTA_MINIMA = 0.0
    const val NOTA_MAXIMA = 5.0
    const val TAMANO_MAXIMO_ANEXO_BYTES = 10L * 1024 * 1024
    const val TAMANO_TOTAL_ANEXOS_BYTES = 100L * 1024 * 1024

    fun validar(tarea: Tarea): Resultado<Tarea> {
        val error =
            validarIdentidad(tarea)
                ?: validarTexto(tarea)
                ?: validarFechas(tarea)
                ?: validarFechaDeRecordatorio(tarea)
                ?: validarValores(tarea)
                ?: validarModalidad(tarea)
                ?: validarCompaneros(tarea)
                ?: validarAnexos(tarea)
        return if (error == null) Resultado.Exito(tarea) else Resultado.Fallo(error)
    }

    private fun validarIdentidad(tarea: Tarea): ErrorDeOperacion? =
        if (tarea.id.isBlank()) error("id_vacio", "La tarea necesita un identificador.") else null

    private fun validarTexto(tarea: Tarea): ErrorDeOperacion? =
        when {
            tarea.titulo.isBlank() -> error("titulo_vacio", "Escribe un título para la tarea.")
            tarea.titulo.length > TITULO_MAXIMO ->
                error("titulo_largo", "El título no puede pasar de $TITULO_MAXIMO caracteres.")
            tarea.descripcion.length > DESCRIPCION_MAXIMA ->
                error("descripcion_larga", "La descripción no puede pasar de $DESCRIPCION_MAXIMA caracteres.")
            else -> null
        }

    private fun validarFechas(tarea: Tarea): ErrorDeOperacion? {
        val fechaReal = tarea.fechaEntregaReal
        return when {
            !FechaHoraIso.esValida(tarea.fechaEntrega) ->
                error("fecha_entrega_invalida", "La fecha de entrega no es válida.")
            tarea.estado == EstadoDeTarea.ENTREGADA && fechaReal == null ->
                error("entrega_sin_fecha", "Una tarea entregada necesita la fecha real de entrega.")
            fechaReal != null && !FechaHoraIso.esValida(fechaReal) ->
                error("fecha_real_invalida", "La fecha real de entrega no es válida.")
            tarea.estado != EstadoDeTarea.ENTREGADA && fechaReal != null ->
                error("fecha_real_sin_entrega", "Solo una tarea entregada puede tener fecha real.")
            else -> null
        }
    }

    private val formatoNota = Regex("""^\d+(\.\d{1,2})?$""")
    private val formatoPeso = Regex("""^\d+$""")

    fun interpretarNota(texto: String): Resultado<Double?> {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return Resultado.Exito(null)
        val normalizado = limpio.replace(',', '.')
        if (!formatoNota.matches(normalizado)) {
            return Resultado.Fallo(
                error("nota_formato", "Escribe una nota válida entre 0 y 5 con hasta dos decimales."),
            )
        }
        val valor = normalizado.toDoubleOrNull()
        if (valor == null || !valor.isFinite() || valor !in NOTA_MINIMA..NOTA_MAXIMA) {
            return Resultado.Fallo(error("nota_invalida", "La nota debe estar entre $NOTA_MINIMA y $NOTA_MAXIMA."))
        }
        return Resultado.Exito(valor)
    }

    fun interpretarPeso(texto: String): Resultado<Int?> {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return Resultado.Exito(null)
        if (!formatoPeso.matches(limpio)) {
            return Resultado.Fallo(error("peso_invalido", "El peso debe estar entre $PESO_MINIMO y $PESO_MAXIMO."))
        }
        val valor = limpio.toIntOrNull()
        if (valor == null || valor !in PESO_MINIMO..PESO_MAXIMO) {
            return Resultado.Fallo(error("peso_invalido", "El peso debe estar entre $PESO_MINIMO y $PESO_MAXIMO."))
        }
        return Resultado.Exito(valor)
    }

    private fun validarFechaDeRecordatorio(tarea: Tarea): ErrorDeOperacion? {
        if (tarea.recordatorio != RecordatorioDeTarea.PERSONALIZADO) return null
        val fecha = tarea.fechaRecordatorio
        return when {
            fecha == null || !FechaHoraIso.esValida(fecha) ->
                error("recordatorio_sin_fecha", "Escribe una fecha y hora válidas para el recordatorio.")
            fecha >= tarea.fechaEntrega ->
                error("recordatorio_despues_de_entrega", "El recordatorio debe ser anterior a la entrega.")
            else -> null
        }
    }

    private fun validarValores(tarea: Tarea): ErrorDeOperacion? =
        when {
            tarea.pesoPorcentaje?.let { it !in PESO_MINIMO..PESO_MAXIMO } == true ->
                error("peso_invalido", "El peso debe estar entre $PESO_MINIMO y $PESO_MAXIMO.")
            tarea.nota?.let { it !in NOTA_MINIMA..NOTA_MAXIMA } == true ->
                error("nota_invalida", "La nota debe estar entre $NOTA_MINIMA y $NOTA_MAXIMA.")
            else -> null
        }

    private fun validarModalidad(tarea: Tarea): ErrorDeOperacion? =
        when {
            tarea.modalidad == ModalidadDeTarea.INDIVIDUAL && tarea.companeros.isNotEmpty() ->
                error("companeros_en_individual", "Una tarea individual no lleva compañeros.")
            tarea.companeros.size > COMPANEROS_MAXIMOS ->
                error("demasiados_companeros", "Una tarea admite hasta $COMPANEROS_MAXIMOS compañeros.")
            else -> null
        }

    private fun validarCompaneros(tarea: Tarea): ErrorDeOperacion? =
        tarea.companeros.firstNotNullOfOrNull { companero ->
            when {
                companero.nombre.isBlank() ->
                    error("companero_sin_nombre", "Cada compañero necesita un nombre.")
                companero.nombre.length > NOMBRE_COMPANERO_MAXIMO ->
                    error("companero_nombre_largo", "El nombre del compañero es demasiado largo.")
                else ->
                    ValidadorDeTelefono.validar(companero.telefono.orEmpty())
                        ?: ValidadorDeCorreo.validar(companero.correo.orEmpty())
            }
        }

    private fun validarAnexos(tarea: Tarea): ErrorDeOperacion? {
        val total = tarea.anexos.filterNot(Anexo::esEnlace).sumOf(Anexo::tamanoBytes)
        if (total > TAMANO_TOTAL_ANEXOS_BYTES) {
            return error("anexos_demasiado_grandes", "Los anexos de la tarea pasan de 100 MB.")
        }
        return tarea.anexos.firstNotNullOfOrNull(::validarAnexo)
    }

    private fun validarAnexo(anexo: Anexo): ErrorDeOperacion? =
        when {
            anexo.tamanoBytes < 0 -> error("anexo_invalido", "El tamaño del anexo no es válido.")
            anexo.esEnlace && anexo.url.isNullOrBlank() ->
                error("enlace_vacio", "El anexo es un enlace, pero no trae la dirección.")
            anexo.esEnlace -> ValidadorDeUrl.validar(anexo.url.orEmpty())
            anexo.nombreArchivo.isNullOrBlank() ->
                error("archivo_sin_nombre", "El anexo no trae el nombre del archivo.")
            anexo.tamanoBytes > TAMANO_MAXIMO_ANEXO_BYTES ->
                error("anexo_demasiado_grande", "Cada archivo puede pesar hasta 10 MB.")
            else -> null
        }
}

private fun error(
    codigo: String,
    mensaje: String,
): ErrorDeOperacion = ErrorDeOperacion(codigo, mensaje)
