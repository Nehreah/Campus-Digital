// Adaptado del minimapa de PsicoRuta, revisión 04.
package com.campusdigital.feature.campus.melendez

import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.*
import android.database.sqlite.SQLiteDatabase
import java.io.File
import kotlin.math.*

internal fun coordenada(p: Punto, z: Int): Pair<Double,Double> {
    val lon = p.x/111120 - 76.538
    val lat = Math.toRadians(3.381 - p.y/110580)
    val n = (1 shl z).toDouble()
    return (lon+180)/360*n to (1-asinh(tan(lat))/PI)*.5*n
}

internal fun esquina(x: Int, y: Int, z: Int): Punto {
    val n = (1 shl z).toDouble()
    return Punto.gps(Math.toDegrees(atan(sinh(PI*(1-2*y/n)))),x/n*360-180)
}

internal data class Cobertura(val z: Int,val columnas: IntRange,val filas: IntRange)
internal data class Tesela(val imagen: ImageBitmap,val desde: Punto,val hasta: Punto)

internal fun cobertura(a: Punto,b: Punto,escala: Float): Cobertura {
    var z = log2(156000.0*escala).roundToInt().coerceIn(15,19)
    while (true) {
        val min = coordenada(a,z)
        val max = coordenada(b,z)
        val izq = coordenada(Punto.gps(3.381,-76.539),z)
        val der = coordenada(Punto.gps(3.367,-76.528),z)
        val xs = maxOf(min.first.toInt(),izq.first.toInt())..minOf(max.first.toInt(),der.first.toInt())
        val ys = maxOf(min.second.toInt(),izq.second.toInt())..minOf(max.second.toInt(),der.second.toInt())
        if (xs.count()*ys.count() <= 36 || z == 15) return Cobertura(z,xs,ys)
        z--
    }
}

@Composable
internal fun fondoLocal(
    archivo: File?, tam: IntSize, foco: List<Double>, pan: Offset, zoom: Float, rotar: Boolean = false
): List<Tesela> {
    if (archivo == null || tam.width <= 0 || tam.height <= 0) return emptyList()
    val escala = min(tam.width/foco[2],tam.height/foco[3]).toFloat()*.78f*zoom
    fun punto(x: Int,y: Int) = Punto(foco[0]+(x-tam.width/2f-pan.x)/escala,
        foco[1]+(y-tam.height/2f-pan.y)/escala)
    val zona = if (rotar) {
        // Cubrir las esquinas al girar incluso si se desplazó la cámara.
        val radio = hypot(tam.width / 2.0 + abs(pan.x), tam.height / 2.0 + abs(pan.y)) / escala
        cobertura(Punto(foco[0]-radio,foco[1]-radio), Punto(foco[0]+radio,foco[1]+radio), escala)
    } else cobertura(punto(0,0),punto(tam.width,tam.height),escala)
    val imagenes by produceState(emptyList<Tesela>(),archivo,zona) {
        delay(70)
        value = withContext(Dispatchers.IO) {
            try {
                val db = SQLiteDatabase.openDatabase(archivo.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
                try {
                    val lista = mutableListOf<Tesela>()
                    val z = zona.z
                    for (x in zona.columnas) for (y in zona.filas) {
                        ensureActive()
                        val fila = (1 shl z) - 1 - y
                        val bytes = db.rawQuery(
                            "SELECT tile_data FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=?",
                            arrayOf(z.toString(), x.toString(), fila.toString()),
                        ).use { if (it.moveToFirst()) it.getBlob(0) else null }
                            ?: return@withContext emptyList()
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: return@withContext emptyList()
                        lista.add(Tesela(bmp.asImageBitmap(),esquina(x,y,z),esquina(x+1,y+1,z)))
                    }
                    lista
                } finally { db.close() }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { emptyList() }
        }
    }
    return imagenes
}
