package com.campusdigital.feature.asuntos

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class FilaRelatoria {
    val valores = mutableStateMapOf<String, String>()
}

/** Borrador en memoria de la pantalla, sin base de datos, SavedState ni sincronización. */
@Composable
internal fun FormularioRelatoria() {
    val contexto = LocalContext.current.applicationContext
    val ambito = rememberCoroutineScope()
    var abierto by remember { mutableStateOf(false) }
    val generales = remember { mutableStateMapOf<String, String>() }
    val agenda = remember { mutableStateListOf<FilaRelatoria>() }
    val mociones = remember { mutableStateListOf<FilaRelatoria>() }
    val compromisos = remember { mutableStateListOf<FilaRelatoria>() }
    var ocupado by remember { mutableStateOf(false) }
    var errores by remember { mutableStateOf(emptyList<String>()) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var documento by remember { mutableStateOf<ByteArray?>(null) }
    var confirmarBorrado by remember { mutableStateOf(false) }
    val selector = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    ) { uri ->
        val bytes = documento
        documento = null
        if (uri == null || bytes == null) {
            ocupado = false
            aviso = if (uri == null) "Guardado cancelado. Puedes volver a generar el acta." else "Vuelve a generar el documento antes de guardarlo."
        } else {
            ambito.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val salida = contexto.contentResolver.openOutputStream(uri, "wt") ?: error("Destino no disponible")
                        salida.use { it.write(bytes) }
                    }
                    aviso = "Acta Word guardada. Revísala antes de compartirla."
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    aviso = "No se pudo guardar el acta. Comprueba el destino; podría haber quedado un archivo incompleto."
                } finally {
                    ocupado = false
                }
            }
        }
    }

    TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
        Text("Generar acta de asamblea", style = MaterialTheme.typography.titleMedium)
        Text("Diligencia el formulario y guarda un Word editable sin conexión.")
        BotonCampus(
            texto = if (abierto) "Ocultar formulario" else "Abrir formulario de relatoría",
            onClick = { abierto = !abierto },
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado,
            modifier = Modifier.testTag("relatoria_abrir"),
        )
        if (abierto) {
            Text("Borrador temporal: al salir de La Asamblea o recrear la pantalla se puede perder. Guarda el Word antes de salir. Usa solo datos necesarios y autorizados. Las firmas se diligencian manualmente.", style = MaterialTheme.typography.bodySmall)
            Text("1. Identificación", style = MaterialTheme.typography.titleMedium)
            for (campo in EsquemaRelatoria.generales) {
                CampoActa(campo, generales[campo.clave].orEmpty(), !ocupado, "relatoria_${campo.clave}") { generales[campo.clave] = it }
            }
            FilasActa("2. Orden del día", "agenda", agenda, EsquemaRelatoria.agenda, !ocupado)
            Text("3. Desarrollo de la sesión", style = MaterialTheme.typography.titleMedium)
            CampoActa(EsquemaRelatoria.desarrollo, generales["DESARROLLO"].orEmpty(), !ocupado, "relatoria_DESARROLLO") { generales["DESARROLLO"] = it }
            FilasActa("4. Propuestas y mociones", "mocion", mociones, EsquemaRelatoria.mociones, !ocupado)
            Text("5. Proposiciones y varios", style = MaterialTheme.typography.titleMedium)
            CampoActa(EsquemaRelatoria.varios, generales["VARIOS"].orEmpty(), !ocupado, "relatoria_VARIOS") { generales["VARIOS"] = it }
            FilasActa("6. Compromisos", "compromiso", compromisos, EsquemaRelatoria.compromisos, !ocupado)
            Text("Los resultados de votación se registran tal como fueron acordados; el formulario no determina mayorías ni certifica el acta.", style = MaterialTheme.typography.bodySmall)
            BotonCampus(
                texto = if (ocupado) "Preparando o guardando…" else "Generar y guardar Word (.docx)",
                habilitado = !ocupado,
                modifier = Modifier.fillMaxWidth().testTag("relatoria_generar"),
                onClick = {
                    val acta = BorradorRelatoria(generales.toMap(), agenda.map { it.valores.toMap() }, mociones.map { it.valores.toMap() }, compromisos.map { it.valores.toMap() })
                    errores = EsquemaRelatoria.errores(acta)
                    aviso = null
                    confirmarBorrado = false
                    if (errores.isEmpty()) {
                        ocupado = true
                        ambito.launch {
                            try {
                                documento = withContext(Dispatchers.IO) { contexto.assets.open(GeneradorRelatoria.RECURSO).use { GeneradorRelatoria.generar(it, acta) } }
                                selector.launch("Acta_asamblea_${acta.generales.getValue("FECHA").trim()}.docx")
                            } catch (cancelacion: CancellationException) {
                                throw cancelacion
                            } catch (_: Exception) {
                                documento = null
                                ocupado = false
                                aviso = "No se pudo generar el Word o abrir el selector de archivos."
                            }
                        }
                    }
                },
            )
            for (error in errores) Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            BotonCampus(
                texto = "Limpiar borrador",
                tipo = TipoBoton.TEXTO,
                habilitado = !ocupado,
                onClick = { confirmarBorrado = true },
            )
            if (confirmarBorrado) {
                Text("¿Eliminar los datos de este borrador? Los archivos ya guardados no se modifican.")
                Row {
                    BotonCampus(
                        texto = "Eliminar",
                        tipo = TipoBoton.TEXTO,
                        habilitado = !ocupado,
                        onClick = {
                            generales.clear(); agenda.clear(); mociones.clear(); compromisos.clear()
                            errores = emptyList(); aviso = null; confirmarBorrado = false
                        },
                    )
                    BotonCampus(
                        texto = "Cancelar",
                        tipo = TipoBoton.TEXTO,
                        onClick = { confirmarBorrado = false },
                    )
                }
            }
        }
        aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun CampoActa(campo: CampoRelatoria, valor: String, habilitado: Boolean, tag: String, alCambiar: (String) -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = { if (it.length <= campo.limite) alCambiar(it) },
        label = { Text(campo.etiqueta) },
        enabled = habilitado,
        singleLine = !campo.multilinea,
        minLines = if (campo.multilinea) 3 else 1,
        maxLines = if (campo.multilinea) 8 else 1,
        keyboardOptions = KeyboardOptions(capitalization = if (campo.multilinea) KeyboardCapitalization.Sentences else KeyboardCapitalization.None),
        modifier = Modifier.fillMaxWidth().testTag(tag),
    )
}

@Composable
private fun FilasActa(titulo: String, id: String, filas: MutableList<FilaRelatoria>, campos: List<CampoRelatoria>, habilitado: Boolean) {
    Text(titulo, style = MaterialTheme.typography.titleMedium)
    if (filas.isEmpty()) Text("Sin registros. Puedes agregar los necesarios.", style = MaterialTheme.typography.bodySmall)
    for ((indice, fila) in filas.withIndex()) key(fila) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Registro ${indice + 1}", style = MaterialTheme.typography.labelLarge)
            for (campo in campos) CampoActa(campo, fila.valores[campo.clave].orEmpty(), habilitado, "relatoria_${id}_${indice}_${campo.clave}") { fila.valores[campo.clave] = it }
            BotonCampus(
                texto = "Eliminar registro ${indice + 1}",
                tipo = TipoBoton.TEXTO,
                habilitado = habilitado,
                onClick = { filas.remove(fila) },
            )
        }
    }
    BotonCampus(
        texto = "Agregar registro (${filas.size}/${EsquemaRelatoria.MAX_FILAS})",
        tipo = TipoBoton.TEXTO,
        habilitado = habilitado && filas.size < EsquemaRelatoria.MAX_FILAS,
        onClick = { filas.add(FilaRelatoria()) },
        modifier = Modifier.testTag("relatoria_agregar_$id"),
    )
}
