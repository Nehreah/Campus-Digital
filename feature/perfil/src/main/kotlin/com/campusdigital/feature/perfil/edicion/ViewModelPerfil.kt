package com.campusdigital.feature.perfil.edicion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.CampoDePerfil
import com.campusdigital.core.domain.perfil.ValidadorDePerfil
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import com.campusdigital.core.model.RepositorioDePerfil
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la edición del perfil (plan 3.3).
 *
 * Mantiene un borrador separado de la última versión guardada, valida con las
 * reglas de `:core:domain` y persiste el perfil completo, incluidos los
 * interruptores de la tarjeta. No hace peticiones de red.
 */
class ViewModelPerfil(
    private val repositorio: RepositorioDePerfil,
    perfilInicial: Perfil,
) : ViewModel() {
    private val _estado =
        MutableStateFlow(
            EstadoPerfil(perfil = perfilInicial, original = perfilInicial),
        )
    val estado: StateFlow<EstadoPerfil> = _estado.asStateFlow()

    private val _eventos = Channel<EventoPerfil>(Channel.BUFFERED)
    val eventos: Flow<EventoPerfil> = _eventos.receiveAsFlow()

    /** Refleja una actualización confirmada desde otra pantalla. */
    fun recibirPerfil(perfil: Perfil) {
        _estado.update { if (it.original == perfil) it else EstadoPerfil(perfil = perfil, original = perfil) }
    }

    /** Abre el formulario con una copia del último perfil guardado. */
    fun iniciarEdicion() {
        _estado.update {
            it.copy(
                editando = true,
                errores = emptyMap(),
                errorGeneral = null,
                mensaje = null,
            )
        }
    }

    /** Descarta el borrador y vuelve a la tarjeta. */
    fun cancelarEdicion() {
        _estado.update {
            it.copy(
                perfil = it.original,
                editando = false,
                errores = emptyMap(),
                errorGeneral = null,
                guardando = false,
                mensaje = null,
            )
        }
    }

    /** Actualiza un campo y retira el error anterior de ese campo. */
    fun cambiarCampo(
        campo: CampoDePerfil,
        valor: String,
    ) {
        _estado.update {
            it.copy(
                perfil = it.perfil.conCampo(campo, valor),
                errores = it.errores - campo,
                errorGeneral = null,
                mensaje = null,
            )
        }
    }

    /** Aplica un cambio a las preferencias de la tarjeta. */
    fun cambiarPreferencia(transformacion: (PreferenciasTarjeta) -> PreferenciasTarjeta) {
        _estado.update {
            it.copy(
                perfil = it.perfil.copy(tarjeta = transformacion(it.perfil.tarjeta)),
                mensaje = null,
            )
        }
    }

    /**
     * Valida y guarda. El nombre vacío, los formatos inválidos y los fallos de
     * la base se muestran sin salir de la pantalla; un guardado correcto cierra
     * la edición y emite [EventoPerfil.Guardado].
     */
    fun guardar() {
        val actual = _estado.value
        if (actual.guardando) {
            return
        }

        val normalizado = actual.perfil.normalizado()
        val validacion = ValidadorDePerfil.validar(normalizado)
        if (!validacion.esValido) {
            _estado.update {
                it.copy(
                    perfil = normalizado,
                    errores = validacion.errores.associate { error -> error.campo to error.error },
                    errorGeneral = null,
                    mensaje = null,
                )
            }
            return
        }

        _estado.update {
            it.copy(
                perfil = normalizado,
                guardando = true,
                errores = emptyMap(),
                errorGeneral = null,
                mensaje = null,
            )
        }
        viewModelScope.launch {
            when (val resultado = repositorio.guardar(normalizado)) {
                is Resultado.Exito -> {
                    _estado.update {
                        it.copy(
                            original = normalizado,
                            guardando = false,
                            editando = false,
                            mensaje = "Perfil guardado.",
                        )
                    }
                    _eventos.send(EventoPerfil.Guardado(normalizado))
                }

                is Resultado.Fallo -> {
                    _estado.update {
                        it.copy(guardando = false, errorGeneral = resultado.error)
                    }
                }
            }
        }
    }
}

private fun Perfil.conCampo(
    campo: CampoDePerfil,
    valor: String,
): Perfil =
    when (campo) {
        CampoDePerfil.NOMBRE -> copy(nombre = valor)
        CampoDePerfil.APELLIDO -> copy(apellido = valor)
        CampoDePerfil.CARRERA -> copy(carrera = valor)
        CampoDePerfil.CODIGO -> copy(codigo = valor)
        CampoDePerfil.CORREO -> copy(correo = valor)
        CampoDePerfil.TELEFONO -> copy(telefono = valor)
        CampoDePerfil.YOUTUBE -> copy(youtube = valor)
        CampoDePerfil.GITHUB -> copy(github = valor)
        CampoDePerfil.PAGINA_WEB -> copy(paginaWeb = valor)
        CampoDePerfil.SEMESTRE -> this
    }

private fun Perfil.normalizado(): Perfil =
    copy(
        nombre = nombre.trim(),
        apellido = apellido.trim(),
        carrera = carrera.trim(),
        codigo = codigo.trim(),
        correo = correo.trim(),
        telefono = telefono.trim(),
        youtube = youtube.trim(),
        github = github.trim(),
        paginaWeb = paginaWeb.trim(),
    )
