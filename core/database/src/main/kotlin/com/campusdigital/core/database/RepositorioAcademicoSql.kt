package com.campusdigital.core.database

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.FusionDeTabulado
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.ValidadorDeImportacion
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.campusdigital.core.database.Asignatura_cursada as FilaAsignatura

/**
 * Importación idempotente del tabulado sobre SQLDelight (plan 4.7).
 *
 * Valida el tabulado, fusiona cada periodo por periodo + código + grupo y
 * escribe todo dentro de una transacción. Las filas marcadas como editadas a
 * mano se conservan; reimportar el mismo PDF no crea filas nuevas.
 */
class RepositorioAcademicoSql(
    private val base: CampusDigitalBase,
) : RepositorioAcademico {
    private val consultas = base.academicoQueries

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    override suspend fun importar(
        tabla: TablaDeTabulado,
        programa: ProgramaAcademico,
    ): Resultado<ResultadoDeFusion> =
        withContext(Dispatchers.IO) {
            val validada =
                when (val resultado = ValidadorDeImportacion.validar(tabla)) {
                    is Resultado.Exito -> resultado.valor
                    is Resultado.Fallo -> return@withContext resultado
                }
            if (programa.codigo.isBlank()) {
                return@withContext Resultado.Fallo(
                    ErrorDeOperacion(
                        codigo = "programa_obligatorio",
                        mensaje = "El programa académico no tiene código.",
                    ),
                )
            }

            try {
                val fusion =
                    base.transactionWithResult {
                        validada.periodos
                            .map { periodo -> guardarPeriodo(validada, periodo, programa) }
                            .fold(ResultadoDeFusion(emptyList())) { acumulado, periodo ->
                                acumulado + periodo
                            }
                    }
                Resultado.Exito(fusion)
            } catch (error: Exception) {
                // El detalle de SQLite no se filtra a la interfaz.
                Resultado.Fallo(
                    ErrorDeOperacion(
                        codigo = "importacion_fallida",
                        mensaje = "No se pudo guardar el tabulado.",
                    ),
                )
            }
        }

    override suspend fun asignaturas(
        periodo: PeriodoAcademico,
        programaCodigo: String,
    ): List<AsignaturaCursada> =
        withContext(Dispatchers.IO) {
            consultas
                .obtenerAsignaturasDePrograma(periodo.clave, programaCodigo)
                .executeAsList()
                .map { fila -> fila.aDominio(periodo) }
        }

    override suspend fun guardarEdicion(
        asignatura: AsignaturaCursada,
        programaCodigo: String,
    ): Resultado<Unit> =
        withContext(Dispatchers.IO) {
            val existe =
                consultas
                    .obtenerAsignaturasDePrograma(asignatura.periodo.clave, programaCodigo)
                    .executeAsList()
                    .any { fila -> fila.codigo == asignatura.codigo && fila.grupo == asignatura.grupo }
            if (!existe) {
                return@withContext Resultado.Fallo(
                    ErrorDeOperacion(
                        codigo = "asignatura_inexistente",
                        mensaje = "La asignatura ya no está en la base.",
                    ),
                )
            }

            consultas.actualizarAsignatura(
                nombre = asignatura.nombre,
                creditos = asignatura.creditos.toLong(),
                nota = asignatura.nota,
                estado = asignatura.estado.name,
                fecha_cancelacion = asignatura.fechaCancelacion,
                estimulo_puesto = asignatura.estimuloPuesto?.toLong(),
                periodo_clave = asignatura.periodo.clave,
                programa_codigo = programaCodigo,
                codigo = asignatura.codigo,
                grupo = asignatura.grupo,
            )
            Resultado.Exito(Unit)
        }

    private fun guardarPeriodo(
        tabla: TablaDeTabulado,
        periodo: TablaDePeriodo,
        programa: ProgramaAcademico,
    ): ResultadoDeFusion {
        val datos = periodo.periodo
        consultas.insertarPeriodo(
            clave = datos.clave,
            anio_inicio = datos.anioInicio.toLong(),
            mes_inicio = datos.mesInicio.numero.toLong(),
            anio_fin = datos.anioFin.toLong(),
            mes_fin = datos.mesFin.numero.toLong(),
        )
        consultas.insertarPrograma(
            codigo = programa.codigo,
            jornada = programa.jornada,
            nombre = programa.nombre,
        )
        consultas.insertarMatricula(
            periodo_clave = datos.clave,
            programa_codigo = programa.codigo,
            creditos_matriculados = periodo.resumen.creditosMatriculados.toLong(),
            creditos_aprobados = periodo.resumen.creditosAprobados.toLong(),
            creditos_acumulados = periodo.resumen.creditosAcumulados.toLong(),
            promedio_semestral = periodo.resumen.promedioSemestral,
            promedio_acumulado = tabla.promedioAcumulado,
            estimulo_puesto = periodo.resumen.estimuloPuesto?.toLong(),
        )

        val existentes =
            consultas
                .obtenerAsignaturasDePrograma(datos.clave, programa.codigo)
                .executeAsList()
                .map { fila -> fila.aDominio(datos) }
        val fusion = FusionDeTabulado.fusionar(existentes, periodo.asignaturas)
        fusion.asignaturas.forEach { asignatura ->
            consultas.insertarAsignaturaCursada(
                periodo_clave = datos.clave,
                programa_codigo = programa.codigo,
                codigo = asignatura.codigo,
                grupo = asignatura.grupo,
                nombre = asignatura.nombre,
                creditos = asignatura.creditos.toLong(),
                nota = asignatura.nota,
                estado = asignatura.estado.name,
                fecha_cancelacion = asignatura.fechaCancelacion,
                estimulo_puesto = asignatura.estimuloPuesto?.toLong(),
                editado_manual = if (asignatura.editadoManual) 1L else 0L,
            )
        }
        return fusion
    }
}

private fun FilaAsignatura.aDominio(periodo: PeriodoAcademico): AsignaturaCursada =
    AsignaturaCursada(
        periodo = periodo,
        codigo = codigo,
        grupo = grupo,
        nombre = nombre,
        creditos = creditos.toInt(),
        nota = nota,
        estado = EstadoAsignatura.entries.firstOrNull { estado == it.name } ?: EstadoAsignatura.CURSADA,
        fechaCancelacion = fecha_cancelacion,
        estimuloPuesto = estimulo_puesto?.toInt(),
        editadoManual = editado_manual != 0L,
    )
