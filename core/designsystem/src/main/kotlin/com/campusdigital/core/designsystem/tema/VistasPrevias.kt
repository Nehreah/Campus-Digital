package com.campusdigital.core.designsystem.tema

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview(name = "Tema claro", showBackground = true)
@Composable
internal fun VistaPreviaClaro() {
    TemaCampusDigital(modoOscuro = false) {
        MuestraDelTema()
    }
}

@Preview(name = "Tema oscuro", showBackground = true)
@Composable
internal fun VistaPreviaOscuro() {
    TemaCampusDigital(modoOscuro = true) {
        MuestraDelTema()
    }
}

@Preview(name = "Tema alternativo claro", showBackground = true)
@Composable
internal fun VistaPreviaAlternativoClaro() {
    TemaCampusDigital(modoOscuro = false, temaAlternativo = true) {
        MuestraDelTema()
    }
}

@Preview(name = "Tema alternativo oscuro", showBackground = true)
@Composable
internal fun VistaPreviaAlternativoOscuro() {
    TemaCampusDigital(modoOscuro = true, temaAlternativo = true) {
        MuestraDelTema()
    }
}

@Preview(name = "Tema alternativo 200%", fontScale = 2f, showBackground = true)
@Composable
internal fun VistaPreviaAlternativoEscala200() {
    TemaCampusDigital(modoOscuro = false, temaAlternativo = true) {
        MuestraDelTema()
    }
}

@Composable
private fun MuestraDelTema() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("CampusDigital", style = MaterialTheme.typography.headlineMedium)
            Text("Subtítulo de sección", style = MaterialTheme.typography.titleLarge)
            Text(
                "Texto de cuerpo con el color de superficie. Sirve para comprobar " +
                    "contraste y jerarquía en claro y oscuro.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                "Texto secundario",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
