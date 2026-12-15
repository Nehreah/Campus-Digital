package com.campusdigital.platform.bluetooth

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.CriptografiaBle
import com.campusdigital.core.model.Perfil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Implementación Android de [CanalBluetoothTarjeta] (plan 8.4 y 8.9).
 *
 * Verifica hardware BLE, encendido del adaptador, permisos según la versión de
 * Android y ubicación en Android 8.0–11 antes de anunciar o escanear.
 */
class AdaptadorBluetoothAndroid(
    private val contexto: Context,
    criptografia: CriptografiaBle,
) : CanalBluetoothTarjeta {
    private val administrador: BluetoothManager? =
        contexto.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val servidor by lazy {
        administrador?.let { ServidorGattBle(contexto, it, criptografia) }
    }
    private val escaner by lazy {
        administrador?.let { EscanerBle(it) }
    }
    private val cliente by lazy {
        administrador?.let { ClienteGattBle(contexto, it, criptografia) }
    }

    override fun disponibilidadPara(paraEmitir: Boolean): EstadoDisponibilidadBle {
        val tieneBle = contexto.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
        val adaptador = administrador?.adapter
        if (!tieneBle || adaptador == null) return EstadoDisponibilidadBle.NO_SOPORTADO
        if (!adaptador.isEnabled) return EstadoDisponibilidadBle.BLUETOOTH_APAGADO
        if (faltanPermisos(paraEmitir).isNotEmpty()) return EstadoDisponibilidadBle.PERMISOS_FALTANTES
        if (paraEmitir && PermisosBluetooth.requiereUbicacionActivaParaEscaneo() && !ubicacionActiva()) {
            return EstadoDisponibilidadBle.UBICACION_APAGADA
        }
        return EstadoDisponibilidadBle.DISPONIBLE
    }

    override fun permisosRequeridos(paraEmitir: Boolean): List<String> =
        if (paraEmitir) PermisosBluetooth.paraEmitir() else PermisosBluetooth.paraRecibir()

    override fun iniciarRecepcion(duracionSegundos: Int): Flow<EstadoAnuncioBle> {
        val estadoPrevio = disponibilidadPara(paraEmitir = false)
        val srv = servidor
        if (estadoPrevio != EstadoDisponibilidadBle.DISPONIBLE || srv == null) {
            return flowOf(EstadoAnuncioBle.Error(errorDisponibilidad(estadoPrevio)))
        }
        srv.iniciar(duracionSegundos)
        return srv.estado
    }

    override fun confirmarCodigoReceptor(): Resultado<Unit> =
        servidor?.confirmarCodigo()
            ?: Resultado.Fallo(errorDisponibilidad(EstadoDisponibilidadBle.NO_SOPORTADO))

    override fun descubrirReceptores(): Flow<List<DispositivoBleEncontrado>> {
        val esc = escaner
        if (disponibilidadPara(paraEmitir = true) != EstadoDisponibilidadBle.DISPONIBLE || esc == null) {
            return flowOf(emptyList())
        }
        return esc.descubrir()
    }

    override fun conectarYNegociar(dispositivo: DispositivoBleEncontrado): Flow<EstadoConexionEmisorBle> {
        val estadoPrevio = disponibilidadPara(paraEmitir = true)
        val cli = cliente
        if (estadoPrevio != EstadoDisponibilidadBle.DISPONIBLE || cli == null) {
            return flowOf(EstadoConexionEmisorBle.Error(errorDisponibilidad(estadoPrevio)))
        }
        cli.conectar(dispositivo)
        return cli.estado
    }

    override fun confirmarYEnviarTarjeta(perfil: Perfil): Flow<EstadoConexionEmisorBle> {
        val cli = cliente
        if (cli == null) {
            return flowOf(
                EstadoConexionEmisorBle.Error(errorDisponibilidad(EstadoDisponibilidadBle.NO_SOPORTADO)),
            )
        }
        cli.confirmarYEnviar(perfil)
        return cli.estado
    }

    override fun detenerTodo() {
        servidor?.detener()
        cliente?.detener()
    }

    private fun faltanPermisos(paraEmitir: Boolean): List<String> =
        PermisosBluetooth.faltantes(paraEmitir) { permiso ->
            ContextCompat.checkSelfPermission(contexto, permiso) == PackageManager.PERMISSION_GRANTED
        }

    private fun ubicacionActiva(): Boolean {
        val ubicacion = contexto.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ubicacion.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            ubicacion.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                ubicacion.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    private fun errorDisponibilidad(estado: EstadoDisponibilidadBle): ErrorDeOperacion =
        when (estado) {
            EstadoDisponibilidadBle.NO_SOPORTADO ->
                ErrorDeOperacion("ble_no_soportado", "Este teléfono no soporta Bluetooth de baja energía.")
            EstadoDisponibilidadBle.BLUETOOTH_APAGADO ->
                ErrorDeOperacion("bluetooth_apagado", "Enciende el Bluetooth para continuar.")
            EstadoDisponibilidadBle.UBICACION_APAGADA ->
                ErrorDeOperacion("ubicacion_apagada", "En Android 11 o anterior activa la ubicación para escanear.")
            EstadoDisponibilidadBle.PERMISOS_FALTANTES ->
                ErrorDeOperacion("permisos_ble_faltantes", "Faltan permisos de Bluetooth.")
            EstadoDisponibilidadBle.DISPONIBLE ->
                ErrorDeOperacion("ble_error_inesperado", "No se pudo usar el adaptador Bluetooth.")
        }
}
