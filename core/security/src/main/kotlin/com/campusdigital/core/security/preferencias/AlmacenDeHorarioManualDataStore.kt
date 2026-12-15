package com.campusdigital.core.security.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import kotlinx.coroutines.flow.first
import java.io.IOException

/**
 * Guarda los bloques manuales del horario dentro del DataStore cifrado (6.5).
 *
 * Cada bloque es una preferencia independiente: la clave lleva el periodo, la
 * asignatura, el grupo, el día y la hora de inicio; el valor (nombre, fin y
 * espacio) viaja cifrado con AEAD. No se escribe nada en claro y el archivo no
 * crece con estructuras anidadas.
 */
class AlmacenDeHorarioManualDataStore(
    private val datos: DataStore<Preferences>,
    private val cifrador: CifradorDePreferencias,
) : RepositorioDeHorarioManual {
    override suspend fun bloques(periodo: PeriodoAcademico): List<BloqueHorario> {
        // Un fallo de lectura no equivale a una lista vacía.
        val preferencias = datos.data.first()
        val prefijoPeriodo = listOf(PREFIJO, periodo.anioInicio, periodo.mesInicio.numero,
            periodo.anioFin, periodo.mesFin.numero).joinToString(SEPARADOR_DE_CLAVE) + SEPARADOR_DE_CLAVE
        return preferencias
            .asMap()
            .keys
            .filter { clave -> clave.name.startsWith(prefijoPeriodo) }
            .map { clave -> leerBloque(clave.name, preferencias) ?: throw IOException("Bloque manual no legible") }
            .filter { it.periodo == periodo }
            .sortedWith(compareBy({ it.dia }, { it.inicio }, { it.fin }, { it.codigo }, { it.grupo }))
    }

    override suspend fun guardar(bloque: BloqueHorario): Resultado<Unit> {
        if (bloque.dia == null || bloque.inicio == null || bloque.fin == null) {
            return Resultado.Fallo(
                ErrorDeOperacion(
                    "horario_manual_invalido",
                    "Un bloque manual necesita día, hora de inicio y hora de fin.",
                ),
            )
        }
        val clave = claveDe(bloque)
        val valor =
            listOf(
                bloque.asignatura,
                bloque.fin.toString(),
                bloque.edificio.orEmpty(),
                bloque.aula.orEmpty(),
            ).joinToString(SEPARADOR_DE_CAMPOS)
        return try {
            datos.edit { preferencias ->
                preferencias[stringPreferencesKey(clave)] = cifrador.cifrar(valor, clave)
            }
            Resultado.Exito(Unit)
        } catch (_: IOException) {
            Resultado.Fallo(
                ErrorDeOperacion(
                    "horario_manual_no_guardado",
                    "No se pudo guardar el bloque manual en este dispositivo.",
                ),
            )
        }
    }

    override suspend fun borrar(bloque: BloqueHorario) {
        datos.edit { preferencias ->
            preferencias.remove(stringPreferencesKey(claveDe(bloque)))
        }
    }

    @Suppress("CyclomaticComplexMethod", "ReturnCount")
    private fun leerBloque(
        nombre: String,
        preferencias: Preferences,
    ): BloqueHorario? {
        if (!nombre.startsWith(PREFIJO)) return null
        val partes = nombre.split(SEPARADOR_DE_CLAVE)
        if (partes.size != PARTES_DE_CLAVE) return null
        val anioInicio = partes[1].toIntOrNull() ?: return null
        val mesInicio = MesAcademico.desdeNumero(partes[2].toIntOrNull() ?: return null) ?: return null
        val anioFin = partes[3].toIntOrNull() ?: return null
        val mesFin = MesAcademico.desdeNumero(partes[4].toIntOrNull() ?: return null) ?: return null
        val dia = enumValues<DiaDeHorario>().firstOrNull { it.name == partes[7] } ?: return null
        val inicio = partes[8].toIntOrNull() ?: return null
        val descifrado =
            preferencias[stringPreferencesKey(nombre)]?.let { cifrado ->
                cifrador.descifrar(cifrado, nombre)
            }
        if (descifrado == null) return null
        val campos = descifrado.split(SEPARADOR_DE_CAMPOS)
        if (campos.size != CAMPOS_DE_VALOR) return null
        val fin = campos[1].toIntOrNull() ?: return null
        if (inicio >= fin) return null
        return BloqueHorario(
            periodo = PeriodoAcademico(anioInicio, mesInicio, anioFin, mesFin),
            codigo = partes[5],
            grupo = partes[6],
            asignatura = campos[0],
            dia = dia,
            inicio = inicio,
            fin = fin,
            edificio = campos[2].takeIf(String::isNotBlank),
            aula = campos[3].takeIf(String::isNotBlank),
            tipo = TipoDeBloqueHorario.AULA,
        )
    }

    private fun claveDe(bloque: BloqueHorario): String =
        listOf(
            PREFIJO,
            bloque.periodo.anioInicio.toString(),
            bloque.periodo.mesInicio.numero
                .toString(),
            bloque.periodo.anioFin.toString(),
            bloque.periodo.mesFin.numero
                .toString(),
            bloque.codigo,
            bloque.grupo,
            bloque.dia?.name.orEmpty(),
            bloque.inicio?.toString().orEmpty(),
        ).joinToString(SEPARADOR_DE_CLAVE)

    private companion object {
        const val PREFIJO = "horario_manual"
        const val SEPARADOR_DE_CLAVE = "|"
        const val SEPARADOR_DE_CAMPOS = "\t"
        const val PARTES_DE_CLAVE = 9
        const val CAMPOS_DE_VALOR = 4
    }
}
