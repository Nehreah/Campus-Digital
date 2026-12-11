package com.campusdigital.navegacion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.carrera.SemestreActual
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.tiempo.MomentoLocal
import com.campusdigital.di.ComponenteApp
import com.campusdigital.feature.tasks.AccionesSobreArchivos
import com.campusdigital.feature.tasks.EntradaDeArchivo
import com.campusdigital.feature.tasks.PantallaArchivoDeTareas

@Composable
internal fun RutaDeArchivo(
    componente: ComponenteApp,
    alVolver: () -> Unit,
) {
    PantallaArchivoDeTareas(
        cargar = { cargarArchivo(componente) },
        archivar = { entrada ->
            val repositorio = componente.repositorioDeTareas
            val resultado =
                if (entrada.deSemestreAnterior) {
                    repositorio.archivarConPdf(entrada.tarea.id, entrada.pdf)
                } else {
                    repositorio.archivar(entrada.tarea.id)
                }
            if (resultado is Resultado.Exito) componente.alarmasDeTareas.cancelar(entrada.tarea.id)
            resultado
        },
        archivos = recordarAccesoAAnexos(componente),
        alVolver = alVolver,
    )
}

@Composable
internal fun recordarAccesoAAnexos(componente: ComponenteApp): AccionesSobreArchivos =
    remember(componente) {
        val acceso = componente.accesoAAnexos
        AccionesSobreArchivos(acceso::importar, acceso::abrirArchivo, acceso::borrarArchivo, acceso::exportarPdf)
    }

private suspend fun cargarArchivo(componente: ComponenteApp): Resultado<List<EntradaDeArchivo>> {
    val historial = componente.repositorioAcademico.historial()
    if (historial is Resultado.Fallo) return historial
    val ahora = componente.reloj.ahora()
    val entradas = mutableListOf<EntradaDeArchivo>()
    for (matricula in (historial as Resultado.Exito).valor.asReversed()) {
        when (val tareas = componente.repositorioDeTareas.porSemestre(matricula.periodo, matricula.programa.codigo)) {
            is Resultado.Fallo -> return tareas
            is Resultado.Exito -> entradas += tareas.valor.mapNotNull { entradaDe(it, matricula, ahora) }
        }
    }
    return Resultado.Exito(entradas)
}

private fun entradaDe(
    tarea: Tarea,
    matricula: MatriculaSemestre,
    ahora: MomentoLocal,
): EntradaDeArchivo? {
    val asignatura = matricula.asignaturas.firstOrNull { it.codigo == tarea.codigo && it.grupo == tarea.grupo }
    val anterior = SemestreActual.esAnterior(matricula.periodo, ahora.anio, ahora.mes)
    val motivo =
        when {
            asignatura?.presenteParaTareas != true -> "Asignatura ausente"
            asignatura.estado == EstadoAsignatura.CANCELADA -> "Asignatura cancelada"
            tarea.archivada -> "Archivada"
            anterior -> "Semestre anterior"
            else -> return null
        }
    return EntradaDeArchivo(tarea, asignatura?.nombre ?: "${tarea.codigo} · Grupo ${tarea.grupo}", motivo, anterior)
}
