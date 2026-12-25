package com.campusdigital.feature.campus

import android.content.ActivityNotFoundException
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.core.model.campus.FotoCampus
import com.campusdigital.core.model.campus.ThumbHash
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private sealed interface EstadoGaleria {
    data object Cargando : EstadoGaleria
    data object Error : EstadoGaleria
    data class Lista(val fotos: List<FotoCampus>) : EstadoGaleria
}

@Composable
internal fun PantallaDetalleEdificio(
    edificio: EdificioCampus,
    cargarFotos: suspend (String) -> List<FotoCampus>,
    alVolver: () -> Unit,
    alRuta: () -> Unit = {},
) = key(edificio.codigo) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("detalle-campus"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            BotonCampus(texto = "Volver al campus", onClick = alVolver, tipo = TipoBoton.TEXTO)
            Text("${edificio.codigo} · Zona ${edificio.zona.clave}", style = MaterialTheme.typography.labelLarge)
            Text(edificio.nombreCompleto, style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() })
            Text(edificio.categorias.joinToString(" · ") { it.etiqueta }.ifBlank { "Sin categoría documentada" })
        }
        item {
            TarjetaCampus {
                Text("Información referencial", style = MaterialTheme.typography.titleMedium)
                Text("Ficha derivada del inventario y sus fuentes. No constituye información oficial ni garantiza el acceso al lugar.")
                Text("Estado del inventario: ${edificio.estado.clave}")
                Text("Estado según carpetas: ${edificio.estadoSegunCarpetas.clave}")
                if (edificio.esProyectadoOPendiente()) {
                    Text("Proyectado o pendiente de confirmación. No se presenta como construido.", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        item {
            if (edificio.esProyectadoOPendiente()) Text("Sin fotografías: registro proyectado o pendiente.")
            else GaleriaEdificio(edificio.codigo, cargarFotos)
        }
        item {
            TarjetaCampus {
                TituloFicha("Descripción")
                Text(edificio.descripcion.ifBlank { "No hay una descripción documentada." })
                TituloFicha("Pertenece a")
                Text(edificio.edificioPrincipal.ifBlank { "No documentado" })
                edificio.nombrePropio?.takeIf { it.isNotBlank() }?.let { Text("Nombre propio: $it") }
                edificio.nomenclaturaPrevia?.takeIf { it.isNotBlank() }?.let { Text("Nomenclatura anterior: $it") }
                Text("Zona: ${edificio.nombreZona.ifBlank { edificio.zona.descripcion }}")
                TituloFicha("Dependencias")
                if (edificio.dependencias.isEmpty()) Text("No documentadas")
                edificio.dependencias.forEach { Text(it) }
                if (edificio.dependenciasLeyenda.isNotEmpty()) {
                    TituloFicha("Dependencias según la leyenda")
                    edificio.dependenciasLeyenda.forEach { Text(it) }
                }
            }
        }
        item {
            TarjetaCampus {
                TituloFicha("Ubicación referencial")
                val ubicacion = edificio.ubicacion
                if (ubicacion == null) Text("No hay coordenadas documentadas.")
                else {
                    Text("Latitud: ${ubicacion.latitud} · Longitud: ${ubicacion.longitud}")
                    Text("Precisión: ${ubicacion.precision.ifBlank { "No documentada" }}")
                    Text("Método: ${ubicacion.metodo.ifBlank { "No documentado" }}")
                }
                if (!edificio.esProyectadoOPendiente()) {
                    BotonCampus(texto = "Cómo llegar", onClick = alRuta, tipo = TipoBoton.TEXTO)
                }
                Text("Las rutas requieren accesos y senderos documentados.", style = MaterialTheme.typography.bodySmall)
            }
        }
        item {
            TarjetaCampus {
                TituloFicha("Fuentes de la ficha")
                if (edificio.fuentes.isEmpty()) Text("No hay referencias registradas.")
                edificio.fuentes.forEach { fuente ->
                    Text(fuente)
                    enlaceFuenteCampus(fuente)?.let { EnlaceFuente(it, "Abrir fuente") }
                }
            }
        }
    }
}

@Composable
private fun TituloFicha(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable
private fun GaleriaEdificio(codigo: String, cargarFotos: suspend (String) -> List<FotoCampus>) {
    var intento by remember { mutableIntStateOf(0) }
    var estado by remember(codigo, cargarFotos) { mutableStateOf<EstadoGaleria>(EstadoGaleria.Cargando) }
    var indice by rememberSaveable(codigo) { mutableIntStateOf(0) }
    LaunchedEffect(codigo, cargarFotos, intento) {
        estado = EstadoGaleria.Cargando
        estado = try {
            EstadoGaleria.Lista(fotosDeEdificio(codigo, cargarFotos(codigo)))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            EstadoGaleria.Error
        }
    }
    TarjetaCampus {
        TituloFicha("Galería fotográfica")
        when (val actual = estado) {
            EstadoGaleria.Cargando -> CircularProgressIndicator()
            EstadoGaleria.Error -> {
                Text("No fue posible leer las fotografías locales.")
                BotonCampus(texto = "Reintentar galería", onClick = { intento++ }, tipo = TipoBoton.TEXTO)
            }
            is EstadoGaleria.Lista -> {
                if (actual.fotos.isEmpty()) Text("No hay fotografías locales con atribución disponible.")
                else {
                    val posicion = indice.coerceIn(actual.fotos.indices)
                    val foto = actual.fotos[posicion]
                    key(foto.archivoDetalle) { FotografiaLocal(foto, posicion + 1) }
                    Text("Fotografía ${posicion + 1} de ${actual.fotos.size}", style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        BotonCampus(
                            texto = "Anterior",
                            onClick = { indice = posicion - 1 },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = posicion > 0,
                        )
                        BotonCampus(
                            texto = "Siguiente",
                            onClick = { indice = posicion + 1 },
                            tipo = TipoBoton.SECUNDARIO,
                            habilitado = posicion < actual.fotos.lastIndex,
                        )
                    }
                    TituloFicha("Atribución")
                    Text("Autor: ${foto.autor}")
                    Text("Licencia: ${foto.licencia}")
                    Text("Fuente: ${foto.fuente}")
                    Text("Fecha: ${foto.fecha}")
                    if (foto.esPanoramica) Text("Fotografía panorámica · vista plana")
                    Text(foto.urlFuente, style = MaterialTheme.typography.bodySmall)
                    enlaceFuenteCampus(foto.urlFuente)?.let { EnlaceFuente(it, "Consultar fuente original") }
                }
            }
        }
    }
}

private sealed interface ImagenLocal {
    data object Cargando : ImagenLocal
    data object Ausente : ImagenLocal
    data class Disponible(val bitmap: Bitmap, val miniatura: Boolean) : ImagenLocal
}

@Composable
private fun FotografiaLocal(foto: FotoCampus, numero: Int) {
    val assets = LocalContext.current.assets
    val imagen by produceState<ImagenLocal>(ImagenLocal.Cargando, assets, foto) {
        value = withContext(Dispatchers.IO) {
            val detalle = rutaFotoCampus(foto.codigoEdificio, foto.archivoDetalle)?.let { decodificar(assets, it) }
            if (detalle != null) ImagenLocal.Disponible(detalle, false)
            else {
                val mini = rutaFotoCampus(foto.codigoEdificio, foto.archivoMiniatura)?.let { decodificar(assets, it) }
                if (mini == null) ImagenLocal.Ausente else ImagenLocal.Disponible(mini, true)
            }
        }
    }
    when (val actual = imagen) {
        ImagenLocal.Cargando -> {
            val marcador = remember(foto.thumbHash) {
                ThumbHash.decodificarAArgb(foto.thumbHash)?.let {
                    Bitmap.createBitmap(it, ThumbHash.ANCHO_MUESTRA, ThumbHash.ALTO_MUESTRA, Bitmap.Config.ARGB_8888).asImageBitmap()
                }
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 150.dp), contentAlignment = Alignment.Center) {
                if (marcador != null) Image(marcador, null, Modifier.fillMaxWidth().heightIn(max = 220.dp), contentScale = ContentScale.FillBounds)
                CircularProgressIndicator()
            }
        }
        ImagenLocal.Ausente -> Text("Archivo de imagen no disponible. Se conserva su atribución.")
        is ImagenLocal.Disponible -> {
            val bitmap = remember(actual.bitmap) { actual.bitmap.asImageBitmap() }
            Image(bitmap, "Fotografía $numero del edificio ${foto.codigoEdificio}",
                Modifier.fillMaxWidth().heightIn(max = 320.dp), contentScale = ContentScale.Fit)
            if (actual.miniatura) Text("Vista de baja resolución: falta la imagen de detalle.")
        }
    }
}

/** Limita dimensiones decodificadas incluso si un recurso está dañado o mal generado. */
private fun decodificar(assets: AssetManager, ruta: String): Bitmap? = try {
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    assets.open(ruta).use { BitmapFactory.decodeStream(it, null, limites) }
    if (limites.outWidth <= 0 || limites.outHeight <= 0) null
    else {
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / muestra > 1280) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        assets.open(ruta).use { BitmapFactory.decodeStream(it, null, opciones) }
    }
} catch (_: java.io.IOException) { null }
catch (_: IllegalArgumentException) { null }

@Composable
private fun EnlaceFuente(url: String, etiqueta: String) {
    val uriHandler = LocalUriHandler.current
    var error by remember(url) { mutableStateOf(false) }
    BotonCampus(
        texto = etiqueta,
        tipo = TipoBoton.TEXTO,
        onClick = {
            error = try {
                uriHandler.openUri(url)
                false
            } catch (_: IllegalArgumentException) { true }
            catch (_: ActivityNotFoundException) { true }
            catch (_: SecurityException) { true }
        },
    )
    if (error) Text("No se pudo abrir el enlace. Consulta la URL indicada.")
}
