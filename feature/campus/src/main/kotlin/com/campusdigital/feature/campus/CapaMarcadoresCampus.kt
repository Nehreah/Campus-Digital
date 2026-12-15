package com.campusdigital.feature.campus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.maps.Style
import org.maplibre.android.style.sources.GeoJsonSource

internal const val FUENTE_MARCADORES = "catalogo-puntos"
internal const val CAPA_MARCADORES = "catalogo-iconos"

internal val iconosCampus = linkedMapOf(
    "deporte" to ("D" to "#28664B"), "arte_cultura" to ("A" to "#964C78"),
    "academico" to ("E" to "#4159A4"), "salud" to ("+" to "#A53C42"),
    "investigacion" to ("I" to "#7852A4"), "servicios" to ("S" to "#825B26"),
    "general" to ("•" to "#475569"), "proyectado" to ("P" to "#60636A"),
)

/** Símbolos autocontenidos: no solicitan glifos, sprites ni imágenes externas. */
private fun simboloCampus(texto: String, color: String): Bitmap {
    val bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = Color.WHITE
    canvas.drawCircle(24f, 24f, 23f, p)
    p.color = Color.parseColor(color)
    canvas.drawCircle(24f, 24f, 20f, p)
    p.color = Color.WHITE
    p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    p.textAlign = Paint.Align.CENTER
    p.textSize = if (texto.length > 2) 16f else 23f
    canvas.drawText(texto, 24f, 24f - (p.ascent() + p.descent()) / 2, p)
    return bitmap
}

internal fun publicarMarcadores(style: Style, grupos: List<GrupoCampus>, instalados: MutableSet<String>) {
    val features = JSONArray()
    grupos.forEach { grupo ->
        val id = grupo.icono
        if (id !in instalados) {
            val (texto, color) = iconosCampus[id] ?: (if (grupo.puntos.size >= 100) "99+" else grupo.puntos.size.toString()) to "#263B60"
            style.addImage(id, simboloCampus(texto, color))
            instalados.add(id)
        }
        features.put(JSONObject().put("type", "Feature")
            .put("properties", JSONObject().put("grupo", grupo.id).put("icono", id))
            .put("geometry", JSONObject().put("type", "Point")
                .put("coordinates", JSONArray().put(grupo.longitud).put(grupo.latitud))))
    }
    style.getSourceAs<GeoJsonSource>(FUENTE_MARCADORES)?.setGeoJson(
        JSONObject().put("type", "FeatureCollection").put("features", features).toString(),
    )
}
