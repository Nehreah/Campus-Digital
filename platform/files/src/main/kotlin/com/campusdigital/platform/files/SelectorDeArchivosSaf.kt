package com.campusdigital.platform.files

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.ActivityResult
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.SelectorDeArchivos
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Implementación del selector usando Storage Access Framework (fase 4.9).
 *
 * No pide permisos de almacenamiento: el usuario elige el archivo y el sistema
 * concede un `Uri` con permiso de lectura temporal. El `InputStream` se lee en
 * `Dispatchers.IO` y se cierra automáticamente cuando termina la corrutina.
 */
class SelectorDeArchivosSaf(
    private val actividad: Activity,
    private val ambito: CoroutineScope,
) : SelectorDeArchivos {
    private val componenteActivity: ComponentActivity =
        if (actividad is ComponentActivity) actividad else throw IllegalArgumentException("La actividad debe ser ComponentActivity para usar SAF")

    private val startActivityLauncher: ActivityResultLauncher<Intent> by lazy {
        componenteActivity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { _ -> }
    }

    override suspend fun abrirPdf(): Resultado<java.io.InputStream> = withContext(Dispatchers.IO) { abrirEnDispatcher() }

    private suspend fun abrirEnDispatcher(): Resultado<java.io.InputStream> {
        val deferred = CompletableDeferred<ActivityResult>()
        ambito.launch {
            try {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    type = "application/pdf"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                // Usar StartActivityForResult que acepta Intent y devuelve ActivityResult
                val launcher = componenteActivity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                    deferred.complete(result)
                }
                launcher.launch(intent)
            } catch (error: Exception) {
                deferred.completeExceptionally(error)
            }
        }

        val resultado = deferred.await()
        return if (resultado.resultCode == Activity.RESULT_OK) {
            val uri = resultado.data?.data ?: Resultado.Fallo(ErrorDeOperacion("uri_nula", "El selector no devolvió URI."))
            val inputStream = actividad.contentResolver.openInputStream(uri)
                ?: Resultado.Fallo(ErrorDeOperacion("stream_nulo", "No se pudo abrir el stream del PDF."))
            Resultado.Exito(inputStream)
        } else if (resultado.resultCode == Activity.RESULT_CANCELED) {
            Resultado.Fallo(ErrorDeOperacion("usuario_cancelo", "El usuario canceló la selección."))
        } else {
            Resultado.Fallo(ErrorDeOperacion("selector_fallido", "El selector de archivos falló con código ${resultado.resultCode}."))
        }
    }
}