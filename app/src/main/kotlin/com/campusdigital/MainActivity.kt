package com.campusdigital

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
        aplicarBarrasDeSistema(oscuroInicial)

        setContent {
            var paleta by remember { mutableStateOf(paletaInicial) }
            var oscuro by remember { mutableStateOf(oscuroInicial) }
            LaunchedEffect(oscuro) { aplicarBarrasDeSistema(oscuro) }
            TemaCampusDigital(modoOscuro = oscuro, paleta = paleta) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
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

    private fun aplicarBarrasDeSistema(oscuro: Boolean) {
        val estilo =
            if (oscuro) {
                SystemBarStyle.dark(Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            }
        enableEdgeToEdge(statusBarStyle = estilo, navigationBarStyle = estilo)
    }
}
