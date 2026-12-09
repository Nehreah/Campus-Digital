package com.campusdigital.feature.perfil.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.perfil.CampoDePerfil
import com.campusdigital.core.domain.perfil.ValidadorDePerfil
import com.campusdigital.core.model.Perfil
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
 * ViewModel del onboarding (plan 3.2).
 *
 * Valida con las reglas de `:core:domain`, guarda en el repositorio local y
 * emite un evento cuando termina. No hace ninguna petición de red: la primera
 * ejecución funciona sin conexión.
 */
class ViewModelOnboarding(
    private val repositorio: RepositorioDePerfil,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoOnboarding())
    val estado: StateFlow<EstadoOnboarding> = _estado.asStateFlow()

    private val _eventos = Channel<EventoOnboarding>(Channel.BUFFERED)
    val eventos: Flow<EventoOnboarding> = _eventos.receiveAsFlow()

    /** Actualiza el nombre y retira los errores anteriores al primer cambio. */
    fun cambiarNombre(nombre: String) {
        _estado.update {
            it.copy(nombre = nombre, errorNombre = null, errorGeneral = null)
        }
    }

    /** Valida y guarda el perfil. Un nombre vacío no llega al repositorio. */
    fun guardar() {
        val actual = _estado.value
        if (actual.guardando) {
            return
        }

        val nombre = actual.nombre.trim()
        val errorNombre =
            ValidadorDePerfil
                .validar(Perfil(nombre = nombre))
                .errorDe(CampoDePerfil.NOMBRE)
        if (errorNombre != null) {
            _estado.update {
                it.copy(nombre = nombre, errorNombre = errorNombre, errorGeneral = null)
            }
            return
        }

        _estado.update {
            it.copy(
                nombre = nombre,
                guardando = true,
                errorNombre = null,
                errorGeneral = null,
            )
        }
        viewModelScope.launch {
            val perfil = Perfil(nombre = nombre)
            when (val resultado = repositorio.guardar(perfil)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(guardando = false) }
                    _eventos.send(EventoOnboarding.Guardado(perfil))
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
