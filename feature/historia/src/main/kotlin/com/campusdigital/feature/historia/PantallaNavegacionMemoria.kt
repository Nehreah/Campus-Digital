package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.EncabezadoMemoria
import com.campusdigital.core.designsystem.memoria.TemaMemoria

@Composable
fun VolverMemoria(
    alVolver: () -> Unit,
    etiqueta: String = "Volver a Memoria",
) {
    BotonCampus(
        texto = etiqueta,
        onClick = alVolver,
        tipo = TipoBoton.TEXTO,
        modifier = Modifier.testTag("memoria_volver"),
    )
}

@Composable
fun SeccionMemoriaPendiente(
    seccion: SeccionMemoria,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TemaMemoria {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { VolverMemoria(alVolver) }
            item { EncabezadoMemoria(seccion.titulo, "En preparación") }
            item {
                Text(
                    "Esta sección todavía no contiene material disponible. No requiere conexión ni realiza cambios en el progreso.",
                )
            }
        }
    }
}
