package com.campusdigital.core.designsystem.memoria

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Catálogo visual de desarrollo. No se registra como destino ni usa datos históricos. */
@Composable
internal fun MuestraMemoria(oscuro: Boolean) {
    TemaMemoria(oscuro) {
        var seleccionado by rememberSaveable { mutableStateOf(false) }
        LazyColumn(
            contentPadding = PaddingValues(MedidasMemoria.MARGEN.dp),
            verticalArrangement = Arrangement.spacedBy(MedidasMemoria.ESPACIO.dp),
        ) {
            item {
                EncabezadoMemoria("Memoria", "Historia del movimiento estudiantil")
            }
            item {
                TarjetaMemoria {
                    Text("Muestra de lectura editorial", style = MaterialTheme.typography.titleLarge)
                    Text("Explora las historias, los territorios y las fuentes documentales.", style = TextoEditorialMemoria)
                    EtiquetaMemoria("Territorio · Cali", TipoEtiquetaMemoria.TERRITORIO)
                    EtiquetaMemoria("Colección · ejemplo", TipoEtiquetaMemoria.COLECCION)
                    FiltroMemoria("América Latina", seleccionado, { seleccionado = !seleccionado })
                    if (seleccionado) EtiquetaMemoria("Filtro seleccionado", TipoEtiquetaMemoria.SELECCION)
                    AccionMemoria("Explorar la memoria", { seleccionado = true }, Modifier.fillMaxWidth())
                }
            }
            EstadoVisualMemoria.entries.forEach { estado ->
                item(key = estado.name) {
                    AvisoMemoria(estado, "Ejemplo de estado; no es contenido histórico publicado.")
                }
            }
        }
    }
}

@Preview(name = "Compacto 320 · texto 200%", widthDp = 320, heightDp = 800, fontScale = 2f, showBackground = true)
@Composable
private fun MuestraCompacta() = MuestraMemoria(false)

@Preview(name = "360 × 800 · claro", widthDp = 360, heightDp = 800, showBackground = true)
@Composable
private fun MuestraClara() = MuestraMemoria(false)

@Preview(name = "393 × 852 · oscuro", widthDp = 393, heightDp = 852, showBackground = true)
@Composable
private fun MuestraOscura() = MuestraMemoria(true)

@Preview(name = "320 · oscuro · texto 200%", widthDp = 320, heightDp = 800, fontScale = 2f, showBackground = true)
@Composable
private fun MuestraOscuraCompacta() = MuestraMemoria(true)
