package com.campusdigital.feature.historia

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.memoria.EncabezadoMemoria
import com.campusdigital.core.designsystem.memoria.TemaMemoria

@Composable
fun VolverMemoria(alVolver: () -> Unit, etiqueta: String = "Volver a Memoria") {
    TextButton(onClick = alVolver, modifier = Modifier.sizeIn(minHeight = 48.dp, minWidth = 48.dp).testTag("memoria_volver")) {
        Text(etiqueta)
    }
}

@Composable
fun SeccionMemoriaPendiente(seccion: SeccionMemoria, alVolver: () -> Unit, modifier: Modifier = Modifier) {
    TemaMemoria {
        LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { VolverMemoria(alVolver) }
            item { EncabezadoMemoria(seccion.titulo, "En preparación") }
            item { Text("Esta sección todavía no contiene material disponible. No requiere conexión ni realiza cambios en el progreso.") }
        }
    }
}
