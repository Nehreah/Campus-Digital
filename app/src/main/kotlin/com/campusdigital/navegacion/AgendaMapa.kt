package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.database.campus.LectorDeCampusSqlite
import com.campusdigital.core.domain.academico.horario.EmparejadorDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.campus.EdificioCampus
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.campus.melendez.MapaMelendez
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private suspend fun <T> disponible(leer: suspend () -> List<T>): List<T> = try {
    leer()
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    emptyList()
}

internal data class EstadoAgendaMapa(
    val bloques: List<BloqueHorario> = emptyList(),
    val errorLectura: Boolean = false,
)

@Composable
internal fun recordarAgendaMapa(componente: ComponenteApp, claveRecarga: Any? = null): EstadoAgendaMapa {
    val estado by produceState(EstadoAgendaMapa(), componente, claveRecarga) {
        value = withContext(Dispatchers.IO) {
            try {
                val resultado = componente.repositorioAcademico.historial()
                if (resultado !is Resultado.Exito) {
                    return@withContext EstadoAgendaMapa(errorLectura = true)
                }
                val periodo = resultado.valor.lastOrNull()?.periodo
                    ?: return@withContext EstadoAgendaMapa()
                var errorHorario = false
                val base = when (val local = componente.cargarHorarioConRespaldo(periodo)) {
                    is Resultado.Exito -> local.valor
                    is Resultado.Fallo -> {
                        errorHorario = true
                        emptyList()
                    }
                }
                val manuales = disponible { componente.repositorioDeHorarioManual.bloques(periodo) }
                val bloques = resultado.valor.filter { it.periodo == periodo }.flatMap { matricula ->
                    when (val r = EmparejadorDeHorario.emparejar(matricula, base + manuales, permitirSinBloques = true)) {
                        is Resultado.Exito -> r.valor.asignaturas.flatMap { it.bloquesConHora }
                        is Resultado.Fallo -> emptyList()
                    }
                }.distinct()
                EstadoAgendaMapa(bloques = bloques, errorLectura = errorHorario && bloques.isEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                EstadoAgendaMapa(errorLectura = true)
            }
        }
    }
    return estado
}

@Composable
internal fun MinimapaPerfil(
    componente: ComponenteApp,
    clavePerfil: String,
    claveRecarga: Any? = null,
    ampliar: (String?, Boolean) -> Unit,
) {
    val ctx = LocalContext.current.applicationContext
    val lector = remember(ctx) { LectorDeCampusSqlite(ctx) }
    val catalogo by produceState<List<EdificioCampus>>(emptyList(), lector) {
        value = disponible { lector.buscar() }
    }
    val agendaMapa = recordarAgendaMapa(componente, claveRecarga)
    MapaMelendez(
        edificios = catalogo,
        bloques = agendaMapa.bloques,
        solicitado = null,
        consumir = {},
        abrirFicha = {},
        compacto = true,
        ampliar = { codigo -> ampliar(codigo, false) },
        clavePerfil = clavePerfil,
        errorAgenda = agendaMapa.errorLectura,
        alAmpliarConRuta = ampliar,
    )
}
