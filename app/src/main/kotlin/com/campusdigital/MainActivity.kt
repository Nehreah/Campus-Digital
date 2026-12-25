package com.campusdigital

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.campusdigital.core.designsystem.tema.PaletaCampus
import com.campusdigital.core.designsystem.tema.TemaCampusDigital
import com.campusdigital.navegacion.NavegacionPrincipal

/** Punto de entrada de la aplicación. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val aplicacion = application as AplicacionCampusDigital
        val prefs = getSharedPreferences("apariencia_campus", Context.MODE_PRIVATE)
        val paletaInicial =
            prefs.getString("paleta", PaletaCampus.MORADO.name)
                ?.let { nombre -> PaletaCampus.entries.firstOrNull { it.name == nombre } }
                ?: PaletaCampus.MORADO
        val oscuroInicial = prefs.getBoolean("oscuro", true)

        setContent {
            var paleta by remember { mutableStateOf(paletaInicial) }
            var oscuro by remember { mutableStateOf(oscuroInicial) }
            TemaCampusDigital(modoOscuro = oscuro, paleta = paleta) {
                NavegacionPrincipal(
                    componente = aplicacion.componente,
                    paletaActual = paleta,
                    modoOscuro = oscuro,
                    alCambiarPaleta = { nueva ->
                        paleta = nueva
                        prefs.edit().putString("paleta", nueva.name).apply()
                    },
                    alCambiarModoOscuro = { nuevo ->
                        oscuro = nuevo
                        prefs.edit().putBoolean("oscuro", nuevo).apply()
                    },
                )
            }
        }
    }
}
