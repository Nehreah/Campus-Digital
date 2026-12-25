package com.campusdigital.respaldo

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.di.ComponenteApp
import com.campusdigital.notificaciones.recordatoriosVigentes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PantallaRespaldo(componente: ComponenteApp, alCerrar: () -> Unit, alRestaurar: () -> Unit) {
    val ambito = rememberCoroutineScope()
    val resolver = componente.contextoApp.contentResolver
    // Deliberadamente no rememberSaveable: la frase no entra en Bundle ni almacenamiento.
    var frase by remember { mutableStateOf("") }
    var repetida by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var pendiente by remember { mutableStateOf<Uri?>(null) }
    var restaurado by remember { mutableStateOf(false) }
    BackHandler { if (!ocupado && !restaurado) alCerrar() }
    val exportador = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri == null) { ocupado = false; return@rememberLauncherForActivityResult }
        val secreto = frase.toCharArray()
        frase = ""; repetida = ""
        ambito.launch {
            try {
                withContext(Dispatchers.IO) {
                    requireNotNull(resolver.openOutputStream(uri, "wt")).use { componente.respaldo.exportar(it, secreto) }
                }
                mensaje = "Copia guardada. Conserva la frase de paso en un lugar seguro."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mensaje = "No se completó la copia. El archivo puede estar incompleto; elimínalo y vuelve a intentarlo." }
            finally { secreto.fill('\u0000'); ocupado = false }
        }
    }
    val importador = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        ocupado = false
        pendiente = uri
    }
    pendiente?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendiente = null },
            title = { Text("Sustituir los datos locales") },
            text = { Text("Se reemplazarán perfil, historial académico, tareas, compañeros y anexos. Las copias nuevas también sustituyen el progreso de Memoria; las antiguas lo conservan. Crea antes una copia si quieres conservarlos. No se combinarán los datos.") },
            dismissButton = {
                BotonCampus(texto = "Cancelar", onClick = { pendiente = null }, tipo = TipoBoton.TEXTO)
            },
            confirmButton = { BotonCampus(texto = "Sustituir datos", tipo = TipoBoton.TEXTO, onClick = {
                pendiente = null
                ocupado = true
                val secreto = frase.toCharArray()
                frase = ""; repetida = ""
                ambito.launch {
                    try {
                        val anteriores = withContext(Dispatchers.IO) {
                            requireNotNull(resolver.openInputStream(uri)).use { componente.respaldo.restaurar(it, secreto) }
                        }
                        restaurado = true
                        // La base ya se confirmó: un fallo de avisos no debe anunciar una reversión ficticia.
                        val avisosCorrectos = try {
                            withContext(Dispatchers.IO) {
                                anteriores.forEach { componente.alarmasDeTareas.cancelar(it) }
                                val nuevas = componente.recordatoriosVigentes()
                                if (nuevas is Resultado.Exito) {
                                    nuevas.valor.forEach { componente.alarmasDeTareas.programar(it) }
                                    true
                                } else false
                            }
                        } catch (e: CancellationException) { throw e } catch (_: Exception) { false }
                        mensaje = if (avisosCorrectos) "Datos restaurados." else "Datos restaurados. Revisa los recordatorios de tareas."
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { mensaje = "No se pudo restaurar. Comprueba la frase, la versión y la integridad del archivo. Los datos previos se conservan si la transacción no se confirmó." }
                    finally { secreto.fill('\u0000'); ocupado = false }
                }
            }) },
        )
    }
    if (restaurado && !ocupado) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Restauración finalizada") },
            text = { Text(mensaje) },
            confirmButton = {
                BotonCampus(texto = "Recargar aplicación", onClick = alRestaurar, tipo = TipoBoton.TEXTO)
            },
        )
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BotonCampus(
            texto = "Volver",
            onClick = alCerrar,
            tipo = TipoBoton.TEXTO,
            habilitado = !ocupado && !restaurado,
        )
        Text("Copias de seguridad", style = MaterialTheme.typography.headlineSmall)
        Text("Traslada tus datos a otro dispositivo. La copia contiene tu perfil, historial, tareas, compañeros, archivos adjuntos y progreso de Memoria. No incluye claves del dispositivo ni preferencias independientes del historial, como el horario manual.")
        Text("Usa una frase de paso larga y única (12–256 caracteres). No hay recuperación de la frase olvidada. Elige un almacenamiento de confianza; la aplicación no sube el archivo automáticamente.")
        OutlinedTextField(value = frase, onValueChange = { if (it.length <= 256) frase = it },
            enabled = !ocupado && !restaurado, singleLine = true, label = { Text("Frase de paso") },
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = repetida, onValueChange = { if (it.length <= 256) repetida = it },
            enabled = !ocupado && !restaurado, singleLine = true, label = { Text("Repite la frase para exportar") },
            visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        BotonCampus(
            texto = "Guardar copia cifrada",
            habilitado = !ocupado && !restaurado && frase.length >= 12 && frase == repetida,
            onClick = {
                ocupado = true
                try { exportador.launch("CampusDigital.cdbak") } catch (_: Exception) {
                    ocupado = false
                    mensaje = "No se pudo abrir el selector."
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        BotonCampus(
            texto = "Restaurar desde una copia",
            tipo = TipoBoton.SECUNDARIO,
            habilitado = !ocupado && !restaurado && frase.length >= 12,
            onClick = {
                ocupado = true
                try { importador.launch(arrayOf("*/*")) } catch (_: Exception) {
                    ocupado = false
                    mensaje = "No se pudo abrir el selector."
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (ocupado) { CircularProgressIndicator(); Text("Procesando copia de seguridad…") }
        if (mensaje.isNotEmpty()) Text(mensaje, style = MaterialTheme.typography.bodyMedium)
    }
}
