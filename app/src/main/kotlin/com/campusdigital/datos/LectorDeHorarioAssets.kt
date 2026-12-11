package com.campusdigital.datos

import android.content.res.AssetManager
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.PeriodoAcademico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Lee el paquete de horario incluido en el APK (plan 6.2 y 6.4).
 *
 * La ruta sigue el periodo (`assets/horarios/<clave>/`). Si el periodo no tiene
 * paquete se devuelve un fallo estable para que la pantalla muestre el enlace
 * al SIRA en lugar de inventar bloques.
 */
class LectorDeHorarioAssets(
    private val assets: AssetManager,
) {
    suspend fun leer(periodo: PeriodoAcademico): Resultado<List<BloqueHorario>> =
        withContext(Dispatchers.IO) {
            val carpeta = "horarios/${periodo.clave}"
            try {
                val manifiesto = leerTexto("$carpeta/manifiesto.json")
                val tabla = leerTexto("$carpeta/bloques.json")
                when (val paquete = LectorDePaqueteHorario.leer(manifiesto, tabla)) {
                    is Resultado.Fallo -> paquete
                    is Resultado.Exito ->
                        if (paquete.valor.periodo == periodo) {
                            Resultado.Exito(paquete.valor.bloques)
                        } else {
                            Resultado.Fallo(
                                ErrorDeOperacion(
                                    "horario_otro_periodo",
                                    "El paquete incluido no pertenece a ${periodo.clave}.",
                                ),
                            )
                        }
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

    private fun leerTexto(ruta: String): String = assets.open(ruta).bufferedReader(Charsets.UTF_8).use { it.readText() }
}
