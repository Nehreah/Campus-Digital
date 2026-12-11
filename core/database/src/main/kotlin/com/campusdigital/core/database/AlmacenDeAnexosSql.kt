package com.campusdigital.core.database

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.tareas.ValidadorDeTarea
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** Archivos de tareas en SQLCipher. Los fragmentos caben individualmente en un cursor de Android. */
class AlmacenDeAnexosSql(
    abrirBase: () -> CampusDigitalBase,
) {
    private val base by lazy(abrirBase)
    private val archivos get() = base.archivosDeTareaQueries
    private val tareas get() = base.tareasQueries

    /** Guarda una copia y sus metadatos; la cuota se comprueba dentro de la transacción. */
    suspend fun guardar(
        tareaId: String,
        nombre: String,
        mime: String,
        datos: ByteArray,
        id: String = UUID.randomUUID().toString(),
    ): Resultado<Anexo> {
        if (datos.size.toLong() > ValidadorDeTarea.TAMANO_MAXIMO_ANEXO_BYTES) {
            return fallo("anexo_demasiado_grande", "Cada archivo puede pesar hasta 10 MB.")
        }
        val tipo =
            when {
                mime == "application/pdf" -> TipoDeAnexo.PDF
                mime.startsWith("image/") -> TipoDeAnexo.IMAGEN
                else -> return fallo("tipo_de_anexo_invalido", "Selecciona un PDF o una imagen.")
            }
        if (datos.isEmpty() || nombre.isBlank()) return fallo("anexo_vacio", "El archivo no está disponible.")
        return operar {
            comprobarEdicion(tareaId)?.let { return@operar it }
            archivos.buscar(id).executeAsOneOrNull()?.let { existente ->
                if (existente.tarea_id != tareaId) return@operar noDisponible()
                val tipoExistente =
                    if (existente.mime == "application/pdf") TipoDeAnexo.PDF else TipoDeAnexo.IMAGEN
                return@operar Resultado.Exito(
                    Anexo(
                        tipoExistente,
                        nombreArchivo = existente.nombre,
                        tamanoBytes = existente.tamano,
                        archivoId = id,
                    ),
                )
            }
            val tamano = datos.size.toLong()
            if (archivos.totalBytes().executeAsOne() + tamano > ValidadorDeTarea.TAMANO_TOTAL_ANEXOS_BYTES) {
                return@operar fallo("cuota_de_anexos", "Los archivos adjuntos no pueden superar 100 MB en total.")
            }
            archivos.insertar(id, tareaId, nombre, mime, tamano)
            guardarFragmentos(id, datos)
            val posicion = tareas.siguientePosicionDeAnexo(tareaId).executeAsOne()
            tareas.insertarAnexo(tareaId, posicion, tipo.name, null, nombre, null, tamano, id)
            Resultado.Exito(Anexo(tipo, nombreArchivo = nombre, tamanoBytes = tamano, archivoId = id))
        }
    }

    /** Elimina la copia y, por clave externa, sus fragmentos y la referencia desde la tarea. */
    suspend fun borrar(
        tareaId: String,
        archivoId: String,
    ): Resultado<Unit> =
        operar {
            comprobarEdicion(tareaId)?.let { return@operar it }
            archivos.borrar(archivoId, tareaId)
            Resultado.Exito(Unit)
        }

    /** Lee nombre, tipo y tamaño sin cargar el contenido. */
    suspend fun ficha(id: String): Resultado<FichaDeArchivo> =
        operar {
            val fila = archivos.buscar(id).executeAsOneOrNull() ?: return@operar noDisponible()
            Resultado.Exito(FichaDeArchivo(fila.nombre, fila.mime, fila.tamano))
        }

    /** Lee un tramo en el búfer del visor, sin crear una copia temporal en claro. */
    suspend fun leer(
        id: String,
        desde: Long,
        destino: ByteArray,
        maximo: Int,
    ): Resultado<Int> =
        operar {
            val fila = archivos.buscar(id).executeAsOneOrNull() ?: return@operar noDisponible()
            if (desde < 0 || maximo !in 0..destino.size) return@operar noDisponible()
            if (desde >= fila.tamano) return@operar Resultado.Exito(0)
            val cantidad = minOf(maximo.toLong(), fila.tamano - desde).toInt()
            var copiados = 0
            while (copiados < cantidad) {
                val posicion = desde + copiados
                val fragmento = archivos.leerFragmento(id, posicion / TAMANO_FRAGMENTO).executeAsOne()
                val inicio = (posicion % TAMANO_FRAGMENTO).toInt()
                val longitud = minOf(cantidad - copiados, fragmento.size - inicio)
                if (longitud <= 0) return@operar noDisponible()
                fragmento.copyInto(destino, copiados, inicio, inicio + longitud)
                copiados += longitud
            }
            Resultado.Exito(copiados)
        }

    private fun guardarFragmentos(
        id: String,
        datos: ByteArray,
    ) {
        for ((posicion, inicio) in datos.indices.step(TAMANO_FRAGMENTO).withIndex()) {
            val fin = (inicio + TAMANO_FRAGMENTO).coerceAtMost(datos.size)
            archivos.insertarFragmento(id, posicion.toLong(), datos.copyOfRange(inicio, fin))
        }
    }

    private fun comprobarEdicion(tareaId: String): Resultado.Fallo? {
        val tarea =
            tareas.buscarTarea(tareaId).executeAsOneOrNull()
                ?: return fallo("tarea_inexistente", "La tarea ya no está en la base.")
        val estado =
            tareas
                .estadoDeAsignatura(tarea.periodo_clave, tarea.programa_codigo, tarea.codigo, tarea.grupo)
                .executeAsOneOrNull()
        return if (tarea.archivada != 0L || estado != EstadoAsignatura.CURSADA.name) {
            fallo("tarea_solo_lectura", "La tarea está en solo lectura.")
        } else {
            null
        }
    }

    @Suppress("SwallowedException")
    private suspend fun <T> operar(accion: () -> Resultado<T>): Resultado<T> =
        withContext(Dispatchers.IO) {
            try {
                base.transactionWithResult { accion() }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                noDisponible()
            }
        }

    private fun noDisponible() = fallo("archivo_no_disponible", "No se pudo acceder al archivo adjunto.")

    private fun fallo(
        codigo: String,
        mensaje: String,
    ) = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))

    private companion object {
        const val TAMANO_FRAGMENTO = 256 * 1024
    }
}

/** Metadatos accesibles para el visor que recibe el permiso de lectura. */
data class FichaDeArchivo(
    val nombre: String,
    val mime: String,
    val tamano: Long,
)
