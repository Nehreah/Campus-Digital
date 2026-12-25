package com.campusdigital.feature.asuntos

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun ContenidoObjetos(acceso: AccesoObjetosUi?) {
    var resultado by remember(acceso) { mutableStateOf<ResultadoObjetosUi?>(null) }
    var carga by remember(acceso) { mutableStateOf(true) }
    var solicitud by remember(acceso) { mutableIntStateOf(0) }
    var consulta by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("") }
    var pagina by rememberSaveable { mutableIntStateOf(0) }
    var reporte by remember { mutableStateOf<EstadoObjetoUi?>(null) }
    var errorCorreo by remember { mutableStateOf(false) }
    val contexto = LocalContext.current
    val correo = acceso?.correo

    LaunchedEffect(acceso, solicitud) {
        carga = true
        try {
            resultado = acceso?.cargar(actualizar = solicitud > 0)
                ?: ResultadoObjetosUi.NoDisponible("Catálogo aún no configurado.")
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { resultado = ResultadoObjetosUi.NoDisponible("No se pudo consultar el catálogo.") }
        finally { carga = false }
    }
    val catalogo = (resultado as? ResultadoObjetosUi.Disponible)?.catalogo
    LaunchedEffect(catalogo) {
        if (catalogo != null) {
            while (System.currentTimeMillis() / 1000L < catalogo.expira) delay(1000)
            resultado = ResultadoObjetosUi.NoDisponible("El catálogo ha caducado. Actualiza para consultar avisos vigentes.")
        }
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Avisos informativos. CampusDigital no certifica la propiedad ni la entrega de los objetos.",
            style = MaterialTheme.typography.bodyMedium)
        BotonCampus(
            texto = "Actualizar catálogo",
            tipo = TipoBoton.SECUNDARIO,
            onClick = { carga = true; solicitud++ },
            habilitado = !carga && acceso?.catalogoConfigurado == true,
            modifier = Modifier.fillMaxWidth().testTag("objetos_actualizar"),
        )
        if (carga) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (catalogo == null) {
            if (!carga) Text((resultado as? ResultadoObjetosUi.NoDisponible)?.mensaje ?: "Catálogo no disponible.")
        } else {
            if (catalogo.desdeCache) Text("Copia local verificada", style = MaterialTheme.typography.labelMedium)
            if (catalogo.aviso) Text("No se pudo actualizar; se conserva la copia vigente. Revisa conexión y preferencia Wi-Fi.")
            OutlinedTextField(value = consulta, onValueChange = { consulta = it.take(160); pagina = 0 },
                modifier = Modifier.fillMaxWidth().testTag("objetos_buscar"), label = { Text("Buscar objeto o lugar") }, singleLine = true)
            // Dos filas para que todas las opciones sean alcanzables también con texto grande.
            val coloresChip = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (grupo in listOf(listOf(null, EstadoObjetoUi.PERDIDO), listOf(EstadoObjetoUi.ENCONTRADO, EstadoObjetoUi.ENTREGADO))) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (estado in grupo) {
                            val clave = estado?.name.orEmpty()
                            FilterChip(
                                selected = filtro == clave,
                                onClick = { filtro = clave; pagina = 0 },
                                label = { Text(estado?.etiqueta ?: "Todos") },
                                colors = coloresChip,
                                modifier = Modifier.testTag("objetos_filtro_${clave.ifEmpty { "todos" }}"),
                            )
                        }
                    }
                }
            }
            val lista = remember(catalogo, consulta, filtro) {
                filtrarObjetos(catalogo.objetos, consulta, EstadoObjetoUi.entries.firstOrNull { it.name == filtro })
            }
            Text("${lista.size} avisos", style = MaterialTheme.typography.titleMedium)
            if (lista.isEmpty()) Text(if (catalogo.objetos.isEmpty()) "El catálogo vigente no contiene avisos." else "No hay coincidencias con estos filtros.")
            val paginas = ((lista.size + 9) / 10).coerceAtLeast(1)
            val actual = pagina.coerceIn(0, paginas - 1)
            for (objeto in lista.drop(actual * 10).take(10)) key(objeto.id) { TarjetaObjeto(objeto) }
            if (paginas > 1) {
                Text("Página ${actual + 1} de $paginas")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonCampus(texto = "Anterior", tipo = TipoBoton.SECUNDARIO, onClick = { pagina = actual - 1 }, habilitado = actual > 0)
                    BotonCampus(texto = "Siguiente", tipo = TipoBoton.SECUNDARIO, onClick = { pagina = actual + 1 }, habilitado = actual + 1 < paginas)
                }
            }
        }
        HorizontalDivider()
        Text("Reportar un objeto", style = MaterialTheme.typography.titleLarge)
        Text("Se abrirá un borrador en tu aplicación de correo. Revisa qué información compartes; no incluyas datos personales o documentos de identidad. CampusDigital no envía el correo automáticamente.")
        if (correo == null) Text("El buzón de recepción todavía no está configurado.")
        for (estado in listOf(EstadoObjetoUi.PERDIDO, EstadoObjetoUi.ENCONTRADO)) {
            BotonCampus(
                texto = "Reportar objeto ${estado.etiqueta.lowercase()}",
                tipo = TipoBoton.SECUNDARIO,
                onClick = { reporte = estado; errorCorreo = false },
                habilitado = correo != null,
                modifier = Modifier.fillMaxWidth().testTag("objetos_reportar_${estado.name}"),
            )
        }
        if (errorCorreo) Text("No se pudo abrir una aplicación de correo. No se ha enviado ningún reporte.")
    }
    val tipo = reporte
    if (tipo != null && correo != null) {
        val (asunto, cuerpo) = plantillaReporteObjeto(tipo)
        AlertDialog(onDismissRequest = { reporte = null }, title = { Text("Abrir borrador de correo") },
            text = { Text("Destinatario: $correo\n\nAsunto: $asunto\n\nSe abrirá una plantilla sin tus datos de perfil. Podrás editarla, revisar el destinatario y decidir si enviarla.") },
            confirmButton = {
                BotonCampus(
                    texto = "Abrir correo",
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.testTag("objetos_confirmar_correo"),
                    onClick = {
                        reporte = null
                        val uri = Uri.parse("mailto:${Uri.encode(correo, "@")}?subject=${Uri.encode(asunto)}&body=${Uri.encode(cuerpo)}")
                        try { contexto.startActivity(Intent(Intent.ACTION_SENDTO, uri)) }
                        catch (_: ActivityNotFoundException) { errorCorreo = true }
                        catch (_: SecurityException) { errorCorreo = true }
                    },
                )
            },
            dismissButton = { BotonCampus(texto = "Cancelar", tipo = TipoBoton.TEXTO, onClick = { reporte = null }) })
    }
}

@Composable
private fun TarjetaObjeto(objeto: ObjetoUi) {
    TarjetaCampus(Modifier.fillMaxWidth().testTag("objeto_${objeto.id}")) {
        Text(objeto.estado.etiqueta, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(objeto.titulo, style = MaterialTheme.typography.titleMedium)
        objeto.foto?.let { FotoObjeto(it) }
        Text(objeto.descripcion, style = MaterialTheme.typography.bodyMedium)
        objeto.lugar?.let { Text("Lugar: $it", style = MaterialTheme.typography.bodySmall) }
        objeto.fecha?.let { Text("Fecha: $it", style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun FotoObjeto(foto: FotoObjetoUi) {
    val bitmap by produceState<Bitmap?>(null, foto.hash, foto.ancho, foto.alto) {
        value = withContext(Dispatchers.IO) {
            try {
                foto.bytes()?.let { bytes ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth != foto.ancho || bounds.outHeight != foto.alto ||
                        bounds.outWidth !in 1..4096 || bounds.outHeight !in 1..4096) null else {
                        var muestra = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / muestra > 512) muestra *= 2
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = muestra })
                    }
                }
            } catch (_: RuntimeException) { null }
        }
    }
    val imagen = bitmap
    if (imagen != null) Image(imagen.asImageBitmap(), contentDescription = foto.alt,
        modifier = Modifier.fillMaxWidth().height(148.dp), contentScale = ContentScale.Fit)
    else Text("Imagen no disponible · ${foto.alt}", style = MaterialTheme.typography.bodySmall)
    Text("Crédito: ${foto.atribucion}", style = MaterialTheme.typography.bodySmall)
}
