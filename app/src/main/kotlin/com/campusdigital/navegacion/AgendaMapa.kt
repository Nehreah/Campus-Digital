package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.horario.EmparejadorDeHorario
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.di.ComponenteApp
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
    val ciclo by androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle.currentStateFlow
        .collectAsState()
    val estado by produceState(EstadoAgendaMapa(), componente, claveRecarga, ciclo) {
        if (ciclo != androidx.lifecycle.Lifecycle.State.RESUMED) return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                val resultado = componente.repositorioAcademico.historial()
                if (resultado !is Resultado.Exito) {
                    return@withContext EstadoAgendaMapa(errorLectura = true)
                }
                val periodo = resultado.valor.map { it.periodo }.maxByOrNull { it.anioInicio * 12 + it.mesInicio.numero }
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
                        is Resultado.Exito -> r.valor.asignaturas.flatMap { fila ->
                            fila.bloquesConHora.map { bloque ->
                                bloque.copy(asignatura = bloque.asignatura.ifBlank { fila.asignatura.nombre })
                            }
                        }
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
