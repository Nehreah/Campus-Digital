package com.campusdigital.feature.asuntos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TextoTarjeta

/** M14.1: portada y navegación. Las herramientas posteriores conservan sus propias microfases. */
@Composable
fun PantallaAsuntos(
    seccion: SeccionAsuntos,
    alAbrir: (SeccionAsuntos) -> Unit,
    modifier: Modifier = Modifier,
    avisos: AvisosModeracion? = null,
    objetos: AccesoObjetosUi? = null,
) {
    key(seccion.id) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 88.dp),
        ) {
            seccion.padre?.let { padre ->
                TextButton(
                    onClick = { alAbrir(padre) },
                    modifier = Modifier.padding(horizontal = 12.dp).testTag("asuntos_volver"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Text("Volver", modifier = Modifier.padding(start = 8.dp))
                }
            }
            EncabezadoSeccion(
                titulo = seccion.titulo,
                subtitulo = if (seccion.enConstruccion) null else seccion.descripcion,
                modifier = Modifier.semantics { heading() },
            )
            if (seccion == SeccionAsuntos.ASAMBLEA) {
                ContenidoAsamblea(avisos = avisos)
            } else if (seccion == SeccionAsuntos.OBJETOS) {
                ContenidoObjetos(objetos)
            } else if (seccion in listOf(SeccionAsuntos.CONSEJOS, SeccionAsuntos.REPRESENTANTES, SeccionAsuntos.ORGANIZACIONES)) {
                ContenidoRepresentacion(seccion, alAbrir)
            } else if (seccion.enConstruccion) {
                EstadoVacio(
                    titulo = "En construcción",
                    mensaje = seccion.descripcion,
                    icono = Icons.Filled.Info,
                )
                if (seccion == SeccionAsuntos.CONSEJERIA || seccion == SeccionAsuntos.DENUNCIAS) {
                    Text(
                        text = "CampusDigital es un proyecto independiente. Si necesitas ayuda ahora, " +
                            "acude a los canales institucionales o a una persona de confianza. " +
                            "Esta pantalla no es un servicio de emergencia.",
                        modifier = Modifier.padding(horizontal = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    for (hija in seccion.hijos) {
                        TarjetaAsuntos(hija) { alAbrir(hija) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaAsuntos(seccion: SeccionAsuntos, alAbrir: () -> Unit) {
    TarjetaCampus(
        modifier = Modifier.fillMaxWidth().testTag("asuntos_${seccion.id}"),
        onClick = alAbrir,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (seccion.enConstruccion) Icons.Filled.Info else Icons.Filled.Groups,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            TextoTarjeta(
                titulo = seccion.titulo,
                detalle = if (seccion.enConstruccion) "En construcción" else "Explorar herramientas y espacios",
                modifier = Modifier.weight(1f),
            )
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}
