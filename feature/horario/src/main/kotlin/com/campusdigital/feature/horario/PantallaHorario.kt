package com.campusdigital.feature.horario

import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.CapsulaHorario
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.domain.academico.horario.AsignaturaEnHorario
import com.campusdigital.core.domain.academico.horario.EmparejadorDeHorario
import com.campusdigital.core.domain.academico.horario.HorarioEmparejado
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario
import com.campusdigital.core.model.academico.horario.RepositorioDeHorarioManual
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException

/**
 * Módulo desplegable con el horario del periodo (plan 6.4, 6.5 y 8.6).
 *
 * Recibe la matrícula, una función que carga los bloques incluidos en el APK y
 * el repositorio de bloques manuales. Si el paquete de ese periodo no existe,
 * delega en [HorarioNoDisponible]; si existe, empareja las asignaturas y
 * dibuja una columna por día. Los bloques manuales se suman al paquete y se
 * muestran marcados; nunca sobrescriben la fuente.
 */
@Composable
fun ModuloDeHorario(
    matricula: MatriculaSemestre,
    cargarHorario: suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>,
    repositorioManual: RepositorioDeHorarioManual,
    alIrAlEdificio: (String) -> Unit,
    modifier: Modifier = Modifier,
    actualizarHorario: (suspend (PeriodoAcademico) -> Resultado<List<BloqueHorario>>)? = null,
    descripcionHorario: (suspend (PeriodoAcademico) -> String?)? = null,
) {
    val periodo = matricula.periodo
    var desplegado by rememberSaveable(periodo.clave) { mutableStateOf(false) }
    var intento by remember(periodo.clave) { mutableIntStateOf(0) }
    var recargaManual by remember(periodo.clave) { mutableIntStateOf(0) }
    var cargando by remember(periodo.clave, intento) { mutableStateOf(false) }
    var resultado by remember(periodo.clave, intento) {
        mutableStateOf<Resultado<List<BloqueHorario>>?>(null)
    }
    var manuales by remember(periodo.clave) { mutableStateOf<List<BloqueHorario>>(emptyList()) }
    var manualPara by remember(periodo.clave) { mutableStateOf<AsignaturaEnHorario?>(null) }
    var errorLecturaManual by remember(periodo.clave) { mutableStateOf(false) }
    var errorBorradoManual by remember(periodo.clave) { mutableStateOf<String?>(null) }
    var errorManual by remember(periodo.clave) { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()
    var actualizando by remember(periodo.clave) { mutableStateOf(false) }
    var descripcionLocal by remember(periodo.clave) { mutableStateOf<String?>(null) }
    var mensajeActualizacion by remember(periodo.clave) { mutableStateOf<String?>(null) }

    LaunchedEffect(desplegado, intento, periodo.clave) {
        if (!desplegado || resultado != null) return@LaunchedEffect
        cargando = true
        try {
            resultado = cargarHorario(periodo)
            descripcionLocal = descripcionHorario?.invoke(periodo)
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) {
            if (resultado == null) resultado = Resultado.Fallo(ErrorDeOperacion("horario_local_lectura","No se pudo leer el horario local."))
        } finally { cargando = false }
    }
    LaunchedEffect(desplegado, periodo.clave, recargaManual) {
        if (desplegado) {
            try { manuales = repositorioManual.bloques(periodo); errorLecturaManual = false }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { errorLecturaManual = true }
        }
    }

    Column(modifier = modifier) {
        BotonCampus(
            texto = if (desplegado) "Ocultar horario" else "Ver horario",
            onClick = { desplegado = !desplegado },
            tipo = TipoBoton.TEXTO,
            modifier = Modifier.padding(start = 8.dp),
        )
        if (desplegado) {
            descripcionLocal?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            if (actualizarHorario != null) {
                BotonCampus(
                    texto = if (actualizando) "Actualizando…" else "Actualizar horario",
                    habilitado = !actualizando && !cargando,
                    tipo = TipoBoton.TEXTO,
                    onClick = {
                    alcance.launch {
                        actualizando = true
                        mensajeActualizacion = null
                        try {
                            when (val nuevo = actualizarHorario(periodo)) {
                                is Resultado.Exito -> {
                                    resultado = nuevo
                                    val desc = try {
                                        descripcionHorario?.invoke(periodo) to true
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        null to false
                                    }
                                    descripcionLocal = desc.first
                                    mensajeActualizacion = if (desc.second) {
                                        "Horario local verificado."
                                    } else {
                                        "Horario local verificado (fecha de actualización desconocida)."
                                    }
                                }
                                is Resultado.Fallo -> mensajeActualizacion = nuevo.error.mensaje
                            }
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { mensajeActualizacion = "No se pudo actualizar; se conserva el horario disponible." }
                        finally { actualizando = false }
                    }
                },
                )
            } else {
                Text("Consulta local · actualización remota no configurada", style = MaterialTheme.typography.labelSmall)
            }
            mensajeActualizacion?.let { Text(it,style = MaterialTheme.typography.bodySmall) }
            if (errorLecturaManual) {
                Text("No se pudieron leer los bloques manuales; no se han borrado. Se conserva lo ya cargado.")
                BotonCampus(
                    texto = "Reintentar bloques manuales",
                    onClick = { recargaManual++ },
                    tipo = TipoBoton.TEXTO,
                )
            }
            errorBorradoManual?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            CuerpoDelHorario(
                cargando = cargando,
                resultado = resultado,
                matricula = matricula,
                manuales = manuales,
                alReintentar = { intento++ },
                alAgregarManual = { asignatura -> if (!errorLecturaManual && !actualizando) manualPara = asignatura },
                alQuitarManual = { bloque ->
                    alcance.launch {
                        if (!errorLecturaManual && !actualizando) {
                            errorBorradoManual = null
                            try { repositorioManual.borrar(bloque); recargaManual++ }
                            catch (e: CancellationException) { throw e }
                            catch (_: Exception) { errorBorradoManual = "No se pudo quitar el bloque." }
                        }
                    }
                },
                alIrAlEdificio = alIrAlEdificio,
            )
        }
    }

    manualPara?.let { asignatura ->
        DialogoBloqueManual(
            periodo = periodo,
            asignatura = asignatura,
            error = errorManual,
            alGuardar = { bloque ->
                alcance.launch {
                    try { when (val guardado = repositorioManual.guardar(bloque)) {
                        is Resultado.Exito -> {
                            errorManual = null
                            manualPara = null
                            recargaManual++
                        }

                        is Resultado.Fallo -> errorManual = guardado.error.mensaje
                    } } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { errorManual = "No se pudo guardar el bloque manual." }
                }
            },
            alCerrar = {
                errorManual = null
                manualPara = null
            },
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun CuerpoDelHorario(
    cargando: Boolean,
    resultado: Resultado<List<BloqueHorario>>?,
    matricula: MatriculaSemestre,
    manuales: List<BloqueHorario>,
    alReintentar: () -> Unit,
    alAgregarManual: (AsignaturaEnHorario) -> Unit,
    alQuitarManual: (BloqueHorario) -> Unit,
    alIrAlEdificio: (String) -> Unit,
) {
    when {
        cargando ->
            Box(Modifier.padding(8.dp)) {
                CircularProgressIndicator(Modifier.size(24.dp))
            }

        resultado == null -> Unit
        resultado is Resultado.Fallo -> {
            if (resultado.error.codigo == CODIGO_SIN_PAQUETE) {
                HorarioNoDisponible()
            } else {
                Column {
                    Text(resultado.error.mensaje)
                    BotonCampus(
                        texto = "Reintentar consulta local",
                        onClick = alReintentar,
                        tipo = TipoBoton.TEXTO,
                    )
                }
            }
            when (val manual = EmparejadorDeHorario.emparejar(matricula, manuales, permitirSinBloques = true)) {
                is Resultado.Exito -> ContenidoDelHorario(manual.valor, manuales = manuales,
                    alAgregarManual = alAgregarManual, alQuitarManual = alQuitarManual, alIrAlEdificio = alIrAlEdificio)
                is Resultado.Fallo -> Text(manual.error.mensaje)
            }
        }

        resultado is Resultado.Exito -> {
            val todos = resultado.valor + manuales
            when (val emparejado = EmparejadorDeHorario.emparejar(matricula, todos)) {
                is Resultado.Fallo -> Text(emparejado.error.mensaje)
                is Resultado.Exito ->
                    ContenidoDelHorario(
                        horario = emparejado.valor,
                        manuales = manuales,
                        alAgregarManual = alAgregarManual,
                        alQuitarManual = alQuitarManual,
                        alIrAlEdificio = alIrAlEdificio,
                    )
            }
        }
    }
}

/** Constante compartida con el cargador de `:app`. */
private const val CODIGO_SIN_PAQUETE: String = "horario_no_incluido"

/**
 * Columnas por día con desplazamiento horizontal y cápsulas en orden de hora
 * (plan 6.4 y 6.5). Los choques se resaltan con el color de error del tema;
 * las prácticas de día completo, los bloques sin espacio y los manuales llevan
 * su propia etiqueta.
 */
@Composable
internal fun ContenidoDelHorario(
    horario: HorarioEmparejado,
    modifier: Modifier = Modifier,
    manuales: List<BloqueHorario> = emptyList(),
    alAgregarManual: ((AsignaturaEnHorario) -> Unit)? = null,
    alQuitarManual: ((BloqueHorario) -> Unit)? = null,
    alIrAlEdificio: ((String) -> Unit)? = null,
) {
    val paletas = paletasDeHorario()
    val bloques = remember(horario) { bloquesParaPantalla(horario) }
    val enChoque = remember(horario) { clavesEnChoque(horario) }
    val clavesManuales = remember(manuales) { manuales.map(::claveDe).toSet() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (horario.choques.isNotEmpty()) {
            Text(
                "${horario.choques.size} choque(s) de horario",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
            )
        }
        val porDia = bloques.groupBy { it.bloque.dia }
        val dias = DiaDeHorario.entries.filter(porDia::containsKey)
        if (dias.isEmpty()) {
            Text("No hay bloques con hora en este periodo.")
        } else {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                dias.forEach { dia ->
                    ColumnaDelDia(
                        dia = dia,
                        bloques = porDia.getValue(dia),
                        paletas = paletas,
                        clavesEnChoque = enChoque,
                        clavesManuales = clavesManuales,
                        alIrAlEdificio = alIrAlEdificio,
                    )
                }
            }
        }
        if (manuales.isNotEmpty()) {
            SeccionDeManuales(manuales, alQuitarManual, alIrAlEdificio)
        }
        if (horario.sinHorarioFijo.isNotEmpty()) {
            SeccionDeCasos(
                titulo = "Sin horario fijo",
                detalle = "La fuente solo trae «—» para esta asignatura.",
                asignaturas = horario.sinHorarioFijo,
                alAgregarManual = alAgregarManual,
            )
        }
        if (horario.sinHorarioEnLaFuente.isNotEmpty()) {
            SeccionDeCasos(
                titulo = "Sin horario en la fuente",
                detalle = "La asignatura está matriculada, pero no aparece en el horario del periodo.",
                asignaturas = horario.sinHorarioEnLaFuente,
                alAgregarManual = alAgregarManual,
            )
        }
    }
}

@Composable
private fun ColumnaDelDia(
    dia: DiaDeHorario,
    bloques: List<BloqueEnPantalla>,
    paletas: List<Pair<Color, Color>>,
    clavesEnChoque: Set<String>,
    clavesManuales: Set<String>,
    alIrAlEdificio: ((String) -> Unit)?,
) {
    Column(
        modifier = Modifier.width(184.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            etiquetaDeDia(dia),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        bloques
            .sortedWith(compareBy({ it.bloque.inicio }, { it.bloque.fin }, { it.bloque.codigo }))
            .forEach { item ->
                val paleta =
                    paletas[
                        item.bloque.codigo
                            .hashCode()
                            .mod(paletas.size),
                    ]
                val contorno =
                    if (claveDe(item.bloque) in clavesEnChoque) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(10.dp))
                    } else {
                        Modifier
                    }
                val esPractica = item.bloque.tipo == TipoDeBloqueHorario.PRACTICA && esDiaCompleto(item.bloque)
                val manual = claveDe(item.bloque) in clavesManuales
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CapsulaHorario(
                        titulo = tituloDe(item, esPractica, manual),
                        hora = "${item.bloque.inicio}–${item.bloque.fin}",
                        espacio = espacioDe(item.bloque),
                        color = paleta.first,
                        colorTexto = paleta.second,
                        modifier = contorno.fillMaxWidth(),
                    )
                    AccionDelEdificio(item.bloque, alIrAlEdificio)
                }
            }
    }
}

@Composable
private fun SeccionDeCasos(
    titulo: String,
    detalle: String,
    asignaturas: List<AsignaturaEnHorario>,
    alAgregarManual: ((AsignaturaEnHorario) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            titulo,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        asignaturas.forEach { enHorario ->
            TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${enHorario.asignatura.nombre} · ${enHorario.asignatura.codigo}-${enHorario.asignatura.grupo}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(detalle, style = MaterialTheme.typography.bodySmall)
                    if (alAgregarManual != null) {
                        BotonCampus(
                            texto = "Agregar bloque manual",
                            onClick = { alAgregarManual(enHorario) },
                            tipo = TipoBoton.TEXTO,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeccionDeManuales(
    manuales: List<BloqueHorario>,
    alQuitarManual: ((BloqueHorario) -> Unit)?,
    alIrAlEdificio: ((String) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            "Horario manual de respaldo",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        manuales.forEach { bloque ->
            TarjetaCampus(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${bloque.asignatura} · ${bloque.codigo}-${bloque.grupo}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        "${etiquetaDeDia(bloque.dia)} ${bloque.inicio}–${bloque.fin} · ${espacioDe(bloque)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("Bloque manual", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AccionDelEdificio(bloque, alIrAlEdificio)
                        if (alQuitarManual != null) {
                            BotonCampus(
                                texto = "Quitar",
                                onClick = { alQuitarManual(bloque) },
                                tipo = TipoBoton.TEXTO,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccionDelEdificio(
    bloque: BloqueHorario,
    alIrAlEdificio: ((String) -> Unit)?,
) {
    val edificio = bloque.edificio
    if (edificio != null && alIrAlEdificio != null) {
        BotonCampus(
            texto = "Ir al edificio",
            onClick = { alIrAlEdificio(edificio) },
            tipo = TipoBoton.TEXTO,
            descripcionAccesible = "Ir al edificio $edificio",
        )
    }
}

@Composable
private fun DialogoBloqueManual(
    periodo: PeriodoAcademico,
    asignatura: AsignaturaEnHorario,
    error: String?,
    alGuardar: (BloqueHorario) -> Unit,
    alCerrar: () -> Unit,
) {
    val estado =
        rememberSaveable(saver = saverDelBloqueManual) {
            EstadoDelBloqueManual()
        }
    val inicioNumero = estado.inicio.toIntOrNull()
    val finNumero = estado.fin.toIntOrNull()
    val horasValidas =
        inicioNumero != null &&
            finNumero != null &&
            inicioNumero in 0..23 &&
            finNumero in 1..24 &&
            inicioNumero < finNumero

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Bloque manual") },
        text = {
            CamposDelBloqueManual(
                asignatura = asignatura,
                estado = estado,
                horasValidas = horasValidas,
                error = error,
            )
        },
        confirmButton = {
            BotonCampus(
                texto = "Guardar",
                habilitado = horasValidas,
                onClick = {
                    alGuardar(
                        bloqueManual(
                            periodo = periodo,
                            asignatura = asignatura,
                            estado = estado,
                            desde = requireNotNull(inicioNumero),
                            hasta = requireNotNull(finNumero),
                        ),
                    )
                },
            )
        },
        dismissButton = { BotonCampus(texto = "Cancelar", onClick = alCerrar, tipo = TipoBoton.TEXTO) },
    )
}

@Composable
private fun CamposDelBloqueManual(
    asignatura: AsignaturaEnHorario,
    estado: EstadoDelBloqueManual,
    horasValidas: Boolean,
    error: String?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${asignatura.asignatura.nombre} · ${asignatura.asignatura.codigo}-${asignatura.asignatura.grupo}")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DiaDeHorario.entries.forEach { opcion ->
                FilterChip(
                    selected = opcion == estado.dia,
                    onClick = { estado.dia = opcion },
                    label = { Text(etiquetaDeDia(opcion)) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = estado.inicio,
                onValueChange = { estado.inicio = it.filter(Char::isDigit).take(2) },
                label = { Text("Inicio") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = estado.fin,
                onValueChange = { estado.fin = it.filter(Char::isDigit).take(2) },
                label = { Text("Fin") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = estado.edificio,
            onValueChange = { estado.edificio = it.take(8) },
            label = { Text("Edificio (opcional)") },
            singleLine = true,
        )
        OutlinedTextField(
            value = estado.aula,
            onValueChange = { estado.aula = it.take(40) },
            label = { Text("Aula (opcional)") },
            singleLine = true,
        )
        if (!horasValidas) {
            Text("La hora de inicio debe ser menor que la de fin.", color = MaterialTheme.colorScheme.error)
        }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun bloqueManual(
    periodo: PeriodoAcademico,
    asignatura: AsignaturaEnHorario,
    estado: EstadoDelBloqueManual,
    desde: Int,
    hasta: Int,
): BloqueHorario =
    BloqueHorario(
        periodo = periodo,
        codigo = asignatura.asignatura.codigo,
        grupo = asignatura.asignatura.grupo,
        asignatura = asignatura.asignatura.nombre,
        dia = estado.dia,
        inicio = desde,
        fin = hasta,
        edificio =
            estado.edificio
                .trim()
                .uppercase()
                .takeIf(String::isNotEmpty),
        aula = estado.aula.trim().takeIf(String::isNotEmpty),
        tipo = if (hasta - desde >= 8) TipoDeBloqueHorario.PRACTICA else TipoDeBloqueHorario.AULA,
    )

private class EstadoDelBloqueManual(
    dia: DiaDeHorario = DiaDeHorario.LUNES,
    inicio: String = "7",
    fin: String = "9",
    edificio: String = "",
    aula: String = "",
) {
    var dia by mutableStateOf(dia)
    var inicio by mutableStateOf(inicio)
    var fin by mutableStateOf(fin)
    var edificio by mutableStateOf(edificio)
    var aula by mutableStateOf(aula)
}

private val saverDelBloqueManual: Saver<EstadoDelBloqueManual, Any> =
    listSaver(
        save = { estado -> listOf(estado.dia.name, estado.inicio, estado.fin, estado.edificio, estado.aula) },
        restore = { valores ->
            EstadoDelBloqueManual(
                dia = DiaDeHorario.valueOf(valores[0]),
                inicio = valores[1],
                fin = valores[2],
                edificio = valores[3],
                aula = valores[4],
            )
        },
    )

private data class BloqueEnPantalla(
    val bloque: BloqueHorario,
    val nombre: String,
)

private fun bloquesParaPantalla(horario: HorarioEmparejado): List<BloqueEnPantalla> =
    horario.conHorario
        .flatMap { enHorario ->
            enHorario.bloques
                .filter { it.dia != null && it.inicio != null && it.fin != null }
                .map { bloque ->
                    BloqueEnPantalla(
                        bloque = bloque,
                        nombre = enHorario.asignatura.nombre.ifBlank { bloque.asignatura },
                    )
                }
        }.distinctBy { claveDe(it.bloque) }

private fun clavesEnChoque(horario: HorarioEmparejado): Set<String> =
    horario.choques
        .flatMap { listOf(it.primero, it.segundo) }
        .map(::claveDe)
        .toSet()

private fun claveDe(bloque: BloqueHorario): String = "${bloque.codigo}|${bloque.grupo}|${bloque.dia}|${bloque.inicio}"

private fun tituloDe(
    item: BloqueEnPantalla,
    esPractica: Boolean,
    manual: Boolean,
): String =
    buildString {
        if (esPractica) append("Práctica de día completo · ")
        append(item.nombre)
        if (manual) append(" · Manual")
    }

private fun esDiaCompleto(bloque: BloqueHorario): Boolean {
    val inicio = bloque.inicio ?: return false
    val fin = bloque.fin ?: return false
    return fin - inicio >= 8
}

private fun espacioDe(bloque: BloqueHorario): String {
    val espacio = listOfNotNull(bloque.edificio, bloque.aula).joinToString("-")
    return espacio.ifBlank { "Sin espacio (por asignar)" }
}

private fun etiquetaDeDia(dia: DiaDeHorario?): String =
    when (dia) {
        DiaDeHorario.LUNES -> "LUN"
        DiaDeHorario.MARTES -> "MAR"
        DiaDeHorario.MIERCOLES -> "MIÉ"
        DiaDeHorario.JUEVES -> "JUE"
        DiaDeHorario.VIERNES -> "VIE"
        DiaDeHorario.SABADO -> "SÁB"
        null -> "Sin día"
    }

@Composable
private fun paletasDeHorario(): List<Pair<Color, Color>> =
    listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
        MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant,
    )
