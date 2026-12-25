package com.campusdigital.feature.feed

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.feed.EntradaFeed
import com.campusdigital.core.domain.feed.ImagenFeed
import com.campusdigital.core.domain.feed.NivelEntradaFeed
import com.campusdigital.core.domain.feed.TipoEntradaFeed

/**
 * Tarjeta individual de una entrada del feed, con o sin imagen (plan 9.6).
 */
@Composable
internal fun TarjetaEntradaFeed(
    entrada: EntradaFeed,
    imagenBytes: ByteArray?,
    modifier: Modifier = Modifier,
    archivada: Boolean = false,
) {
    var expandida by remember(entrada.id) { mutableStateOf(false) }
    var enlacePendiente by remember { mutableStateOf<String?>(null) }
    val manejador = LocalUriHandler.current

    enlacePendiente?.takeUnless { archivada }?.let { url ->
        DialogoConfirmarEnlace(
            url = url,
            alCancelar = { enlacePendiente = null },
            alConfirmar = {
                enlacePendiente = null
                runCatching { manejador.openUri(url) }
            },
        )
    }

    TarjetaCampus(modifier = modifier.fillMaxWidth()) {
        if (archivada) Text("Aviso archivado · no vigente", style = MaterialTheme.typography.labelMedium)
        else EtiquetaDeEntrada(entrada.tipo, entrada.nivel)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = entrada.titulo, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = entrada.resumen,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val imagen = entrada.imagen
        if (imagen != null && imagenBytes != null) {
            Spacer(modifier = Modifier.height(8.dp))
            ImagenDeEntrada(imagen, imagenBytes)
        }
        if (expandida && !entrada.cuerpo.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = entrada.cuerpo.orEmpty(), style = MaterialTheme.typography.bodyMedium)
        }
        AccionesDeEntrada(
            tieneCuerpo = !entrada.cuerpo.isNullOrBlank(),
            expandida = expandida,
            alAlternarCuerpo = { expandida = !expandida },
            enlace = entrada.enlace.takeUnless { archivada },
            alAbrirEnlace = { enlacePendiente = it },
        )
    }
}

@Composable
private fun EtiquetaDeEntrada(
    tipo: TipoEntradaFeed,
    nivel: NivelEntradaFeed,
) {
    val etiquetaTipo =
        when (tipo) {
            TipoEntradaFeed.NOTICIA -> "Noticia"
            TipoEntradaFeed.NOTIFICACION -> "Notificación"
            TipoEntradaFeed.ALERTA -> "Alerta"
        }
    val etiquetaNivel =
        when (nivel) {
            NivelEntradaFeed.INFORMATIVO -> "Informativo"
            NivelEntradaFeed.IMPORTANTE -> "Importante"
            NivelEntradaFeed.CRITICO -> "Crítico"
        }
    val color =
        if (nivel == NivelEntradaFeed.CRITICO) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        }
    Text(text = "$etiquetaTipo · $etiquetaNivel", style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
private fun ImagenDeEntrada(
    imagen: ImagenFeed,
    bytes: ByteArray,
) {
    val bitmap = remember(bytes) {
        val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,info)
        if (info.outWidth !in 1..4096 || info.outHeight !in 1..4096) null else {
            var muestra = 1
            while (maxOf(info.outWidth,info.outHeight)/muestra > 768) muestra *= 2
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,BitmapFactory.Options().apply { inSampleSize = muestra })?.asImageBitmap()
        }
    }
    if (bitmap != null) {
        val relacion = (imagen.ancho.toFloat() / imagen.alto.toFloat()).coerceIn(0.5f, 3f)
        Column {
            Image(
                bitmap = bitmap,
                contentDescription = imagen.alt,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(relacion),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Imagen: ${imagen.atribucion}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AccionesDeEntrada(
    tieneCuerpo: Boolean,
    expandida: Boolean,
    alAlternarCuerpo: () -> Unit,
    enlace: String?,
    alAbrirEnlace: (String) -> Unit,
) {
    if (!tieneCuerpo && enlace == null) return
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (tieneCuerpo) {
            BotonCampus(
                texto = if (expandida) "Ver menos" else "Leer más",
                onClick = alAlternarCuerpo,
                tipo = TipoBoton.TEXTO,
            )
        }
        enlace?.let { url ->
            BotonCampus(texto = "Abrir enlace", onClick = { alAbrirEnlace(url) }, tipo = TipoBoton.TEXTO)
        }
    }
}

@Composable
private fun DialogoConfirmarEnlace(
    url: String,
    alCancelar: () -> Unit,
    alConfirmar: () -> Unit,
) {
    val dominio = remember(url) { runCatching { Uri.parse(url).host }.getOrNull().orEmpty().ifBlank { url } }
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Abrir enlace externo") },
        text = { Text("Se abrirá en el navegador externo el sitio: $dominio") },
        dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCancelar, tipo = TipoBoton.TEXTO) },
        confirmButton = { BotonCampus(texto = "Abrir", onClick = alConfirmar, tipo = TipoBoton.TEXTO) },
    )
}
