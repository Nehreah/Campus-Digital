package com.campusdigital.core.common.resultado

import kotlinx.serialization.Serializable

/**
 * Error seguro para la interfaz: código estable y mensaje que se puede mostrar
 * al usuario, sin excepciones crudas ni datos personales incrustados.
 */
@Serializable
data class ErrorDeOperacion(
    val codigo: String,
    val mensaje: String,
)

/**
 * Resultado de una operación que puede fallar (plan 2.1).
 *
 * Evita excepciones para el control de flujo normal y obliga a quien llama a
 * decidir qué hacer en el fallo. `T` es covariante para poder usarlo como
 * `Resultado<Nothing>` cuando solo interesa el error.
 */
sealed interface Resultado<out T> {
    @Serializable
    data class Exito<out T>(
        val valor: T,
    ) : Resultado<T>

    @Serializable
    data class Fallo(
        val error: ErrorDeOperacion,
    ) : Resultado<Nothing>
}

/** Transforma el valor de un éxito; un fallo pasa tal cual. */
inline fun <T, R> Resultado<T>.map(transformar: (T) -> R): Resultado<R> =
    when (this) {
        is Resultado.Exito -> Resultado.Exito(transformar(valor))
        is Resultado.Fallo -> this
    }

/** Ejecuta [accion] solo si la operación tuvo éxito. */
inline fun <T> Resultado<T>.enExito(accion: (T) -> Unit): Resultado<T> =
    when (this) {
        is Resultado.Exito -> {
            accion(valor)
            this
        }
        is Resultado.Fallo -> this
    }

/** Ejecuta [accion] solo si la operación falló. */
inline fun <T> Resultado<T>.enFallo(accion: (ErrorDeOperacion) -> Unit): Resultado<T> =
    when (this) {
        is Resultado.Exito -> this
        is Resultado.Fallo -> {
            accion(error)
            this
        }
    }

/** Valor del éxito o [respaldo] si falló. */
fun <T> Resultado<T>.valorO(respaldo: T): T =
    when (this) {
        is Resultado.Exito -> valor
        is Resultado.Fallo -> respaldo
    }
