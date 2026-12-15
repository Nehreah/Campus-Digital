package com.campusdigital.feature.share

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.model.Perfil
import com.campusdigital.platform.bluetooth.CanalBluetoothTarjeta
import com.campusdigital.platform.bluetooth.DispositivoBleEncontrado
import com.campusdigital.platform.bluetooth.EstadoConexionEmisorBle
import com.campusdigital.platform.bluetooth.EstadoDisponibilidadBle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordina el intercambio BLE entre la UI y [CanalBluetoothTarjeta] (plan 8.5).
 *
 * No conoce objetos de Android ni Compose; se puede probar en JVM con un
 * canal falso verificando permisos, cuenta regresiva, código y vista previa.
 */
class ControladorBluetooth(
    private val canal: CanalBluetoothTarjeta,
    private val ambito: CoroutineScope,
    private val alGuardarTarjeta: (suspend (DatosDeTarjeta) -> Resultado<Unit>)? = null,
) {
    private val _estado = MutableStateFlow(EstadoPantallaBluetooth())
    val estado: StateFlow<EstadoPantallaBluetooth> = _estado.asStateFlow()

    private var trabajoEscaneo: Job? = null
    private var trabajoConexion: Job? = null
    private var trabajoRecepcion: Job? = null

    fun permisosPara(modo: ModoBluetooth): List<String> =
        when (modo) {
            ModoBluetooth.ENVIAR -> canal.permisosRequeridos(paraEmitir = true)
            ModoBluetooth.RECIBIR -> canal.permisosRequeridos(paraEmitir = false)
            ModoBluetooth.SELECCION -> emptyList()
        }

    fun iniciarEnviar() {
        detenerTrabajos()
        val disp = canal.disponibilidadPara(paraEmitir = true)
        _estado.value =
            EstadoPantallaBluetooth(
                modo = ModoBluetooth.ENVIAR,
                disponibilidad = disp,
            )
        if (disp != EstadoDisponibilidadBle.DISPONIBLE) return
        _estado.update { it.copy(estadoEmisor = EstadoConexionEmisorBle.Escaneando) }
        trabajoEscaneo =
            ambito.launch {
                canal.descubrirReceptores().collect { encontrados ->
                    _estado.update { it.copy(dispositivos = encontrados) }
                }
            }
    }

    fun iniciarRecibir() {
        detenerTrabajos()
        val disp = canal.disponibilidadPara(paraEmitir = false)
        _estado.value =
            EstadoPantallaBluetooth(
                modo = ModoBluetooth.RECIBIR,
                disponibilidad = disp,
            )
        if (disp != EstadoDisponibilidadBle.DISPONIBLE) return
        trabajoRecepcion =
            ambito.launch {
                canal.iniciarRecepcion().collect { estadoBle ->
                    _estado.update { it.copy(estadoReceptor = estadoBle) }
                }
            }
    }

    fun alResponderPermisos(modo: ModoBluetooth) {
        if (modo == ModoBluetooth.ENVIAR) {
            iniciarEnviar()
        } else if (modo == ModoBluetooth.RECIBIR) {
            iniciarRecibir()
        }
    }

    fun conectarA(dispositivo: DispositivoBleEncontrado) {
        trabajoEscaneo?.cancel()
        trabajoConexion?.cancel()
        trabajoConexion =
            ambito.launch {
                canal.conectarYNegociar(dispositivo).collect { estadoBle ->
                    _estado.update { it.copy(estadoEmisor = estadoBle) }
                }
            }
    }

    fun confirmarYEnviar(perfil: Perfil) {
        trabajoConexion?.cancel()
        trabajoConexion =
            ambito.launch {
                canal.confirmarYEnviarTarjeta(perfil).collect { estadoBle ->
                    _estado.update { it.copy(estadoEmisor = estadoBle) }
                }
            }
    }

    fun confirmarCodigoReceptor() {
        val res = canal.confirmarCodigoReceptor()
        if (res is Resultado.Fallo) {
            _estado.update { it.copy(mensajeEstado = res.error.mensaje) }
        }
    }

    fun guardarTarjetaRecibida(datos: DatosDeTarjeta) {
        val guardador = alGuardarTarjeta ?: return
        ambito.launch {
            when (val res = guardador(datos)) {
                is Resultado.Fallo -> _estado.update { it.copy(mensajeEstado = res.error.mensaje) }
                is Resultado.Exito ->
                    _estado.update {
                        it.copy(
                            contactoGuardado = true,
                            mensajeEstado = "Contacto preparado para guardarse.",
                        )
                    }
            }
        }
    }

    fun volverASeleccion() {
        detener()
        _estado.value = EstadoPantallaBluetooth()
    }

    fun detener() {
        detenerTrabajos()
        canal.detenerTodo()
    }

    private fun detenerTrabajos() {
        trabajoEscaneo?.cancel()
        trabajoEscaneo = null
        trabajoConexion?.cancel()
        trabajoConexion = null
        trabajoRecepcion?.cancel()
        trabajoRecepcion = null
    }
}
