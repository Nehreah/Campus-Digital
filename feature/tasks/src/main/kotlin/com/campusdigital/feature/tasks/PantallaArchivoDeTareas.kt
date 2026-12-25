package com.campusdigital.feature.tasks

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import kotlinx.coroutines.launch

@Composable
fun PantallaArchivoDeTareas(
    cargar: suspend () -> Resultado<List<EntradaDeArchivo>>,
    archivar: suspend (EntradaDeArchivo) -> Resultado<Unit>,
    archivos: AccionesSobreArchivos,
    alVolver: () -> Unit,
) {
    var intento by remember { mutableIntStateOf(0) }
    var resultado by remember { mutableStateOf<Resultado<List<EntradaDeArchivo>>?>(null) }
    var idElegido by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(intento) { resultado = cargar() }
    val entradas = (resultado as? Resultado.Exito)?.valor.orEmpty()
    val elegida = entradas.firstOrNull { it.tarea.id == idElegido }

    if (elegida != null) {
        DetalleDeArchivo(
            entrada = elegida,
            archivos = archivos,
            archivar = archivar,
            recargar = { intento++ },
            alVolver = { idElegido = null },
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        EncabezadoDeArchivo("Archivo de tareas", "Semestres anteriores y tareas fuera de la matrícula", alVolver)
        when (val carga = resultado) {
            null -> CircularProgressIndicator(Modifier.padding(16.dp))
            is Resultado.Fallo ->
                EstadoVacio(
                    titulo = "No se pudo abrir el archivo",
                    mensaje = carga.error.mensaje,
                    textoAccion = "Reintentar",
                    onAccion = { intento++ },
                )
            is Resultado.Exito ->
                ListaDelArchivo(entradas) { idElegido = it.tarea.id }
        }
    }
}

@Composable
private fun ListaDelArchivo(
    entradas: List<EntradaDeArchivo>,
    alElegir: (EntradaDeArchivo) -> Unit,
) {
    if (entradas.isEmpty()) {
        EstadoVacio(
            titulo = "Sin tareas en el archivo",
            mensaje = "Aquí aparecerán las tareas fuera del semestre activo.",
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(entradas, key = { it.tarea.id }) { entrada ->
            TarjetaCampus(
                modifier = Modifier.fillMaxWidth(),
                onClick = { alElegir(entrada) },
            ) {
                Text(entrada.tarea.titulo, style = MaterialTheme.typography.titleSmall)
                Text("${entrada.tarea.periodo.clave} · ${entrada.asignatura}")
                Text(
                    entrada.motivo,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun DetalleDeArchivo(
    entrada: EntradaDeArchivo,
    archivos: AccionesSobreArchivos,
    archivar: suspend (EntradaDeArchivo) -> Resultado<Unit>,
    recargar: () -> Unit,
    alVolver: () -> Unit,
) {
    var confirmando by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    val ambito = rememberCoroutineScope()
    val puedeArchivar = !entrada.tarea.archivada || entrada.puedeRetirarPdf
    BackHandler { if (!guardando) alVolver() }
    Column(Modifier.fillMaxSize()) {
        EncabezadoDeArchivo(entrada.tarea.titulo, entrada.asignatura) { if (!guardando) alVolver() }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            TareaEnSoloLectura(entrada.tarea, entrada.motivo, archivos) { aviso = it }
            archivos.exportarPdf?.takeIf { entrada.puedeRetirarPdf }?.let { exportar ->
                ExportarPdfDelArchivo(
                    pdf = entrada.pdf,
                    exportar = exportar,
                    disponible = !guardando,
                    alCambiarOcupacion = { guardando = it },
                    alAvisar = { aviso = it },
                )
            }
        }
        aviso?.let { Text(it, modifier = Modifier.padding(horizontal = 16.dp)) }
        if (puedeArchivar) {
            BotonCampus(
                texto = if (entrada.tarea.archivada) "Eliminar PDF del semestre" else "Archivar tarea",
                onClick = { confirmando = true },
                tipo = TipoBoton.TEXTO,
                habilitado = !guardando,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
    if (confirmando) {
        ConfirmarArchivo(
            entrada = entrada,
            alCancelar = { confirmando = false },
            alConfirmar = {
                confirmando = false
                guardando = true
                ambito.launch {
                    try {
                        aviso =
                            when (val resultado = archivar(entrada)) {
                                is Resultado.Exito -> "Tarea archivada."
                                is Resultado.Fallo -> resultado.error.mensaje
                            }
                        recargar()
                    } finally {
                        guardando = false
                    }
                }
            },
        )
    }
}

@Composable
private fun ConfirmarArchivo(
    entrada: EntradaDeArchivo,
    alCancelar: () -> Unit,
    alConfirmar: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = alCancelar,
        title = { Text("Confirmar archivo") },
        text = {
            Text(
                if (entrada.puedeRetirarPdf) {
                    "Se eliminarán ${entrada.pdf.size} PDF de esta tarea. " +
                        "Puedes abrirlos o guardar copias antes de confirmar. No se puede deshacer."
                } else {
                    "La tarea quedará en solo lectura y conservará sus anexos."
                },
            )
        },
        confirmButton = { BotonCampus(texto = "Confirmar", onClick = alConfirmar, tipo = TipoBoton.TEXTO) },
        dismissButton = { BotonCampus(texto = "Volver a la tarea", onClick = alCancelar, tipo = TipoBoton.TEXTO) },
    )
}

@Composable
private fun ExportarPdfDelArchivo(
    pdf: List<Anexo>,
    exportar: suspend (String, Uri) -> Resultado<Unit>,
    disponible: Boolean,
    alCambiarOcupacion: (Boolean) -> Unit,
    alAvisar: (String) -> Unit,
) {
    var idElegido by rememberSaveable { mutableStateOf<String?>(null) }
    val ambito = rememberCoroutineScope()
    val selector =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { destino ->
            val id = idElegido
            idElegido = null
            if (destino != null && id != null) {
                alCambiarOcupacion(true)
                ambito.launch {
                    try {
                        when (val resultado = exportar(id, destino)) {
                            is Resultado.Exito -> alAvisar("Copia del PDF guardada.")
                            is Resultado.Fallo -> alAvisar(resultado.error.mensaje)
                        }
                    } finally {
                        alCambiarOcupacion(false)
                    }
                }
            }
        }
    pdf.forEach { anexo ->
        val id = anexo.archivoId
        if (id != null) {
            val nombre = anexo.nombreArchivo ?: "Tarea.pdf"
            BotonCampus(
                texto = "Guardar copia: $nombre",
                onClick = {
                    idElegido = id
                    selector.launch(nombre)
                },
                tipo = TipoBoton.TEXTO,
                habilitado = disponible,
            )
        }
    }
}

@Composable
internal fun TareaEnSoloLectura(
    tarea: Tarea,
    motivo: String,
    archivos: AccionesSobreArchivos,
    alAvisar: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Solo lectura · $motivo", style = MaterialTheme.typography.labelLarge)
        Text("Entrega: ${fechaCorta(tarea.fechaEntrega)}")
        Text(
            when (tarea.estado) {
                EstadoDeTarea.PENDIENTE -> "Pendiente"
                EstadoDeTarea.EN_CURSO -> "En curso"
                EstadoDeTarea.ENTREGADA -> "Entregada"
            },
        )
        if (tarea.descripcion.isNotBlank()) Text(tarea.descripcion)
        tarea.pesoPorcentaje?.let { Text("Peso: $it %") }
        tarea.nota?.let { Text("Nota: $it") }
        tarea.companeros.forEach { companero ->
            Text(listOfNotNull(companero.nombre, companero.telefono, companero.correo).joinToString(" · "))
        }
        SeccionDeAnexos(
            anexos = tarea.anexos,
            pendientes = emptyList(),
            tareaId = tarea.id,
            acciones = archivos,
            alCambiarAnexos = {},
            alCambiarPendientes = {},
            alAvisar = alAvisar,
            puedeEditar = false,
            alOcupar = {},
        )
    }
}

@Composable
private fun EncabezadoDeArchivo(
    titulo: String,
    subtitulo: String,
    alVolver: () -> Unit,
) {
    EncabezadoSeccion(
        titulo = titulo,
        subtitulo = subtitulo,
        accion = {
            IconButton(onClick = alVolver) {
                Icon(IconosCampus.ArrowBack, contentDescription = "Volver")
            }
        },
    )
}
