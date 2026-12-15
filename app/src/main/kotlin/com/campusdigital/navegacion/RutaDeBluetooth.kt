package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.share.PantallaBluetooth
import com.campusdigital.platform.share.CompartidorDeTarjeta
import com.campusdigital.platform.share.tarjetaDeContacto

@Composable
internal fun RutaDeBluetooth(
    componente: ComponenteApp,
    perfil: Perfil,
    alVolver: () -> Unit,
) {
    val contexto = LocalContext.current
    val compartidor = remember(contexto) { CompartidorDeTarjeta(contexto) }

    PantallaBluetooth(
        perfil = perfil,
        canal = componente.canalBluetooth,
        alGuardarContacto = { datos ->
            when (val archivo = compartidor.guardarContacto(tarjetaDeContacto(datos))) {
                is Resultado.Fallo -> archivo
                is Resultado.Exito -> compartidor.abrirContacto(archivo.valor)
            }
        },
        alVolver = alVolver,
    )
}
