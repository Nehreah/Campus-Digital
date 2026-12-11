package com.campusdigital.core.database

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.tareas.ValidadorDeTarea
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Companero
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.ModalidadDeTarea
import com.campusdigital.core.model.academico.tareas.PrioridadDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioPendiente
import com.campusdigital.core.model.academico.tareas.RepositorioDeTareas
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import com.campusdigital.core.model.academico.tareas.TipoDeTarea
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.campusdigital.core.model.academico.tareas.Tarea as TareaDelDominio

/** Guarda cada tarea y sus registros dependientes en la misma base cifrada que la matrícula. */
class RepositorioDeTareasSql(
    abrirBase: () -> CampusDigitalBase,
) : RepositorioDeTareas {
    private val base by lazy(abrirBase)
    private val consultas get() = base.tareasQueries

    /** Solo devuelve los datos necesarios para avisar de tareas todavía activas. */
    suspend fun recordatoriosPendientes(): Resultado<List<RecordatorioPendiente>> =
        operar {
            Resultado.Exito(
                consultas.recordatoriosPendientes().executeAsList().map {
                    RecordatorioPendiente(
                        it.id,
                        it.fecha_entrega,
                        RecordatorioDeTarea.valueOf(it.recordatorio),
                        it.fecha_recordatorio,
                        it.periodo_clave,
                    )
                },
            )
        }

    override suspend fun porSemestre(
        periodo: PeriodoAcademico,
        programaCodigo: String,
    ): Resultado<List<TareaDelDominio>> =
        operar {
            Resultado.Exito(
                consultas
                    .tareasDelSemestre(
                        periodo.clave,
                        programaCodigo,
                    ).executeAsList()
                    .map { aDominio(it, periodo) },
            )
        }

    override suspend fun porAsignatura(
        periodo: PeriodoAcademico,
        programaCodigo: String,
        codigo: String,
        grupo: String,
    ): Resultado<List<TareaDelDominio>> =
        operar {
            val filas = consultas.tareasDeAsignatura(periodo.clave, programaCodigo, codigo, grupo).executeAsList()
            Resultado.Exito(filas.map { aDominio(it, periodo) })
        }

    override suspend fun guardar(
        tarea: TareaDelDominio,
        programaCodigo: String,
    ): Resultado<Unit> {
        val validacion = ValidadorDeTarea.validar(tarea)
        if (validacion is Resultado.Fallo) return validacion
        return operar {
            val error = comprobarGuardado(tarea, programaCodigo)
            if (error != null) return@operar error
            escribir(tarea, programaCodigo)
            Resultado.Exito(Unit)
        }
    }

    override suspend fun archivar(id: String): Resultado<Unit> =
        operar {
            if (consultas.buscarTarea(id).executeAsOneOrNull() == null) {
                return@operar fallo("tarea_inexistente", "La tarea ya no está en la base.")
            }
            consultas.archivarTarea(id)
            Resultado.Exito(Unit)
        }

    /** Borra únicamente los PDF mostrados al confirmar y archiva en la misma transacción. */
    suspend fun archivarConPdf(
        id: String,
        pdfConfirmados: List<Anexo>,
    ): Resultado<Unit> =
        operar {
            if (consultas.buscarTarea(id).executeAsOneOrNull() == null) {
                return@operar fallo("tarea_inexistente", "La tarea ya no está en la base.")
            }
            val pdf =
                consultas
                    .anexosDeTarea(id)
                    .executeAsList()
                    .filter { it.tipo == TipoDeAnexo.PDF.name }
                    .map(Anexo_de_tarea::aDominio)
            if (pdf != pdfConfirmados) {
                return@operar fallo("pdf_cambiaron", "Los PDF cambiaron. Revisa la lista y confirma otra vez.")
            }
            pdf.mapNotNull(Anexo::archivoId).forEach { base.archivosDeTareaQueries.borrar(it, id) }
            consultas.borrarMetadatosPdf(id)
            consultas.archivarTarea(id)
            Resultado.Exito(Unit)
        }

    override suspend fun borrar(id: String): Resultado<Unit> =
        operar {
            if (consultas.buscarTarea(id).executeAsOneOrNull()?.archivada == 1L) return@operar tareaArchivada()
            consultas.borrarTarea(id)
            Resultado.Exito(Unit)
        }

    private fun comprobarGuardado(
        tarea: TareaDelDominio,
        programaCodigo: String,
    ): Resultado.Fallo? {
        val existente = consultas.buscarTarea(tarea.id).executeAsOneOrNull()
        if (tarea.archivada || existente?.archivada == 1L) return tareaArchivada()
        val clave = listOf(tarea.periodo.clave, programaCodigo, tarea.codigo, tarea.grupo)
        if (existente != null) {
            val claveExistente =
                listOf(existente.periodo_clave, existente.programa_codigo, existente.codigo, existente.grupo)
            if (clave != claveExistente) return fallo("vinculo_fijo", "La tarea ya pertenece a otra asignatura.")
        }
        val estado =
            consultas
                .estadoDeAsignatura(
                    tarea.periodo.clave,
                    programaCodigo,
                    tarea.codigo,
                    tarea.grupo,
                ).executeAsOneOrNull()
        return when (estado) {
            EstadoAsignatura.CURSADA.name -> null
            EstadoAsignatura.CANCELADA.name -> fallo("asignatura_cancelada", "La asignatura está cancelada.")
            else -> fallo("asignatura_inexistente", "La asignatura no está en la matrícula.")
        }
    }

    private fun escribir(
        tarea: TareaDelDominio,
        programaCodigo: String,
    ) {
        consultas.guardarTarea(
            id = tarea.id,
            periodo_clave = tarea.periodo.clave,
            programa_codigo = programaCodigo,
            codigo = tarea.codigo,
            grupo = tarea.grupo,
            titulo = tarea.titulo,
            fecha_entrega = tarea.fechaEntrega,
            descripcion = tarea.descripcion,
            tipo = tarea.tipo.name,
            prioridad = tarea.prioridad.name,
            estado = tarea.estado.name,
            modalidad = tarea.modalidad.name,
            peso_porcentaje = tarea.pesoPorcentaje?.toLong(),
            nota = tarea.nota,
            fecha_entrega_real = tarea.fechaEntregaReal,
            recordatorio = tarea.recordatorio.name,
            fecha_recordatorio = tarea.fechaRecordatorio,
        )
        consultas.actualizarTarea(
            titulo = tarea.titulo,
            fecha_entrega = tarea.fechaEntrega,
            descripcion = tarea.descripcion,
            tipo = tarea.tipo.name,
            prioridad = tarea.prioridad.name,
            estado = tarea.estado.name,
            modalidad = tarea.modalidad.name,
            peso_porcentaje = tarea.pesoPorcentaje?.toLong(),
            nota = tarea.nota,
            fecha_entrega_real = tarea.fechaEntregaReal,
            recordatorio = tarea.recordatorio.name,
            fecha_recordatorio = tarea.fechaRecordatorio,
            id = tarea.id,
        )
        consultas.quitarCompaneros(tarea.id)
        consultas.quitarAnexosSinCopia(tarea.id)
        tarea.companeros.forEachIndexed { indice, companero ->
            consultas.insertarCompanero(
                tarea.id,
                indice.toLong(),
                companero.nombre,
                companero.telefono,
                companero.correo,
            )
        }
        val primeraPosicion = consultas.siguientePosicionDeAnexo(tarea.id).executeAsOne()
        tarea.anexos.filter { it.archivoId == null }.forEachIndexed { indice, anexo ->
            consultas.insertarAnexo(
                tarea.id,
                primeraPosicion + indice,
                anexo.tipo.name,
                anexo.titulo,
                anexo.nombreArchivo,
                anexo.url,
                anexo.tamanoBytes,
                null,
            )
        }
    }

    private fun aDominio(
        fila: Tarea,
        periodo: PeriodoAcademico,
    ): TareaDelDominio =
        TareaDelDominio(
            id = fila.id,
            periodo = periodo,
            codigo = fila.codigo,
            grupo = fila.grupo,
            titulo = fila.titulo,
            fechaEntrega = fila.fecha_entrega,
            descripcion = fila.descripcion,
            tipo = TipoDeTarea.valueOf(fila.tipo),
            prioridad = PrioridadDeTarea.valueOf(fila.prioridad),
            estado = EstadoDeTarea.valueOf(fila.estado),
            modalidad = ModalidadDeTarea.valueOf(fila.modalidad),
            companeros =
                consultas
                    .companerosDeTarea(
                        fila.id,
                    ).executeAsList()
                    .map { Companero(it.nombre, it.telefono, it.correo) },
            anexos = consultas.anexosDeTarea(fila.id).executeAsList().map(Anexo_de_tarea::aDominio),
            pesoPorcentaje = fila.peso_porcentaje?.toInt(),
            nota = fila.nota,
            fechaEntregaReal = fila.fecha_entrega_real,
            recordatorio = RecordatorioDeTarea.valueOf(fila.recordatorio),
            archivada = fila.archivada != 0L,
            fechaRecordatorio = fila.fecha_recordatorio,
        )

    @Suppress("SwallowedException")
    private suspend fun <T> operar(accion: () -> Resultado<T>): Resultado<T> =
        withContext(Dispatchers.IO) {
            try {
                base.transactionWithResult { accion() }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                fallo("tareas_no_disponibles", "No se pudo completar la operación de tareas.")
            }
        }

    private fun tareaArchivada(): Resultado.Fallo =
        fallo("tarea_archivada", "La tarea está archivada y es de solo lectura.")

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
}

private fun Anexo_de_tarea.aDominio(): Anexo =
    Anexo(TipoDeAnexo.valueOf(tipo), titulo, nombre_archivo, url, tamano_bytes, archivo_id)
