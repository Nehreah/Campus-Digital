package com.campusdigital.feature.tasks

import android.net.Uri
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Tarea

/** Resultado individual por archivo al guardar una tarea con anexos pendientes (T02). */
internal data class ResultadoGuardarTareaConAnexos(
    val tareaGuardada: Boolean,
    val anexosActualizados: List<Anexo>,
    val pendientesRestantes: List<ArchivoPendiente>,
    val aviso: String?,
)

/**
 * Coordina el guardado de la tarea y la copia secuencial de archivos pendientes
 * reutilizando el ID de la tarea y de cada archivo para permitir reintentos idempotentes.
 */
internal object GuardarTareaConAnexos {
    suspend fun ejecutar(
        tarea: Tarea,
        anexosActuales: List<Anexo>,
        pendientes: List<ArchivoPendiente>,
        guardar: suspend (Tarea) -> Resultado<Unit>,
        importarArchivo: suspend (idTarea: String, uri: Uri, idArchivo: String) -> Resultado<Anexo>,
    ): ResultadoGuardarTareaConAnexos {
        when (val resultado = guardar(tarea)) {
            is Resultado.Fallo -> return ResultadoGuardarTareaConAnexos(
                tareaGuardada = false,
                anexosActualizados = anexosActuales,
                pendientesRestantes = pendientes,
                aviso = resultado.error.mensaje,
            )
            is Resultado.Exito -> Unit
        }
        var anexos = anexosActuales
        val restantes = pendientes.toMutableList()
        var primerError: String? = null
        for (pendiente in pendientes) {
            when (val res = importarArchivo(tarea.id, Uri.parse(pendiente.uri), pendiente.id)) {
                is Resultado.Exito -> {
                    anexos = anexos.filterNot { it.archivoId == pendiente.id } + res.valor
                    restantes.remove(pendiente)
                }
                is Resultado.Fallo -> if (primerError == null) primerError = res.error.mensaje
            }
        }
        return ResultadoGuardarTareaConAnexos(
            tareaGuardada = true,
            anexosActualizados = anexos,
            pendientesRestantes = restantes,
            aviso = primerError?.let { "La tarea se guardó, pero no se pudo adjuntar un archivo: $it" },
        )
    }
}
