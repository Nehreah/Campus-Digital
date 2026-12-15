package com.campusdigital.core.domain.campus

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.math.roundToLong

/** Lee el contrato GeoJSON v1 de M13.4. La revisión y atribución de la fuente son externas. */
object LectorGrafoPeatonal {
    private const val MAX_BYTES = 8 * 1024 * 1024

    fun leer(bytes: ByteArray): Resultado<GrafoPeatonal> {
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) return fallo("grafo_tamano", "El archivo de senderos está vacío o supera 8 MiB.")
        return try {
            Resultado.Exito(parsear(Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject))
        } catch (_: SerializationException) {
            fallo("grafo_invalido", "El archivo de senderos no es GeoJSON válido.")
        } catch (_: IllegalArgumentException) {
            fallo("grafo_invalido", "El archivo de senderos no cumple el contrato de datos.")
        } catch (_: IllegalStateException) {
            fallo("grafo_invalido", "El archivo de senderos no cumple el contrato de datos.")
        } catch (_: CharacterCodingException) {
            fallo("grafo_utf8", "El archivo de senderos no está codificado en UTF-8.")
        }
    }

    private fun fallo(codigo: String, mensaje: String) = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
    private fun JsonObject.campo(k: String) = requireNotNull(this[k])
    private fun JsonObject.texto(k: String): String = campo(k).jsonPrimitive.let { require(it.isString); it.content.also { v -> require(v.isNotBlank()) } }
    private fun JsonObject.opcional(k: String): String? = this[k]?.let { if (it == JsonNull) null else texto(k) }
    private fun numero(e: JsonElement): Double = e.jsonPrimitive.let { require(!it.isString); it.double.also { d -> require(d.isFinite()) } }
    private fun posicion(e: JsonElement): List<Double> = e.jsonArray.map(::numero).also { require(it.size == 2) }
    private fun entero(o: JsonObject, k: String): Int = o.campo(k).jsonPrimitive.let { require(!it.isString); it.int }

    private fun parsear(raiz: JsonObject): GrafoPeatonal {
        require(raiz.texto("type") == "FeatureCollection")
        val meta = raiz.campo("campus_graph").jsonObject
        require(entero(meta, "version") == 1)
        val conexoDeclarado = meta.campo("conexo_dirigido").jsonPrimitive.let { require(!it.isString); it.boolean }
        require(meta.texto("licencia") == "ODbL 1.0" && meta.texto("fuente").isNotBlank() && meta.texto("atribucion").isNotBlank())
        require(Regex("[a-f0-9]{64}").matches(meta.texto("osm_sha256")))
        meta.opcional("correcciones_sha256")?.let { require(Regex("[a-f0-9]{64}").matches(it)) }
        val bbox = raiz.campo("bbox").jsonArray.map(::numero)
        require(bbox.size == 4 && bbox[0] >= -76.7 && bbox[2] <= -76.4 && bbox[1] >= 3.2 && bbox[3] <= 3.6 &&
            bbox[0] < bbox[2] && bbox[1] < bbox[3] && bbox[2] - bbox[0] <= .08 && bbox[3] - bbox[1] <= .08)
        val features = raiz.campo("features").jsonArray
        require(features.size <= 150_000)
        val nodos = mutableMapOf<String, NodoPeatonal>()
        val tramosJson = mutableListOf<JsonObject>()
        val ids = mutableSetOf<String>()
        for (e in features) {
            val f = e.jsonObject; require(f.texto("type") == "Feature" && ids.add(f.texto("id")))
            val p = f.campo("properties").jsonObject
            val g = f.campo("geometry").jsonObject
            when (p.texto("clase")) {
                "nodo" -> {
                    require(g.texto("type") == "Point")
                    val id = p.texto("id"); require(id.matches(Regex("[1-9][0-9]*")) && f.texto("id") == "n:$id")
                    val (lon, lat) = posicion(g.campo("coordinates"))
                    require(lon in bbox[0]..bbox[2] && lat in bbox[1]..bbox[3])
                    require(nodos.put(id, NodoPeatonal(id, lon, lat)) == null)
                }
                "tramo" -> tramosJson.add(f)
                else -> error("Clase inválida")
            }
        }
        require(nodos.size == entero(meta, "nodos") && tramosJson.size == entero(meta, "tramos") && tramosJson.isNotEmpty())
        val tramos = tramosJson.map { f ->
            val p = f.campo("properties").jsonObject; val g = f.campo("geometry").jsonObject
            val a = requireNotNull(nodos[p.texto("desde")]); val b = requireNotNull(nodos[p.texto("hasta")])
            require(g.texto("type") == "LineString")
            val coords = g.campo("coordinates").jsonArray.map(::posicion)
            require(coords == listOf(listOf(a.longitud, a.latitud), listOf(b.longitud, b.latitud)))
            val mm = numero(p.campo("metros")) * 1000
            require(mm > 0 && abs(mm - mm.roundToLong()) < .00001 && abs(mm - distanciaMm(a, b)) <= .501)
            val d = when (p.texto("direccion")) {
                "ambos" -> DireccionPeatonal.AMBOS
                "ida" -> DireccionPeatonal.IDA
                "vuelta" -> DireccionPeatonal.VUELTA
                else -> error("Dirección inválida")
            }
            TramoPeatonal(f.texto("id"), a.id, b.id, mm.roundToLong(), d,
                p.campo("escaleras").jsonPrimitive.let { require(!it.isString); it.boolean }, p.opcional("superficie"), p.texto("silla_ruedas"))
        }
        // No confiar solo en la declaración de conectividad del archivo.
        fun verificar(inverso: Boolean): Boolean {
            val ady = nodos.keys.associateWith { mutableListOf<String>() }
            fun arco(a: String, b: String) { if (inverso) ady.getValue(b).add(a) else ady.getValue(a).add(b) }
            for (t in tramos) {
                if (t.direccion != DireccionPeatonal.VUELTA) arco(t.desde, t.hasta)
                if (t.direccion != DireccionPeatonal.IDA) arco(t.hasta, t.desde)
            }
            val vistos = mutableSetOf(nodos.keys.first()); val cola = vistos.toMutableList()
            while (cola.isNotEmpty()) for (id in ady.getValue(cola.removeAt(cola.lastIndex))) if (vistos.add(id)) cola.add(id)
            return vistos.size == nodos.size
        }
        val conexoReal = verificar(false) && verificar(true)
        require(conexoDeclarado == conexoReal)
        return GrafoPeatonal(nodos.values.toList(), tramos, ProcedenciaGrafo(
            meta.texto("fuente"), meta.texto("licencia"), meta.texto("atribucion"),
            meta.texto("osm_sha256"), meta.opcional("correcciones_sha256"),
        ))
    }
}
