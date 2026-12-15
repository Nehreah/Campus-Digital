package com.campusdigital.feature.campus

import android.content.Context
import org.json.JSONObject
import java.io.InputStream
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.cos

internal data class CoordenadaCampus(val lon: Double, val lat: Double)
internal data class FiguraCampus(val capa: String, val puntos: List<CoordenadaCampus>, val estilo: String = "")
internal data class MapaLocal(
    val figuras: List<FiguraCampus>,
    val limites: ArchivoMapaCampus.Cabecera,
    val capas: Set<String>,
    val hashOsmNormalizado: String? = null,
    val perimetro: List<CoordenadaCampus> = emptyList(),
) {
    val tieneCartografia get() = figuras.isNotEmpty()
    fun contiene(lon: Double, lat: Double): Boolean {
        if (lon !in limites.oeste..limites.este || lat !in limites.sur..limites.norte) return false
        if (perimetro.isEmpty()) return true
        var dentro = false
        for ((a,b) in perimetro.zipWithNext()) {
            val dx = b.lon-a.lon; val dy = b.lat-a.lat
            if (kotlin.math.abs((lon-a.lon)*dy-(lat-a.lat)*dx) < 1e-12 &&
                lon in (minOf(a.lon,b.lon)-1e-9)..(maxOf(a.lon,b.lon)+1e-9) &&
                lat in (minOf(a.lat,b.lat)-1e-9)..(maxOf(a.lat,b.lat)+1e-9)) return true
            if ((a.lat>lat)!=(b.lat>lat) && lon < a.lon+(lat-a.lat)*dx/dy) dentro = !dentro
        }
        return dentro
    }
}

internal fun cargarMapa(contexto: Context): MapaLocal {
    fun leer(ruta: String, max: Int) = contexto.assets.open(ruta).use { entrada ->
        leerLimitado(entrada, max)
    }
    val hash = leer("mapa-campus/campus.vector.sha256", 65).decodeToString().trim()
    val bytes = leer("mapa-campus/campus.vector.json", 4 * 1024 * 1024)
    require(hash.matches(Regex("[0-9a-f]{64}")))
    require(MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) } == hash)
    return decodificarMapaVector(bytes.decodeToString(throwOnInvalidSequence = true))
}

private fun leerLimitado(entrada: InputStream, max: Int): ByteArray {
    val salida = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val leidos = entrada.read(buffer)
        if (leidos < 0) break
        require(salida.size() + leidos <= max)
        salida.write(buffer, 0, leidos)
    }
    return salida.toByteArray()
}

internal fun decodificarMapaVector(texto: String): MapaLocal {
    val json = JSONObject(texto)
    require(json.getInt("version") == 1 && json.getInt("escala") == 1_000_000)
    require(json.getString("licencia") == "ODbL 1.0" && json.getString("atribucion") == "© OpenStreetMap contributors")
    require(json.getString("fuente").isNotBlank() && json.getString("osm_sha256").matches(Regex("[0-9a-f]{64}")))
    val hashNormalizado = json.getString("osm_normalizado_sha256")
    require(hashNormalizado.matches(Regex("[0-9a-f]{64}")))
    val bbox = json.getJSONArray("bbox")
    require(bbox.length() == 4)
    fun entero(a: org.json.JSONArray, i: Int): Int {
        val n = a.get(i)
        require(n is Int || n is Long)
        val l = (n as Number).toLong()
        require(l in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong())
        return l.toInt()
    }
    val o = entero(bbox, 0) / 1e6; val s = entero(bbox, 1) / 1e6
    val e = entero(bbox, 2) / 1e6; val n = entero(bbox, 3) / 1e6
    require(o in -76.7..-76.4 && e in -76.7..-76.4 && s in 3.2..3.6 && n in 3.2..3.6 && e > o && n > s && e-o <= .08 && n-s <= .08)
    val b = ArchivoMapaCampus.Cabecera(o, s, e, n, 14, 20, 0L, 0, 1)
    val elementos = json.getJSONArray("elementos")
    require(elementos.length() in 1..20_000)
    var total = 0
    val figuras = List(elementos.length()) { i ->
        val item = elementos.getJSONObject(i)
        val capa = item.getString("capa")
        require(capa in setOf("campus_areas", "campus_agua", "campus_vias", "campus_edificios"))
        val p = item.getJSONArray("p")
        require(p.length() % 2 == 0 && p.length() >= 4 && p.length() <= 320_000)
        total += p.length()/2
        require(total <= 160_000)
        val pts = List(p.length()/2) { j ->
            val lon = entero(p, j*2) / 1e6; val lat = entero(p, j*2+1) / 1e6
            require(lon in o..e && lat in s..n)
            CoordenadaCampus(lon,lat)
        }
        if (capa != "campus_vias") require(pts.size >= 4 && pts.first() == pts.last() && pts.toSet().size >= 3)
        val estilo = item.optString("estilo", "")
        require(estilo.isEmpty() || (capa == "campus_vias" && estilo in setOf("sendero", "vehicular", "escaleras")))
        FiguraCampus(capa, pts, estilo)
    }
    val capas = figuras.map { it.capa }.toSet()
    require(capas.containsAll(setOf("campus_vias", "campus_edificios")))
    val perimetro = json.optJSONObject("perimetro_osm")?.let { limite ->
        require(limite.getLong("relacion") == 6119670L && limite.getInt("escala")==10_000_000)
        val p = limite.getJSONArray("p")
        require(p.length() in 8..20_000 && p.length()%2==0)
        val pts = List(p.length()/2) { i ->
            val lon=entero(p,i*2)/1e7; val lat=entero(p,i*2+1)/1e7
            require(lon in o..e && lat in s..n)
            CoordenadaCampus(lon,lat)
        }
        require(pts.first()==pts.last() && pts.toSet().size>=3)
        pts
    }.orEmpty()
    return MapaLocal(figuras,b,capas,hashNormalizado,perimetro)
}

/** Proyección local métrica equirectangular, adecuada únicamente a esta cobertura pequeña. */
internal class ProyeccionCampus(private val b: ArchivoMapaCampus.Cabecera) {
    private val k = 111_195.0
    private val kx = k * cos((b.sur+b.norte)/2 * PI/180)
    val ancho = (b.este-b.oeste)*kx
    val alto = (b.norte-b.sur)*k
    fun x(lon: Double): Double = (lon-b.oeste)*kx
    fun y(lat: Double): Double = (b.norte-lat)*k
}
