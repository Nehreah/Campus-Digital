package com.campusdigital.feature.horario

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton

private const val DOMINIO_SIRA = "sira1.univalle.edu.co"

/**
 * Estado sin paquete de horario para un periodo (plan 6.4 y 8.6).
 *
 * Mantiene el enlace al SIRA, pero avisa del dominio antes de salir. Si el
 * periodo no tiene paquete incluido, la app no inventa bloques.
 */
@Composable
fun HorarioNoDisponible(modifier: Modifier = Modifier) {
    var confirmaSalida by rememberSaveable { mutableStateOf(false) }
    var sinNavegador by rememberSaveable { mutableStateOf(false) }
    val navegador = LocalUriHandler.current

    Column(modifier = modifier) {
        Text("Aún no hay un horario disponible para este periodo.")
        BotonCampus(
            texto = "Importar datos desde el tabulado de notas del SIRA en PDF",
            onClick = { confirmaSalida = true },
            tipo = TipoBoton.TEXTO,
        )
        if (sinNavegador) Text("No se pudo abrir el navegador.")
    }
    if (confirmaSalida) {
        AlertDialog(
            onDismissRequest = { confirmaSalida = false },
            title = { Text("Abrir el SIRA") },
            text = { Text("Se abrirá $DOMINIO_SIRA en tu navegador.") },
            confirmButton = {
                BotonCampus(
                    texto = "Abrir",
                    tipo = TipoBoton.TEXTO,
                    onClick = {
                        confirmaSalida = false
                        sinNavegador =
                            try {
                                navegador.openUri("https://$DOMINIO_SIRA/sra/")
                                false
                            } catch (_: IllegalArgumentException) {
                                true
                            }
                    },
                )
            },
            dismissButton = {
                BotonCampus(
                    texto = "Cancelar",
                    onClick = { confirmaSalida = false },
                    tipo = TipoBoton.TEXTO,
                )
            },
        )
    }
}
