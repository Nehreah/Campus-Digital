package com.campusdigital.feature.share

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.core.domain.compartir.DatosDeTarjeta
import com.campusdigital.platform.bluetooth.EstadoAnuncioBle
import com.campusdigital.platform.bluetooth.EstadoConexionEmisorBle
import org.junit.Rule
import org.junit.Test

class PantallaBluetoothTest {
    @get:Rule
    val regla = createComposeRule()

    @Test
    fun muestraModosEnviarYRecibir() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoBluetooth(
                    estado = EstadoPantallaBluetooth(),
                    alElegirEnviar = {},
                    alElegirRecibir = {},
                    alPedirPermisos = {},
                    alReintentar = {},
                    alConectar = {},
                    alConfirmarYEnviar = {},
                    alConfirmarCodigoReceptor = {},
                    alGuardarTarjeta = {},
                    alCancelarModo = {},
                    alVolver = {},
                )
            }
        }

        regla.onNodeWithText("Enviar por Bluetooth").assertIsDisplayed()
        regla.onNodeWithText("Recibir por Bluetooth").assertIsDisplayed()
    }

    @Test
    fun muestraCuentaRegresivaYCodigoVisual() {
        regla.setContent {
            TemaCampusDigital {
                ContenidoBluetooth(
                    estado =
                        EstadoPantallaBluetooth(
                            modo = ModoBluetooth.RECIBIR,
                            estadoReceptor = EstadoAnuncioBle.Anunciando(42),
                        ),
                    alElegirEnviar = {},
                    alElegirRecibir = {},
                    alPedirPermisos = {},
                    alReintentar = {},
                    alConectar = {},
                    alConfirmarYEnviar = {},
                    alConfirmarCodigoReceptor = {},
                    alGuardarTarjeta = {},
                    alCancelarModo = {},
                    alVolver = {},
                )
            }
        }

        regla
            .onNodeWithText("Visible por Bluetooth durante 42 s. El otro teléfono debe elegir «Enviar».")
            .assertIsDisplayed()
    }

    @Test
    fun muestraCodigoDeSeisDigitosYVistaPreviaRecibida() {
        val estadoCodigo =
            EstadoPantallaBluetooth(
                modo = ModoBluetooth.ENVIAR,
                estadoEmisor = EstadoConexionEmisorBle.EsperandoConfirmacion("123456"),
            )
        regla.setContent {
            TemaCampusDigital {
                ContenidoBluetooth(
                    estado = estadoCodigo,
                    alElegirEnviar = {},
                    alElegirRecibir = {},
                    alPedirPermisos = {},
                    alReintentar = {},
                    alConectar = {},
                    alConfirmarYEnviar = {},
                    alConfirmarCodigoReceptor = {},
                    alGuardarTarjeta = {},
                    alCancelarModo = {},
                    alVolver = {},
                )
            }
        }

        regla.onNodeWithText("123 456").assertIsDisplayed()
        regla.onNodeWithText("Confirmar y enviar").assertIsDisplayed()
    }

    @Test
    fun muestraVistaPreviaDeTarjetaRecibida() {
        val datos =
            DatosDeTarjeta(
                nombre = "Valeria",
                apellido = "Suárez",
                carrera = "Arquitectura",
                codigo = "202411223",
                semestre = 6,
            )
        regla.setContent {
            TemaCampusDigital {
                ContenidoBluetooth(
                    estado =
                        EstadoPantallaBluetooth(
                            modo = ModoBluetooth.RECIBIR,
                            estadoReceptor = EstadoAnuncioBle.Recibido(datos),
                        ),
                    alElegirEnviar = {},
                    alElegirRecibir = {},
                    alPedirPermisos = {},
                    alReintentar = {},
                    alConectar = {},
                    alConfirmarYEnviar = {},
                    alConfirmarCodigoReceptor = {},
                    alGuardarTarjeta = {},
                    alCancelarModo = {},
                    alVolver = {},
                )
            }
        }

        regla.onNodeWithText("Valeria Suárez").assertIsDisplayed()
        regla.onNodeWithText("Arquitectura").assertIsDisplayed()
        regla.onNodeWithText("Guardar contacto").assertIsDisplayed()
        regla.onNodeWithText("Descartar").assertIsDisplayed()
    }
}
