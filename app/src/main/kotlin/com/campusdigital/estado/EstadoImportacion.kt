package com.campusdigital.estado

import com.campusdigital.core.common.registro.DestinoDeRegistroNulo
import com.campusdigital.core.common.registro.NivelRegistro
import com.campusdigital.core.common.registro.RegistroSeguro
import com.campusdigital.core.model.RepositorioDeEstadoImportacion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Implementación del estado de importación mientras no exista persistencia
 * (fase 2.1). En la fase 2.2 se sustituirá por el repositorio cifrado sin
 * cambiar la regla de visibilidad del botón flotante.
 *
 * @param registro registro saneado; por defecto no escribe en ninguna parte.
 */
class EstadoImportacion(
    private val registro: RegistroSeguro = RegistroSeguro(DestinoDeRegistroNulo),
) : RepositorioDeEstadoImportacion {
    private val _hayImportacion = MutableStateFlow(false)

    override val hayImportacion: StateFlow<Boolean> = _hayImportacion.asStateFlow()

    override fun registrarImportacion() {
        _hayImportacion.value = true
        registro.registrar(NivelRegistro.INFO, "datos.importados")
    }

    override fun borrarImportacion() {
        _hayImportacion.value = false
        registro.registrar(NivelRegistro.INFO, "datos.borrados")
    }

    companion object {
        /** Regla única de visibilidad, probada en `EstadoImportacionTest`. */
        fun debeMostrarFab(hayImportacion: Boolean): Boolean = !hayImportacion
    }
}
