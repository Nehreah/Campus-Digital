package com.campusdigital

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.navegacion.NavegacionPrincipal

/** Punto de entrada de la aplicación. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val aplicacion = application as AplicacionCampusDigital
        setContent {
            TemaCampusDigital(modoOscuro = true, temaVioleta = true) {
                NavegacionPrincipal(
                    componente = aplicacion.componente,
                )
            }
        }
    }
}
