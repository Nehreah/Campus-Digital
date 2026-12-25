package com.campusdigital.feature.asuntos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton

@Composable
internal fun ContenidoAsamblea(catalogo: CatalogoAsamblea = CatalogoAsamblea.orientativo, avisos: AvisosModeracion? = null) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp).testTag("asamblea_contenido"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Guía orientativa · borrador pendiente de revisión",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "No es un reglamento oficial de Univalle. Las reglas de cada reunión y la normativa aplicable " +
                "determinan el quórum, los turnos, las mayorías y las mociones admitidas.",
            style = MaterialTheme.typography.bodyMedium,
        )
        EnlaceFuente(CatalogoAsamblea.normativaUv)
        TemporizadorModeracion(avisos)
        for (ficha in catalogo.fichas) FichaDesplegable(ficha)
        Text(
            "Catálogo orientativo de mociones",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        for (mocion in catalogo.mociones) FichaDesplegable(mocion)
        DescargaPlantillaRelatoria()
        FormularioRelatoria()
    }
}

@Composable
private fun FichaDesplegable(ficha: FichaAsamblea) {
    var abierta by rememberSaveable(ficha.id) { mutableStateOf(false) }
    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        BotonCampus(
            texto = "${ficha.titulo} · ${if (abierta) "Ocultar" else "Leer"}",
            tipo = TipoBoton.TEXTO,
            modifier = Modifier.fillMaxWidth().testTag("asamblea_ficha_${ficha.id}"),
            onClick = { abierta = !abierta },
        )
        if (abierta) {
            Text(ficha.descripcion, style = MaterialTheme.typography.bodyMedium)
            EnlaceFuente(ficha.fuente)
        }
    }
}

@Composable
internal fun EnlaceFuente(fuente: FuenteAsamblea) {
    val navegador = LocalUriHandler.current
    var error by rememberSaveable(fuente.url) { mutableStateOf(false) }
    BotonCampus(
        texto = fuente.titulo,
        tipo = TipoBoton.TEXTO,
        onClick = { error = runCatching { navegador.openUri(fuente.url) }.isFailure },
    )
    if (error) {
        Text("No se pudo abrir el navegador. Fuente: ${fuente.url}", style = MaterialTheme.typography.bodySmall)
    }
}
