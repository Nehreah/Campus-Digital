package com.campusdigital.datos

import android.content.Context
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import com.campusdigital.core.data.objetos.LecturaObjetos
import com.campusdigital.core.data.objetos.RepositorioObjetos
import com.campusdigital.core.domain.perfil.ValidadorDeCorreo
import com.campusdigital.core.model.feed.RepositorioAjustesFeed
import com.campusdigital.core.network.feed.ClienteHttpFeed
import com.campusdigital.feature.asuntos.*
import java.io.File
import java.util.Properties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Configuración local empaquetada, nunca obtenida del servidor de objetos. */
internal fun crearAccesoObjetos(contexto: Context, ajustes: RepositorioAjustesFeed): AccesoObjetosUi {
    val config = Properties().apply {
        try { contexto.assets.open("objetos/config.properties").use { load(it) } }
        catch (_: java.io.IOException) { clear() }
        catch (_: IllegalArgumentException) { clear() }
    }
    fun valor(nombre: String) = config.getProperty(nombre, "").trim()
    val correoConfigurado = valor("correo").takeIf { it.isNotBlank() && ValidadorDeCorreo.validar(it) == null }
    val url = valor("urlBase")
    val kid = valor("kid")
    val hex = valor("clavePublicaHex").lowercase(java.util.Locale.ROOT)
    val repo = if (Regex("[a-zA-Z0-9._-]{1,64}").matches(kid) && Regex("[0-9a-f]{64}").matches(hex) &&
        hex !in setOf("d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c", "0".repeat(64))) {
        try {
            val cruda = ByteArray(32) { hex.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
            RepositorioObjetos(ClienteHttpFeed(), ClavesPublicasFeed.desdeClavesCrudas(mapOf(kid to cruda)),
                url, File(contexto.filesDir, "objetos_cache"))
        } catch (_: IllegalArgumentException) { null } catch (_: java.security.GeneralSecurityException) { null }
    } else null
    return object : AccesoObjetosUi {
        override val correo = correoConfigurado
        override val catalogoConfigurado = repo != null
        override suspend fun cargar(actualizar: Boolean): ResultadoObjetosUi = withContext(Dispatchers.IO) {
            val repositorio = repo ?: return@withContext ResultadoObjetosUi.NoDisponible("Catálogo aún no configurado.")
            val ahora = System.currentTimeMillis() / 1000L
            if (!actualizar) {
                repositorio.leerSoloCache(ahora)?.let { disponible(it) }
                    ?: ResultadoObjetosUi.NoDisponible("No hay un catálogo vigente guardado. Actualiza cuando tengas conexión.")
            } else {
                val permitir = !ajustes.obtener().imagenesSoloWifi || FeedApp.esWifiActivo(contexto)
                when (val r = repositorio.sincronizar(ahora, permitir)) {
                    is Resultado.Exito -> disponible(r.valor)
                    is Resultado.Fallo -> ResultadoObjetosUi.NoDisponible("No se pudo obtener un catálogo vigente y verificado.")
                }
            }
        }
    }
}

private fun disponible(lectura: LecturaObjetos): ResultadoObjetosUi.Disponible = ResultadoObjetosUi.Disponible(
    CatalogoObjetosUi(lectura.catalogo.objetos.map { o ->
        ObjetoUi(o.id, o.titulo, o.descripcion, o.lugar, o.fecha, EstadoObjetoUi.valueOf(o.estado.name),
            o.imagen?.let { i -> FotoObjetoUi(i.sha256, i.ancho, i.alto, i.alt, i.atribucion) { lectura.imagen(i.sha256) } })
    }, lectura.catalogo.expira, lectura.desdeCache, lectura.advertencia != null),
)
