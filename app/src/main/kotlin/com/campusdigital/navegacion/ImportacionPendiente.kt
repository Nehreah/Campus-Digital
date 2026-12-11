package com.campusdigital.navegacion

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.importar.TabuladoAnalizado
import com.campusdigital.core.domain.academico.importar.analizarTabulado
import com.campusdigital.platform.files.leerDocumentoSaf
import com.campusdigital.platform.pdf.LectorPdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Mantiene la vista previa en memoria durante cambios de configuración. */
internal class ImportacionPendiente : ViewModel() {
    var tabulado by mutableStateOf<TabuladoAnalizado?>(null)
    var hayImportacion by mutableStateOf<Boolean?>(null)
    var error by mutableStateOf<String?>(null)
    var seleccionando by mutableStateOf(false)
    var leyendo by mutableStateOf(false)
        private set

    fun leer(
        contenido: ContentResolver,
        uri: Uri,
        lector: LectorPdf,
    ) {
        if (leyendo) return
        error = null
        leyendo = true
        viewModelScope.launch {
            try {
                val analisis =
                    when (val resultado = leerDocumentoSaf(contenido, uri, lector::leer)) {
                        is Resultado.Fallo -> resultado
                        is Resultado.Exito -> withContext(Dispatchers.Default) { analizarTabulado(resultado.valor) }
                    }
                when (analisis) {
                    is Resultado.Fallo -> error = analisis.error.mensaje
                    is Resultado.Exito -> tabulado = analisis.valor
                }
            } finally {
                leyendo = false
            }
        }
    }
}
