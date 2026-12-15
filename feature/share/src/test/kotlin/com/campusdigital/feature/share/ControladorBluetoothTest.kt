package com.campusdigital.feature.share

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.core.model.Perfil
import com.campusdigital.platform.bluetooth.CanalBluetoothTarjeta
import com.campusdigital.platform.bluetooth.DispositivoBleEncontrado
import com.campusdigital.platform.bluetooth.EstadoAnuncioBle
import com.campusdigital.platform.bluetooth.EstadoConexionEmisorBle
import com.campusdigital.platform.bluetooth.EstadoDisponibilidadBle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ControladorBluetoothTest {
    @Test
    fun `emisor descubre, conecta, muestra codigo y envia la tarjeta`() =
        runTest {
            val canal = CanalBluetoothFalso()
            val ambito = TestScope(StandardTestDispatcher(testScheduler))
            val controlador = ControladorBluetooth(canal, ambito)

            controlador.iniciarEnviar()
            ambito.advanceUntilIdle()
            assertEquals(1, controlador.estado.value.dispositivos.size)

            controlador.conectarA(canal.dispositivoPrueba)
            ambito.advanceUntilIdle()
            assertEquals(
                EstadoConexionEmisorBle.EsperandoConfirmacion("482910"),
                controlador.estado.value.estadoEmisor,
            )

            controlador.confirmarYEnviar(Perfil(nombre = "Sofía", semestre = 5))
            ambito.advanceUntilIdle()
            assertEquals(EstadoConexionEmisorBle.Enviado, controlador.estado.value.estadoEmisor)
        }

    @Test
    fun `receptor anuncia 60 s, confirma codigo, muestra vista previa y guarda`() =
        runTest {
            val canal = CanalBluetoothFalso()
            val ambito = TestScope(StandardTestDispatcher(testScheduler))
            var guardada: DatosDeTarjeta? = null
            val controlador =
                ControladorBluetooth(canal, ambito) { datos ->
                    guardada = datos
                    Resultado.Exito(Unit)
                }

            controlador.iniciarRecibir()
            ambito.advanceUntilIdle()
            assertEquals(EstadoAnuncioBle.Anunciando(60), controlador.estado.value.estadoReceptor)

            canal.flujoReceptor.value = EstadoAnuncioBle.EsperandoConfirmacion("482910")
            ambito.advanceUntilIdle()
            assertEquals(EstadoAnuncioBle.EsperandoConfirmacion("482910"), controlador.estado.value.estadoReceptor)

            controlador.confirmarCodigoReceptor()
            ambito.advanceUntilIdle()
            val tarjeta = DatosDeTarjeta(nombre = "Mateo", codigo = "2024001", semestre = 4)
            canal.flujoReceptor.value = EstadoAnuncioBle.Recibido(tarjeta)
            ambito.advanceUntilIdle()

            controlador.guardarTarjetaRecibida(tarjeta)
            ambito.advanceUntilIdle()
            assertEquals(tarjeta, guardada)
            assertTrue(controlador.estado.value.contactoGuardado)
        }

    @Test
    fun `reintenta al conceder permisos faltantes`() =
        runTest {
            val canal = CanalBluetoothFalso(disponibilidad = EstadoDisponibilidadBle.PERMISOS_FALTANTES)
            val ambito = TestScope(StandardTestDispatcher(testScheduler))
            val controlador = ControladorBluetooth(canal, ambito)

            controlador.iniciarEnviar()
            assertEquals(EstadoDisponibilidadBle.PERMISOS_FALTANTES, controlador.estado.value.disponibilidad)

            canal.disponibilidad = EstadoDisponibilidadBle.DISPONIBLE
            controlador.alResponderPermisos(ModoBluetooth.ENVIAR)
            ambito.advanceUntilIdle()
            assertEquals(EstadoDisponibilidadBle.DISPONIBLE, controlador.estado.value.disponibilidad)
            assertEquals(EstadoConexionEmisorBle.Escaneando, controlador.estado.value.estadoEmisor)
        }
}

private class CanalBluetoothFalso(
    var disponibilidad: EstadoDisponibilidadBle = EstadoDisponibilidadBle.DISPONIBLE,
) : CanalBluetoothTarjeta {
    val dispositivoPrueba = DispositivoBleEncontrado("AA:BB:CC:01", "Pixel Campus", -45)
    val flujoReceptor = MutableStateFlow<EstadoAnuncioBle>(EstadoAnuncioBle.Inactivo)
    private val flujoEmisor = MutableStateFlow<EstadoConexionEmisorBle>(EstadoConexionEmisorBle.Inactivo)

    override fun disponibilidadPara(paraEmitir: Boolean): EstadoDisponibilidadBle = disponibilidad

    override fun permisosRequeridos(paraEmitir: Boolean): List<String> = listOf("PERMISO_BLE")

    override fun iniciarRecepcion(duracionSegundos: Int): Flow<EstadoAnuncioBle> {
        flujoReceptor.value = EstadoAnuncioBle.Anunciando(duracionSegundos)
        return flujoReceptor
    }

    override fun confirmarCodigoReceptor(): Resultado<Unit> {
        flujoReceptor.value = EstadoAnuncioBle.Confirmado
        return Resultado.Exito(Unit)
    }

    override fun descubrirReceptores(): Flow<List<DispositivoBleEncontrado>> = flowOf(listOf(dispositivoPrueba))

    override fun conectarYNegociar(dispositivo: DispositivoBleEncontrado): Flow<EstadoConexionEmisorBle> {
        flujoEmisor.value = EstadoConexionEmisorBle.EsperandoConfirmacion("482910")
        return flujoEmisor
    }

    override fun confirmarYEnviarTarjeta(perfil: Perfil): Flow<EstadoConexionEmisorBle> {
        flujoEmisor.value = EstadoConexionEmisorBle.Enviado
        return flujoEmisor
    }

    override fun detenerTodo() = Unit
}
