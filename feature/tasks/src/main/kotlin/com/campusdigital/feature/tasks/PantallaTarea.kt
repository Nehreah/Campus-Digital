package com.campusdigital.feature.tasks

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.EncabezadoSeccion
import com.campusdigital.core.designsystem.componentes.EstadoVacio
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.iconos.IconosCampus
import com.campusdigital.core.domain.academico.carrera.SemestreActual
import com.campusdigital.core.domain.academico.tareas.TransicionesDeTarea
import com.campusdigital.core.domain.academico.tareas.ValidadorDeTarea
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Companero
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.ModalidadDeTarea
import com.campusdigital.core.model.academico.tareas.PrioridadDeTarea
import com.campusdigital.core.model.academico.tareas.RecordatorioDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import com.campusdigital.core.model.academico.tareas.TipoDeTarea
import com.campusdigital.core.model.tiempo.MomentoLocal
import com.campusdigital.platform.contacts.rememberSelectorDeContacto
import java.util.UUID
import kotlinx.coroutines.launch

/**
 * Detalle y edición de una tarea (plan 6.11).
 *
 * [tareaInicial] nula crea una tarea nueva; con valor edita la existente. Las
 * fechas se escriben en ISO local (`AAAA-MM-DD` y `HH:MM`) y la entrega usa
 * 23:59 por defecto. El peso y la nota son informativos: el promedio del SIRA
 * no cambia. Los compañeros se eligen con el selector del sistema, sin pedir
 * permisos de contactos. Los anexos se eligen con SAF y se copian cifrados al
 * guardar, cuando la tarea ya tiene identificador estable.
 */
@Suppress("LongParameterList") // Datos y callbacks de una pantalla de edición.
@Composable
fun PantallaTarea(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    tareaInicial: Tarea?,
    ahora: MomentoLocal,
    guardar: suspend (Tarea) -> Resultado<Unit>,
    archivos: AccionesSobreArchivos,
    alVolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motivo =
        when {
            !asignatura.presenteParaTareas -> "Asignatura ausente"
            asignatura.estado == EstadoAsignatura.CANCELADA -> "Asignatura cancelada"
            tareaInicial?.archivada == true -> "Archivada"
            matricula.periodo.clave != SemestreActual.claveEn(ahora.anio, ahora.mes) -> "Fuera del semestre actual"
            else -> null
        }
    if (motivo != null) {
        DetalleSinEdicion(tareaInicial, motivo, archivos, alVolver, modifier)
    } else {
        EditorDeTarea(matricula, asignatura, tareaInicial, ahora, guardar, archivos, alVolver, modifier)
    }
}

@Suppress("LongParameterList") // Datos y callbacks del editor.
@Composable
private fun EditorDeTarea(
    matricula: MatriculaSemestre,
    asignatura: AsignaturaCursada,
    tareaInicial: Tarea?,
    ahora: MomentoLocal,
    guardar: suspend (Tarea) -> Resultado<Unit>,
    archivos: AccionesSobreArchivos,
    alVolver: () -> Unit,
    modifier: Modifier,
) {
    val estado =
        rememberSaveable(tareaInicial?.id, saver = saverDeEdicion) {
            EstadoDeEdicion(tareaInicial, ahora.fechaHora.take(10))
        }
    var guardando by remember { mutableStateOf(false) }
    var error by remember(tareaInicial?.id) { mutableStateOf<String?>(null) }
    val puedeGuardar = !estado.anexosOcupados && !guardando
    BackHandler { if (puedeGuardar) alVolver() }
    val ambito = rememberCoroutineScope()
    val abrirContactos = selectorDeCompaneros(estado) { error = it }
    val aplicarTransicion: (Resultado<Tarea>) -> Unit = { resultado ->
        when (resultado) {
            is Resultado.Exito -> estado.copiarDesde(resultado.valor)
            is Resultado.Fallo -> error = resultado.error.mensaje
        }
    }
    val guardarTarea = {
        if (!guardando && !estado.anexosOcupados) {
            val pesoResultado = ValidadorDeTarea.interpretarPeso(estado.peso)
            val notaResultado = ValidadorDeTarea.interpretarNota(estado.nota)
            val errorValores =
                (pesoResultado as? Resultado.Fallo)?.error?.mensaje
                    ?: (notaResultado as? Resultado.Fallo)?.error?.mensaje
            if (errorValores != null) {
                error = errorValores
            } else {
                error = null
                guardando = true
                ambito.launch {
                    val aviso =
                        guardarConAnexos(
                            estado = estado,
                            tarea = estado.aTarea(matricula, asignatura, tareaInicial, ahora),
                            guardar = guardar,
                            archivos = archivos,
                        )
                    if (aviso == null) {
                        alVolver()
                    } else {
                        error = aviso
                        guardando = false
                    }
                }
            }
        }
        Unit
    }
    val avisar: (String) -> Unit = { error = it }
    val tareaActual = estado.aTarea(matricula, asignatura, tareaInicial, ahora)
    Column(modifier.fillMaxSize()) {
        EncabezadoSeccion(
            titulo = if (tareaInicial == null) "Nueva tarea" else "Editar tarea",
            subtitulo = asignatura.nombre,
            accion = {
                IconButton(onClick = alVolver, enabled = puedeGuardar) {
                    Icon(IconosCampus.ArrowBack, contentDescription = "Volver a la asignatura")
                }
            },
        )
        FormularioDeTarea(
            estado = estado,
            tareaInicial = tareaInicial,
            tareaActual = tareaActual,
            ahora = ahora,
            archivos = archivos,
            puedeEditarAnexos = puedeGuardar,
            alAgregarCompanero = abrirContactos,
            alAplicarTransicion = aplicarTransicion,
            alAvisar = avisar,
            modifier = Modifier.weight(1f),
        )
        PieDeTarea(tareaInicial, guardarTarea, guardando, puedeGuardar, error)
    }
}

@Composable
private fun DetalleSinEdicion(
    tarea: Tarea?,
    motivo: String,
    archivos: AccionesSobreArchivos,
    alVolver: () -> Unit,
    modifier: Modifier,
) {
    if (tarea == null) {
        EstadoVacio(
            titulo = "No se puede crear la tarea",
            mensaje = motivo,
            modifier = modifier,
            textoAccion = "Volver",
            onAccion = alVolver,
        )
        return
    }
    var aviso by remember { mutableStateOf<String?>(null) }
    Column(modifier.fillMaxSize()) {
        EncabezadoSeccion(
            titulo = tarea.titulo,
            subtitulo = tarea.periodo.clave,
            accion = {
                IconButton(onClick = alVolver) {
                    Icon(IconosCampus.ArrowBack, contentDescription = "Volver a la asignatura")
                }
            },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            TareaEnSoloLectura(tarea, motivo, archivos) { aviso = it }
        }
        aviso?.let { Text(it, modifier = Modifier.padding(16.dp)) }
    }
}

@Composable
private fun PieDeTarea(
    tareaInicial: Tarea?,
    guardar: () -> Unit,
    guardando: Boolean,
    habilitado: Boolean,
    error: String?,
) {
    error?.let {
        Text(
            it,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
        )
    }
    BotonCampus(
        texto = if (tareaInicial == null) "Crear tarea" else "Guardar cambios",
        onClick = guardar,
        cargando = guardando,
        habilitado = habilitado,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}

/** Selector del sistema que agrega el contacto como compañero y pasa la tarea a grupo. */
@Composable
private fun selectorDeCompaneros(
    estado: EstadoDeEdicion,
    alFallar: (String) -> Unit,
): () -> Unit =
    rememberSelectorDeContacto(
        alElegir = { contacto ->
            estado.companeros = estado.companeros + Companero(contacto.nombre, contacto.telefono, contacto.correo)
            estado.modalidad = ModalidadDeTarea.GRUPO
        },
        alFallar = { alFallar("No se pudo leer el contacto elegido.") },
    )

@Suppress("LongParameterList") // Campos, estado y callbacks del formulario.
@Composable
private fun FormularioDeTarea(
    estado: EstadoDeEdicion,
    tareaInicial: Tarea?,
    tareaActual: Tarea,
    ahora: MomentoLocal,
    archivos: AccionesSobreArchivos,
    puedeEditarAnexos: Boolean,
    alAgregarCompanero: () -> Unit,
    alAplicarTransicion: (Resultado<Tarea>) -> Unit,
    alAvisar: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = estado.titulo,
            onValueChange = { estado.titulo = it.take(ValidadorDeTarea.TITULO_MAXIMO) },
            label = { Text("Título") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = estado.descripcion,
            onValueChange = { estado.descripcion = it.take(ValidadorDeTarea.DESCRIPCION_MAXIMA) },
            label = { Text("Descripción (opcional)") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        CamposDeFechaYHora(estado)
        CamposDeRecordatorio(estado)
        SeleccionesDeTarea(estado)
        CamposDeValores(estado)
        SeccionDeCompaneros(estado, alAgregarCompanero)
        SeccionDeAnexos(
            anexos = estado.anexos,
            pendientes = estado.pendientes,
            tareaId = estado.id,
            acciones = archivos,
            alCambiarAnexos = { estado.anexos = it },
            alCambiarPendientes = { estado.pendientes = it },
            alAvisar = alAvisar,
            puedeEditar = puedeEditarAnexos,
            alOcupar = { estado.anexosOcupados = it },
        )
        if (tareaInicial != null) {
            AccionesDeEstado(
                estado = estado,
                alIniciar = { alAplicarTransicion(TransicionesDeTarea.iniciar(tareaActual)) },
                alEntregar = {
                    alAplicarTransicion(
                        TransicionesDeTarea.marcarEntregada(tareaActual, ahora.fechaHora),
                    )
                },
                alReabrir = { alAplicarTransicion(TransicionesDeTarea.reabrir(tareaActual)) },
            )
        }
        Text(
            "El peso y la nota son informativos: no alteran el promedio del SIRA.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CamposDeRecordatorio(estado: EstadoDeEdicion) {
    ChipsDeOpciones(
        etiqueta = "Recordatorio",
        opciones = RecordatorioDeTarea.entries,
        seleccion = estado.recordatorio,
        texto = ::nombreRecordatorio,
        alElegir = { estado.recordatorio = it },
    )
    if (estado.recordatorio == RecordatorioDeTarea.PERSONALIZADO) {
        OutlinedTextField(
            value = estado.fechaRecordatorio,
            onValueChange = { estado.fechaRecordatorio = it.take(16) },
            label = { Text("Aviso (AAAA-MM-DD HH:MM)") },
            supportingText = { Text("Hora de Bogotá, antes de la entrega.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun nombreRecordatorio(recordatorio: RecordatorioDeTarea): String =
    when (recordatorio) {
        RecordatorioDeTarea.NINGUNO -> "Ninguno"
        RecordatorioDeTarea.TRES_HORAS_ANTES -> "3 horas antes"
        RecordatorioDeTarea.UN_DIA_ANTES -> "1 día antes"
        RecordatorioDeTarea.PERSONALIZADO -> "Personalizado"
    }

@Composable
private fun SeleccionesDeTarea(estado: EstadoDeEdicion) {
    ChipsDeOpciones(
        etiqueta = "Tipo",
        opciones = TipoDeTarea.entries,
        seleccion = estado.tipo,
        texto = ::etiquetaTipo,
        alElegir = { estado.tipo = it },
    )
    ChipsDeOpciones(
        etiqueta = "Prioridad",
        opciones = PrioridadDeTarea.entries,
        seleccion = estado.prioridad,
        texto = ::nombrePrioridad,
        alElegir = { estado.prioridad = it },
    )
    ChipsDeOpciones(
        etiqueta = "Modalidad",
        opciones = ModalidadDeTarea.entries,
        seleccion = estado.modalidad,
        texto = ::nombreModalidad,
        alElegir = { estado.modalidad = it },
    )
}

@Composable
private fun CamposDeFechaYHora(estado: EstadoDeEdicion) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = estado.fecha,
            onValueChange = { estado.fecha = it.take(10) },
            label = { Text("Fecha (AAAA-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = estado.hora,
            onValueChange = { estado.hora = it.take(5) },
            label = { Text("Hora (HH:MM)") },
            singleLine = true,
            modifier = Modifier.weight(0.7f),
        )
    }
}

@Composable
private fun CamposDeValores(estado: EstadoDeEdicion) {
    val errorPeso = (ValidadorDeTarea.interpretarPeso(estado.peso) as? Resultado.Fallo)?.error?.mensaje
    val errorNota = (ValidadorDeTarea.interpretarNota(estado.nota) as? Resultado.Fallo)?.error?.mensaje
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = estado.peso,
            onValueChange = { estado.peso = it },
            label = { Text("Peso % (opcional)") },
            singleLine = true,
            isError = errorPeso != null,
            supportingText = errorPeso?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
            value = estado.nota,
            onValueChange = { estado.nota = it },
            label = { Text("Nota (opcional)") },
            singleLine = true,
            isError = errorNota != null,
            supportingText = errorNota?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SeccionDeCompaneros(
    estado: EstadoDeEdicion,
    alAgregar: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Compañeros",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        estado.companeros.forEachIndexed { indice, companero ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildString {
                        append(companero.nombre)
                        companero.telefono?.takeIf(String::isNotBlank)?.let { append(" · $it") }
                        companero.correo?.takeIf(String::isNotBlank)?.let { append(" · $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                BotonCampus(
                    texto = "Quitar",
                    onClick = { estado.companeros = estado.companeros.filterIndexed { i, _ -> i != indice } },
                    tipo = TipoBoton.TEXTO,
                )
            }
        }
        BotonCampus(texto = "Agregar desde contactos", onClick = alAgregar, tipo = TipoBoton.TEXTO)
    }
}

@Composable
private fun AccionesDeEstado(
    estado: EstadoDeEdicion,
    alIniciar: () -> Unit,
    alEntregar: () -> Unit,
    alReabrir: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "Estado",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            when (estado.estado) {
                EstadoDeTarea.PENDIENTE -> "Pendiente"
                EstadoDeTarea.EN_CURSO -> "En curso"
                EstadoDeTarea.ENTREGADA ->
                    "Entregada${estado.fechaReal?.let { " el ${fechaCorta(it)}" }.orEmpty()}"
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (estado.estado == EstadoDeTarea.PENDIENTE) {
                BotonCampus(texto = "Iniciar", onClick = alIniciar, tipo = TipoBoton.TEXTO)
            }
            if (estado.estado != EstadoDeTarea.ENTREGADA) {
                BotonCampus(texto = "Marcar entregada", onClick = alEntregar, tipo = TipoBoton.TEXTO)
            } else {
                BotonCampus(texto = "Reabrir", onClick = alReabrir, tipo = TipoBoton.TEXTO)
            }
        }
    }
}

@Composable
private fun <T> ChipsDeOpciones(
    etiqueta: String,
    opciones: List<T>,
    seleccion: T,
    texto: (T) -> String,
    alElegir: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            opciones.forEach { opcion ->
                FilterChip(
                    selected = opcion == seleccion,
                    onClick = { alElegir(opcion) },
                    label = { Text(texto(opcion)) },
                    colors =
                        androidx.compose.material3.FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                )
            }
        }
    }
}

private fun nombrePrioridad(prioridad: PrioridadDeTarea): String =
    when (prioridad) {
        PrioridadDeTarea.BAJA -> "Baja"
        PrioridadDeTarea.MEDIA -> "Media"
        PrioridadDeTarea.ALTA -> "Alta"
    }

private fun nombreModalidad(modalidad: ModalidadDeTarea): String =
    when (modalidad) {
        ModalidadDeTarea.INDIVIDUAL -> "Individual"
        ModalidadDeTarea.GRUPO -> "En grupo"
    }

/** Guarda la tarea y, si todo va bien, copia los archivos pendientes al almacén cifrado. */
private suspend fun guardarConAnexos(
    estado: EstadoDeEdicion,
    tarea: Tarea,
    guardar: suspend (Tarea) -> Resultado<Unit>,
    archivos: AccionesSobreArchivos,
): String? {
    val resultado =
        GuardarTareaConAnexos.ejecutar(
            tarea = tarea,
            anexosActuales = estado.anexos,
            pendientes = estado.pendientes,
            guardar = guardar,
            importarArchivo = archivos.importar,
        )
    estado.anexos = resultado.anexosActualizados
    estado.pendientes = resultado.pendientesRestantes
    return resultado.aviso
}

/** Estado editable y guardable; sobrevive a un giro de pantalla. */
private class EstadoDeEdicion(
    inicial: Tarea? = null,
    fechaPorDefecto: String = "2000-01-01",
) {
    var id by mutableStateOf(inicial?.id ?: "tarea-${UUID.randomUUID()}")
    var titulo by mutableStateOf(inicial?.titulo.orEmpty())
    var descripcion by mutableStateOf(inicial?.descripcion.orEmpty())
    var fecha by mutableStateOf(fechaDe(inicial?.fechaEntrega).ifEmpty { fechaPorDefecto })
    var hora by mutableStateOf(horaDe(inicial?.fechaEntrega).ifEmpty { "23:59" })
    var tipo by mutableStateOf(inicial?.tipo ?: TipoDeTarea.OTRO)
    var prioridad by mutableStateOf(inicial?.prioridad ?: PrioridadDeTarea.MEDIA)
    var modalidad by mutableStateOf(inicial?.modalidad ?: ModalidadDeTarea.INDIVIDUAL)
    var estado by mutableStateOf(inicial?.estado ?: EstadoDeTarea.PENDIENTE)
    var recordatorio by mutableStateOf(inicial?.recordatorio ?: RecordatorioDeTarea.UN_DIA_ANTES)
    var fechaRecordatorio by mutableStateOf(inicial?.fechaRecordatorio.orEmpty().replace('T', ' '))
    var peso by mutableStateOf(inicial?.pesoPorcentaje?.toString().orEmpty())
    var nota by mutableStateOf(
        inicial
            ?.nota
            ?.toString()
            ?.replace('.', ',')
            .orEmpty(),
    )
    var companeros by mutableStateOf(inicial?.companeros.orEmpty())
    var anexos by mutableStateOf(inicial?.anexos.orEmpty())
    var pendientes by mutableStateOf(emptyList<ArchivoPendiente>())
    var anexosOcupados by mutableStateOf(false)
    var fechaReal by mutableStateOf(inicial?.fechaEntregaReal)

    fun copiarDesde(tarea: Tarea) {
        estado = tarea.estado
        fechaReal = tarea.fechaEntregaReal
    }

    fun aTarea(
        matricula: MatriculaSemestre,
        asignatura: AsignaturaCursada,
        inicial: Tarea?,
        ahora: MomentoLocal,
    ): Tarea =
        Tarea(
            id = id,
            periodo = matricula.periodo,
            codigo = asignatura.codigo,
            grupo = asignatura.grupo,
            titulo = titulo.trim(),
            fechaEntrega = "${fecha.trim()}T${hora.trim()}",
            descripcion = descripcion.trim(),
            tipo = tipo,
            prioridad = prioridad,
            modalidad = modalidad,
            estado = estado,
            companeros = companeros,
            anexos = anexos,
            pesoPorcentaje = (ValidadorDeTarea.interpretarPeso(peso) as? Resultado.Exito)?.valor,
            nota = (ValidadorDeTarea.interpretarNota(nota) as? Resultado.Exito)?.valor,
            fechaEntregaReal = if (estado == EstadoDeTarea.ENTREGADA) fechaReal ?: ahora.fechaHora else null,
            recordatorio = recordatorio,
            archivada = inicial?.archivada ?: false,
            fechaRecordatorio =
                if (recordatorio == RecordatorioDeTarea.PERSONALIZADO) {
                    fechaRecordatorio.trim().replace(' ', 'T')
                } else {
                    null
                },
        )
}

private fun fechaDe(iso: String?): String = if (iso != null && iso.length >= 10) iso.take(10) else ""

private fun horaDe(iso: String?): String =
    if (iso != null && iso.length >= 16) {
        iso.substring(11, 16)
    } else {
        ""
    }

private val saverDeEdicion: Saver<EstadoDeEdicion, Any> =
    listSaver(
        save = { estado ->
            buildList {
                add(estado.id)
                add(estado.titulo)
                add(estado.descripcion)
                add(estado.fecha)
                add(estado.hora)
                add(estado.tipo.name)
                add(estado.prioridad.name)
                add(estado.modalidad.name)
                add(estado.estado.name)
                add(estado.peso)
                add(estado.nota)
                add(estado.fechaReal.orEmpty())
                add(estado.companeros.size.toString())
                estado.companeros.forEach { companero ->
                    add(companero.nombre)
                    add(companero.telefono.orEmpty())
                    add(companero.correo.orEmpty())
                }
                add(estado.anexos.size.toString())
                estado.anexos.forEach { anexo ->
                    add(anexo.tipo.name)
                    add(anexo.titulo.orEmpty())
                    add(anexo.nombreArchivo.orEmpty())
                    add(anexo.url.orEmpty())
                    add(anexo.tamanoBytes.toString())
                    add(anexo.archivoId.orEmpty())
                }
                add(estado.pendientes.size.toString())
                estado.pendientes.forEach { archivo ->
                    add(archivo.uri)
                    add(archivo.nombre)
                    add(archivo.tamanoBytes.toString())
                    add(archivo.id)
                }
                add(estado.recordatorio.name)
                add(estado.fechaRecordatorio)
            }
        },
        restore = { valores ->
            val lector = LectorDeEstado(valores)
            EstadoDeEdicion().apply {
                id = lector.texto()
                titulo = lector.texto()
                descripcion = lector.texto()
                fecha = lector.texto()
                hora = lector.texto()
                tipo = TipoDeTarea.valueOf(lector.texto())
                prioridad = PrioridadDeTarea.valueOf(lector.texto())
                modalidad = ModalidadDeTarea.valueOf(lector.texto())
                estado = EstadoDeTarea.valueOf(lector.texto())
                peso = lector.texto()
                nota = lector.texto()
                fechaReal = lector.opcional()
                companeros =
                    List(lector.numero()) {
                        Companero(
                            nombre = lector.texto(),
                            telefono = lector.opcional(),
                            correo = lector.opcional(),
                        )
                    }
                anexos =
                    List(lector.numero()) {
                        Anexo(
                            tipo = TipoDeAnexo.valueOf(lector.texto()),
                            titulo = lector.opcional(),
                            nombreArchivo = lector.opcional(),
                            url = lector.opcional(),
                            tamanoBytes = lector.texto().toLong(),
                            archivoId = lector.opcional(),
                        )
                    }
                pendientes =
                    List(lector.numero()) {
                        ArchivoPendiente(
                            uri = lector.texto(),
                            nombre = lector.texto(),
                            tamanoBytes = lector.texto().toLong(),
                            id = lector.texto(),
                        )
                    }
                lector.siguienteSiExiste()?.let { recordatorio = RecordatorioDeTarea.valueOf(it) }
                fechaRecordatorio = lector.siguienteSiExiste().orEmpty()
            }
        },
    )

/** Lee en orden los valores planos del `listSaver` de la edición. */
private class LectorDeEstado(
    private val valores: List<String>,
) {
    private var indice = 0

    fun texto(): String = valores[indice++]

    fun opcional(): String? = texto().takeIf(String::isNotEmpty)

    fun numero(): Int = texto().toInt()

    fun siguienteSiExiste(): String? = valores.getOrNull(indice++)
}
