package com.campusdigital.feature.perfil.edicion

import com.campusdigital.core.model.Perfil

/**
 * Nombre que se muestra en la tarjeta y en el texto compartido.
 *
 * El nombre siempre aparece; el apellido depende de la preferencia.
 */
internal fun nombreVisible(perfil: Perfil): String =
    listOf(perfil.nombre, if (perfil.tarjeta.mostrarApellido) perfil.apellido else "")
        .filter { it.isNotBlank() }
        .joinToString(" ")

/**
 * Datos visibles de la tarjeta, en el mismo orden que la vista (plan 8.2).
 *
 * Compartir la imagen y compartir el texto usan esta única lista para que no
 * puedan divergir y para que el texto plano respete los interruptores.
 */
internal fun datosVisibles(perfil: Perfil): List<Pair<String, String>> =
    buildList {
        val tarjeta = perfil.tarjeta
        if (tarjeta.mostrarCodigo && perfil.codigo.isNotBlank()) {
            add("Código" to perfil.codigo)
        }
        if (tarjeta.mostrarCorreo && perfil.correo.isNotBlank()) {
            add("Correo" to perfil.correo)
        }
        if (tarjeta.mostrarTelefono && perfil.telefono.isNotBlank()) {
            add("Teléfono" to perfil.telefono)
        }
        if (tarjeta.mostrarYoutube && perfil.youtube.isNotBlank()) {
            add("YouTube" to perfil.youtube)
        }
        if (tarjeta.mostrarGithub && perfil.github.isNotBlank()) {
            add("GitHub" to perfil.github)
        }
        if (tarjeta.mostrarPaginaWeb && perfil.paginaWeb.isNotBlank()) {
            add("Página web" to perfil.paginaWeb)
        }
        add("Semestre" to perfil.semestre.toString())
    }

/**
 * Texto plano de la tarjeta para el menú de compartir (plan 8.1).
 *
 * Solo incluye los campos con el interruptor activo y el semestre calculado.
 * No añade descripciones ni datos de terceros.
 */
internal fun textoPlanoDeTarjeta(perfil: Perfil): String =
    buildString {
        appendLine(nombreVisible(perfil))
        if (perfil.tarjeta.mostrarCarrera && perfil.carrera.isNotBlank()) {
            appendLine(perfil.carrera)
        }
        datosVisibles(perfil).forEach { (etiqueta, valor) ->
            appendLine("$etiqueta: $valor")
        }
        appendLine()
        append(PIE_DE_TEXTO)
    }

private const val PIE_DE_TEXTO = "Compartido desde CampusDigital"
