package com.campusdigital.core.database

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.FusionDeTabulado
import com.campusdigital.core.domain.academico.RepositorioAcademico
import com.campusdigital.core.domain.academico.ResultadoDeFusion
import com.campusdigital.core.domain.academico.carrera.SemestreActual
import com.campusdigital.core.domain.academico.tabulado.TablaDePeriodo
import com.campusdigital.core.domain.academico.tabulado.TablaDeTabulado
import com.campusdigital.core.domain.academico.tabulado.ValidadorDeImportacion
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.ProgramaAcademico
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import com.campusdigital.core.database.Asignatura_cursada as FilaAsignatura

/**
 * Importación idempotente del tabulado sobre SQLDelight (plan 4.7).
 *
 * Valida el tabulado, fusiona cada periodo por periodo + código + grupo y
 * escribe todo dentro de una transacción. Las filas marcadas como editadas a
 * mano se conservan; reimportar el mismo PDF no crea filas nuevas.
 */
class RepositorioAcademicoSql private constructor(
    abrirBase: () -> CampusDigitalBase,
    private val fechaActual: () -> Pair<Int, MesAcademico>,
) : RepositorioAcademico {
    constructor(abrirBase: () -> CampusDigitalBase) : this(abrirBase, ::anioYMesActual)

    constructor(base: CampusDigitalBase) : this({ base }, ::anioYMesActual)

    constructor(
        base: CampusDigitalBase,
        fechaActual: () -> Pair<Int, MesAcademico>,
    ) : this({ base }, fechaActual)

    private val base by lazy(abrirBase)
    private val consultas get() = base.academicoQueries

    override suspend fun importar(
        tabla: TablaDeTabulado,
        programa: ProgramaAcademico,
    ): Resultado<ResultadoDeFusion> = importar(tabla, programa, null)

    /** Confirma el perfil revisado y el historial en la misma transacción. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    suspend fun importar(
        tabla: TablaDeTabulado,
        programa: ProgramaAcademico,
        perfilRevisado: Perfil?,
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

            if (perfilRevisado != null && (perfilRevisado.nombre.isBlank() || validada.totalAsignaturas == 0)) {
                return@withContext Resultado.Fallo(
                    ErrorDeOperacion(
                        "importacion_incompleta",
                        "Confirma el nombre y revisa que el tabulado tenga asignaturas.",
                    ),
                )
            }
            try {
                val fusion =
                    base.transactionWithResult {
                        val resultado =
                            validada.periodos
                                .map { periodo -> guardarPeriodo(validada, periodo, programa) }
                                .fold(ResultadoDeFusion(emptyList())) { acumulado, periodo ->
                                    acumulado + periodo
                                }
                        val (anio, mes) = fechaActual()
                        val semestreCalculado = calcularSemestreEnBase(anio, mes)
                        if (perfilRevisado != null) {
                            guardarPerfilImportado(perfilRevisado, programa, semestreCalculado)
                        } else if (semestreCalculado != null) {
                            actualizarSemestrePerfilEnBase(semestreCalculado)
                        }
                        resultado
                    }
                Resultado.Exito(fusion)
            } catch (error: CancellationException) {
                throw error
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

    /** Recalcula y sincroniza `perfil.semestre` según los periodos ya importados. */
    suspend fun sincronizarSemestreActual(
        anio: Int,
        mes: MesAcademico,
    ): Int? =
        withContext(Dispatchers.IO) {
            base.transactionWithResult {
                val semestre = calcularSemestreEnBase(anio, mes) ?: return@transactionWithResult null
                actualizarSemestrePerfilEnBase(semestre)
                semestre
            }
        }

    private fun calcularSemestreEnBase(
        anio: Int,
        mes: MesAcademico,
    ): Int? {
        val periodos =
            consultas.obtenerHistorial().executeAsList().map { fila ->
                PeriodoAcademico(
                    anioInicio = fila.anio_inicio.toInt(),
                    mesInicio = requireNotNull(MesAcademico.desdeNumero(fila.mes_inicio.toInt())),
                    anioFin = fila.anio_fin.toInt(),
                    mesFin = requireNotNull(MesAcademico.desdeNumero(fila.mes_fin.toInt())),
                )
            }
        return SemestreActual.calcular(periodos, anio, mes)
    }

    private fun actualizarSemestrePerfilEnBase(semestre: Int) {
        val repositorio = RepositorioDePerfilSql(base)
        val actual = repositorio.obtenerEnBase() ?: return
        if (actual.semestre != semestre) {
            repositorio.guardarEnBase(actual.copy(semestre = semestre))
        }
    }

    /** Conserva los campos ajenos al tabulado y el correo anterior si el PDF no lo trae. */
    private fun guardarPerfilImportado(
        revisado: Perfil,
        programa: ProgramaAcademico,
        semestreCalculado: Int?,
    ) {
        val repositorio = RepositorioDePerfilSql(base)
        val actual = repositorio.obtenerEnBase() ?: revisado
        repositorio.guardarEnBase(
            actual.copy(
                nombre = revisado.nombre,
                apellido = revisado.apellido,
                codigo = revisado.codigo,
                carrera = programa.nombre,
                correo = revisado.correo.ifBlank { actual.correo },
                semestre = semestreCalculado ?: actual.semestre,
            ),
        )
    }

    /** Indica si existe una importación confirmada en la base local. */
    suspend fun hayImportacion(): Boolean =
        withContext(Dispatchers.IO) { consultas.contarAsignaturas().executeAsOne() > 0 }

    /** Lee un historial coherente, del periodo más antiguo al más reciente. */
    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    suspend fun historial(): Resultado<List<MatriculaSemestre>> =
        withContext(Dispatchers.IO) {
            try {
                Resultado.Exito(
                    base.transactionWithResult {
                        consultas.obtenerHistorial().executeAsList().map(::aMatricula)
                    },
                )
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Resultado.Fallo(ErrorDeOperacion("historial_no_disponible", "No se pudo cargar el historial."))
            }
        }

    private fun aMatricula(fila: ObtenerHistorial): MatriculaSemestre {
        val periodo =
            PeriodoAcademico(
                anioInicio = fila.anio_inicio.toInt(),
                mesInicio = requireNotNull(MesAcademico.desdeNumero(fila.mes_inicio.toInt())),
                anioFin = fila.anio_fin.toInt(),
                mesFin = requireNotNull(MesAcademico.desdeNumero(fila.mes_fin.toInt())),
            )
        val asignaturas =
            consultas
                .obtenerAsignaturasDePrograma(fila.periodo_clave, fila.programa_codigo)
                .executeAsList()
                .map { it.aDominio(periodo) }
        return MatriculaSemestre(
            periodo = periodo,
            programa = ProgramaAcademico(fila.programa_codigo, fila.nombre, fila.jornada),
            asignaturas = asignaturas,
            creditosMatriculados = fila.creditos_matriculados.toInt(),
            creditosAprobados = fila.creditos_aprobados.toInt(),
            creditosAcumulados = fila.creditos_acumulados.toInt(),
            promedioSemestral = fila.promedio_semestral,
            promedioAcumulado = fila.promedio_acumulado,
            estimuloPuesto = fila.estimulo_puesto?.toInt(),
        )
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
        val presentes = periodo.asignaturas.map { it.codigo to it.grupo }.toSet()
        var tareasArchivadas = 0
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
            if ((asignatura.codigo to asignatura.grupo) !in presentes) {
                tareasArchivadas += registrarAusencia(datos.clave, programa.codigo, asignatura)
            }
        }
        return fusion.copy(tareasArchivadas = tareasArchivadas)
    }

    private fun registrarAusencia(
        periodo: String,
        programa: String,
        asignatura: AsignaturaCursada,
    ): Int {
        consultas.actualizarPresenciaParaTareas(0, periodo, programa, asignatura.codigo, asignatura.grupo)
        val tareas = base.tareasQueries
        val ids =
            tareas
                .tareasDeAsignaturaAusente(
                    periodo,
                    programa,
                    asignatura.codigo,
                    asignatura.grupo,
                ).executeAsList()
        ids.forEach(tareas::archivarTarea)
        return ids.size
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
        presenteParaTareas = presente_para_tareas != 0L,
    )

private fun anioYMesActual(): Pair<Int, MesAcademico> {
    val hoy = LocalDate.now(ZoneId.of("America/Bogota"))
    val mes = requireNotNull(MesAcademico.desdeNumero(hoy.monthValue))
    return hoy.year to mes
}
