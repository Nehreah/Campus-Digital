package com.campusdigital.datos

import android.content.res.AssetManager
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.data.feed.CacheArchivosFeed
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.core.domain.academico.horario.PaqueteDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Lee el paquete de horario incluido en el APK como copia de respaldo (plan 6.2 y 9.7).
 *
 * Verifica la correspondencia del periodo y el SHA-256 de `bloques.json`
 * declarado en `manifiesto.json`.
 */
class LectorDeHorarioAssets(
    private val assets: AssetManager,
) {
    suspend fun leer(periodo: PeriodoAcademico): Resultado<List<BloqueHorario>> =
        when (val p = leerPaquete(periodo)) {
            is Resultado.Exito -> Resultado.Exito(p.valor.bloques)
            is Resultado.Fallo -> p
        }

    suspend fun leerPaquete(periodo: PeriodoAcademico): Resultado<PaqueteDeHorario> =
        withContext(Dispatchers.IO) {
            val carpeta = "horarios/${periodo.clave}"
            try {
                val manifiesto = leerBytes("$carpeta/manifiesto.json").decodeToString()
                val bytesTabla = leerBytes("$carpeta/bloques.json")
                when (val paquete = LectorDePaqueteHorario.leer(manifiesto, bytesTabla.decodeToString())) {
                    is Resultado.Fallo -> paquete
                    is Resultado.Exito -> validarPaquete(paquete.valor, bytesTabla, periodo)
                }
            } catch (_: IOException) {
                Resultado.Fallo(
                    ErrorDeOperacion(
                        "horario_no_incluido",
                        "No hay un horario incluido para ${periodo.clave}.",
                    ),
                )
            }
        }

    private fun validarPaquete(
        paquete: PaqueteDeHorario,
        bytesTabla: ByteArray,
        periodo: PeriodoAcademico,
    ): Resultado<PaqueteDeHorario> {
        val shaEsperado = paquete.sha256
        return when {
            paquete.periodo != periodo ->
                Resultado.Fallo(
                    ErrorDeOperacion(
                        "horario_otro_periodo",
                        "El paquete incluido no pertenece a ${periodo.clave}.",
                    ),
                )
            shaEsperado == null || CacheArchivosFeed.sha256Hex(bytesTabla) != shaEsperado ->
                Resultado.Fallo(
                    ErrorDeOperacion(
                        "horario_hash_invalido",
                        "La copia incluida del horario está alterada.",
                    ),
                )
            else -> Resultado.Exito(paquete)
        }
    }

    private fun leerBytes(ruta: String): ByteArray = assets.open(ruta).use { entrada ->
        val salida=java.io.ByteArrayOutputStream()
        val buffer=ByteArray(8192)
        while(true) {
            val n=entrada.read(buffer)
            if(n<0) break
            if(salida.size()+n>2*1024*1024) throw IOException("Horario demasiado grande")
            salida.write(buffer,0,n)
        }
        salida.toByteArray()
    }
}
