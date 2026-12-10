package com.campusdigital.feature.importer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.ClaveDeAsignatura
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.ValidadorDeImportacion
import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la vista previa del tabulado (plan 4.8).
 *
 * Carga la tabla ya analizada, deja corregir nombre, créditos y nota, y guarda
 * con la fusión idempotente de la fase 4.7. Una advertencia se muestra pero no
 * aborta la importación; solo un fallo estructural deja la pantalla sin filas.
 */
class ViewModelVistaPrevia(
    private val repositorio: RepositorioAcademico,
) : ViewModel() {
    private val _estado = MutableStateFlow(EstadoVistaPrevia())
    val estado: StateFlow<EstadoVistaPrevia> = _estado.asStateFlow()

    private val _eventos = Channel<EventoVistaPrevia>(Channel.BUFFERED)
    val eventos: Flow<EventoVistaPrevia> = _eventos.receiveAsFlow()

    /** Valida y prepara la tabla para editarla. */
    fun cargar(tabla: TablaDeTabulado) {
        when (val resultado = ValidadorDeImportacion.validar(tabla)) {
            is Resultado.Exito -> _estado.value = resultado.valor.aEstado()
            is Resultado.Fallo -> _estado.value = EstadoVistaPrevia(errorGeneral = resultado.error)
        }
    }

    fun cambiarNombre(
        clave: ClaveDeAsignatura,
        nombre: String,
    ) {
        actualizarFila(clave) { fila ->
            fila.editar { asignatura -> asignatura.copy(nombre = nombre) }
        }
    }

    fun cambiarCreditos(
        clave: ClaveDeAsignatura,
        texto: String,
    ) {
        actualizarFila(clave) { fila ->
            val creditos = texto.trim().toIntOrNull()
            fila.copy(
                creditosTexto = texto,
                asignatura =
                    fila.asignatura.copy(
                        creditos = creditos ?: fila.asignatura.creditos,
                        editadoManual = true,
                    ),
            )
        }
    }

    fun cambiarNota(
        clave: ClaveDeAsignatura,
        texto: String,
    ) {
        actualizarFila(clave) { fila ->
            val nota = texto.trim().replace(',', '.').toDoubleOrNull()
            fila.copy(
                notaTexto = texto,
                asignatura =
                    fila.asignatura.copy(
                        nota = if (texto.isBlank()) null else nota ?: fila.asignatura.nota,
                        editadoManual = true,
                    ),
            )
        }
    }

    /** Guarda la tabla editada; las filas tocadas quedan marcadas como manuales. */
    fun guardar(programa: ProgramaAcademico) {
        val actual = _estado.value
        if (!actual.puedeGuardar) return

        _estado.update { it.copy(guardando = true, errorGeneral = null) }
        viewModelScope.launch {
            when (val resultado = repositorio.importar(actual.aTabla(), programa)) {
                is Resultado.Exito -> {
                    _estado.update { it.copy(guardando = false, guardado = true) }
                    _eventos.send(EventoVistaPrevia.Guardado(resultado.valor))
                }

                is Resultado.Fallo ->
                    _estado.update {
                        it.copy(guardando = false, errorGeneral = resultado.error)
                    }
            }
        }
    }

    private fun actualizarFila(
        clave: ClaveDeAsignatura,
        transformar: (FilaEditable) -> FilaEditable,
    ) {
        _estado.update { estado ->
            estado.copy(
                periodos =
                    estado.periodos.map { periodo ->
                        if (periodo.periodo.clave != clave.periodo) {
                            periodo
                        } else {
                            periodo.copy(
                                filas =
                                    periodo.filas.map { fila ->
                                        if (fila.clave == clave) transformar(fila) else fila
                                    },
                            )
                        }
                    },
            )
        }
    }
}

private fun TablaDeTabulado.aEstado(): EstadoVistaPrevia =
    EstadoVistaPrevia(
        periodos =
            periodos.map { periodo ->
                PeriodoEditable(
                    periodo = periodo.periodo,
                    filas = periodo.asignaturas.map { asignatura -> FilaEditable(asignatura) },
                    resumen = periodo.resumen,
                )
            },
        advertencias = advertencias,
        promedioAcumulado = promedioAcumulado,
    )

private fun EstadoVistaPrevia.aTabla(): TablaDeTabulado =
    TablaDeTabulado(
        periodos =
            periodos.map { periodo ->
                TablaDePeriodo(
                    periodo = periodo.periodo,
                    asignaturas = periodo.filas.map { fila -> fila.aDominio() },
                    resumen = periodo.resumen,
                )
            },
        promedioAcumulado = promedioAcumulado,
        advertencias = advertencias,
    )
