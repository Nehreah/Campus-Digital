package com.campusdigital.feature.asuntos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.TarjetaCampus

@Composable
internal fun ContenidoRepresentacion(seccion: SeccionAsuntos, alAbrir: (SeccionAsuntos) -> Unit) {
    val esOrganizaciones = seccion == SeccionAsuntos.ORGANIZACIONES
    val relacionada = if (seccion == SeccionAsuntos.CONSEJOS) SeccionAsuntos.REPRESENTANTES else SeccionAsuntos.CONSEJOS
    Column(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp).testTag("representacion_${seccion.id}"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Guía informativa · revisión documental ${CatalogoRepresentacion.revisionDocumental}",
            style = MaterialTheme.typography.titleMedium)
        Text(if (esOrganizaciones) "Guía de formas organizativas, no directorio de grupos activos. No contiene contactos personales, afiliaciones ni registros de integrantes. CampusDigital es independiente de la Universidad."
            else "CampusDigital es independiente de la Universidad. Estas fichas explican la estructura institucional; " +
            "las normas y convocatorias oficiales prevalecen. No constituyen un directorio actualizado de representantes.",
            style = MaterialTheme.typography.bodyMedium)
        for (ficha in CatalogoRepresentacion.fichas(seccion)) {
            var abierta by rememberSaveable(ficha.id) { mutableStateOf(false) }
            TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { abierta = !abierta },
                    modifier = Modifier.fillMaxWidth().testTag("representacion_ficha_${ficha.id}")) {
                    Text("${ficha.titulo} · ${if (abierta) "Ocultar" else "Leer"}")
                }
                if (abierta) {
                    Text(ficha.descripcion, style = MaterialTheme.typography.bodyMedium)
                    EnlaceFuente(ficha.fuente)
                }
            }
        }
        Text("Fuentes institucionales", style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() })
        Text("El contenido se puede leer sin conexión. Los enlaces requieren internet y abren el navegador externo.",
            style = MaterialTheme.typography.bodySmall)
        for (fuente in CatalogoRepresentacion.fuentesPara(seccion)) EnlaceFuente(fuente)
        TextButton(onClick = { alAbrir(relacionada) }, modifier = Modifier.testTag("representacion_relacionada")) {
            Text("Consultar ${relacionada.titulo.lowercase()}")
        }
    }
}
