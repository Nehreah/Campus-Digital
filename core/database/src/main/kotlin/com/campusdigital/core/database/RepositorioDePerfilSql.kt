package com.campusdigital.core.database

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import com.campusdigital.core.model.RepositorioDePerfil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.campusdigital.core.database.Perfil as FilaPerfil

/**
 * CRUD del perfil sobre SQLDelight (plan 2.2).
 *
 * La base usa `INTEGER` para los interruptores de la tarjeta (0/1) porque es
 * lo que SQLite entiende; la conversión a `Boolean` ocurre aquí, en un solo
 * lugar, para no filtrar tipos de la base hacia el dominio.
 */
class RepositorioDePerfilSql(
    private val base: CampusDigitalBase,
) : RepositorioDePerfil {
    private val consultas = base.perfilQueries

    override suspend fun obtener(): Perfil? =
        withContext(Dispatchers.IO) {
            obtenerEnBase()
        }

    override suspend fun guardar(perfil: Perfil): Resultado<Unit> =
        withContext(Dispatchers.IO) {
            if (perfil.nombre.isBlank()) {
                return@withContext Resultado.Fallo(
                    ErrorDeOperacion(
                        codigo = "nombre_obligatorio",
                        mensaje = "El nombre es obligatorio.",
                    ),
                )
            }

            guardarEnBase(perfil)
            Resultado.Exito(Unit)
        }

    internal fun obtenerEnBase(): Perfil? = consultas.obtener().executeAsOneOrNull()?.aDominio()

    internal fun guardarEnBase(perfil: Perfil) {
        val tarjeta = perfil.tarjeta
        consultas.insertar(
            nombre = perfil.nombre,
            apellido = perfil.apellido,
            carrera = perfil.carrera,
            codigo = perfil.codigo,
            correo = perfil.correo,
            telefono = perfil.telefono,
            youtube = perfil.youtube,
            github = perfil.github,
            pagina_web = perfil.paginaWeb,
            semestre = perfil.semestre.toLong(),
            mostrar_apellido = tarjeta.mostrarApellido.aEntero(),
            mostrar_carrera = tarjeta.mostrarCarrera.aEntero(),
            mostrar_codigo = tarjeta.mostrarCodigo.aEntero(),
            mostrar_correo = tarjeta.mostrarCorreo.aEntero(),
            mostrar_telefono = tarjeta.mostrarTelefono.aEntero(),
            mostrar_youtube = tarjeta.mostrarYoutube.aEntero(),
            mostrar_github = tarjeta.mostrarGithub.aEntero(),
            mostrar_pagina_web = tarjeta.mostrarPaginaWeb.aEntero(),
        )
    }

    override suspend fun borrar() {
        withContext(Dispatchers.IO) {
            consultas.borrar()
        }
    }
}

private fun Boolean.aEntero(): Long = if (this) 1L else 0L

private fun Long.aBooleano(): Boolean = this == 1L

private fun FilaPerfil.aDominio(): Perfil =
    Perfil(
        nombre = nombre,
        apellido = apellido,
        carrera = carrera,
        codigo = codigo,
        correo = correo,
        telefono = telefono,
        youtube = youtube,
        github = github,
        paginaWeb = pagina_web,
        semestre = semestre.toInt(),
        tarjeta =
            PreferenciasTarjeta(
                mostrarApellido = mostrar_apellido.aBooleano(),
                mostrarCarrera = mostrar_carrera.aBooleano(),
                mostrarCodigo = mostrar_codigo.aBooleano(),
                mostrarCorreo = mostrar_correo.aBooleano(),
                mostrarTelefono = mostrar_telefono.aBooleano(),
                mostrarYoutube = mostrar_youtube.aBooleano(),
                mostrarGithub = mostrar_github.aBooleano(),
                mostrarPaginaWeb = mostrar_pagina_web.aBooleano(),
            ),
    )
