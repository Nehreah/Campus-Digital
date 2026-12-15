package com.campusdigital.datos

import android.content.Context
import com.campusdigital.core.data.feed.ClavesPublicasFeed
import java.net.URI
import org.json.JSONObject

/** Configuración empaquetada e independiente. La desactivación de red conserva las claves
 * de lectura local; no se admiten dominios de ejemplo ni claves públicas de vectores de prueba.
 */
internal data class ConfiguracionRemotaLocal(val origenes: List<String>, val claves: ClavesPublicasFeed?) {
    companion object {
        private val vacia = ConfiguracionRemotaLocal(emptyList(), null)
        private val clavesPrueba = setOf(
            "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a",
            "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c", "0".repeat(64))
        fun leer(contexto: Context, ruta: String): ConfiguracionRemotaLocal = runCatching {
            val texto = contexto.assets.open(ruta).use {
                val bytes=ByteArray(8193)
                var total=0
                while(total<bytes.size) {
                    val n=it.read(bytes,total,bytes.size-total)
                    if(n<0) break
                    total+=n
                }
                require(total<=8192)
                bytes.copyOf(total).decodeToString(throwOnInvalidSequence = true)
            }
            val json = JSONObject(texto)
            val obj = json.getJSONObject("claves_hex")
            require(obj.length() in 0..5)
            val crudas = obj.keys().asSequence().associateWith { id ->
                require(id.matches(Regex("[A-Za-z0-9_-]{1,32}")))
                val hex = obj.getString(id).lowercase()
                require(hex.matches(Regex("[0-9a-f]{64}")) && hex !in clavesPrueba)
                ByteArray(32) { i -> hex.substring(i*2,i*2+2).toInt(16).toByte() }
            }
            val claves = crudas.takeIf { it.isNotEmpty() }?.let { ClavesPublicasFeed.desdeClavesCrudas(it) }
            if (!json.getBoolean("habilitado") || claves == null) return ConfiguracionRemotaLocal(emptyList(), claves)
            val origenes = runCatching {
                val lista = json.getJSONArray("origenes")
                require(lista.length() in 1..5)
                (0 until lista.length()).map { i ->
                    val u=URI(lista.getString(i))
                    val host=requireNotNull(u.host).lowercase().trimEnd('.')
                    require(u.scheme=="https" && !host.endsWith(".example") && !host.endsWith(".invalid") &&
                        !host.endsWith(".test") && host !in setOf("localhost","example.com","example.org","example.net") &&
                        u.userInfo==null && u.query==null && u.fragment==null)
                    u.toString().trimEnd('/')
                }.distinct()
            }.getOrDefault(emptyList())
            ConfiguracionRemotaLocal(origenes, claves)
        }.getOrDefault(vacia)
    }
}
