package com.campusdigital.core.domain.perfil

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.model.Perfil

/**
 * Valida un perfil completo antes de guardarlo (plan 3.1).
 *
 * Solo el nombre es obligatorio. El resto de campos vacíos es válido y los
 * errores se acumulan por campo para que la pantalla de edición pueda
 * señalarlos todos. Las reglas de formato viven en validadores pequeños y
 * reutilizables; aquí solo se combinan.
 */
object ValidadorDePerfil {
    private const val LARGO_NOMBRE = 80
    private const val LARGO_APELLIDO = 80
    private const val LARGO_CARRERA = 120
    private const val LARGO_CODIGO = 20
    private const val SEMESTRE_MINIMO = 1
    private const val SEMESTRE_MAXIMO = 20

    private val dominiosDeGithub = setOf("github.com", "www.github.com")
    private val dominiosDeYoutube =
        setOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "www.youtu.be")

    fun validar(perfil: Perfil): ResultadoDeValidacion {
        val errores = mutableListOf<ErrorDeValidacion>()

        val errorNombre =
            if (perfil.nombre.isBlank()) {
                ErrorDeOperacion(
                    codigo = "nombre_obligatorio",
                    mensaje = "El nombre es obligatorio.",
                )
            } else {
                ValidadorDeTexto.validar(perfil.nombre, LARGO_NOMBRE)
            }
        errores.agregar(CampoDePerfil.NOMBRE, errorNombre)
        errores.agregar(CampoDePerfil.APELLIDO, ValidadorDeTexto.validar(perfil.apellido, LARGO_APELLIDO))
        errores.agregar(CampoDePerfil.CARRERA, ValidadorDeTexto.validar(perfil.carrera, LARGO_CARRERA))
        errores.agregar(CampoDePerfil.CODIGO, ValidadorDeTexto.validar(perfil.codigo, LARGO_CODIGO))
        errores.agregar(CampoDePerfil.CORREO, ValidadorDeCorreo.validar(perfil.correo))
        errores.agregar(CampoDePerfil.TELEFONO, ValidadorDeTelefono.validar(perfil.telefono))
        errores.agregar(
            CampoDePerfil.YOUTUBE,
            ValidadorDeUrl.validar(perfil.youtube, dominiosDeYoutube),
        )
        errores.agregar(
            CampoDePerfil.GITHUB,
            ValidadorDeUrl.validar(perfil.github, dominiosDeGithub),
        )
        errores.agregar(CampoDePerfil.PAGINA_WEB, ValidadorDeUrl.validar(perfil.paginaWeb))
        errores.agregar(CampoDePerfil.SEMESTRE, validarSemestre(perfil.semestre))

        return ResultadoDeValidacion(errores)
    }

    private fun validarSemestre(semestre: Int): ErrorDeOperacion? =
        if (semestre in SEMESTRE_MINIMO..SEMESTRE_MAXIMO) {
            null
        } else {
            ErrorDeOperacion(
                codigo = "semestre_fuera_de_rango",
                mensaje = "El semestre debe estar entre $SEMESTRE_MINIMO y $SEMESTRE_MAXIMO.",
            )
        }

    private fun MutableList<ErrorDeValidacion>.agregar(
        campo: CampoDePerfil,
        error: ErrorDeOperacion?,
    ) {
        if (error != null) {
            add(ErrorDeValidacion(campo, error))
        }
    }
}
