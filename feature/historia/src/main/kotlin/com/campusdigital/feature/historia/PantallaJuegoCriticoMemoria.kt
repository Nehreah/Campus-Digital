package com.campusdigital.feature.historia

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.campusdigital.core.data.memoria.*
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import com.campusdigital.core.designsystem.memoria.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria

@Composable
fun PantallaJuegoCriticoMemoria(
    modo: JuegoMemoriaII,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    repositorioCompartido: RepositorioMemoria? = null,
) {
    val contexto = LocalContext.current.applicationContext
    val repositorio =
        repositorioCompartido ?: remember(contexto) { RepositorioMemoria(AlmacenAndroidMemoria(contexto)) }
    val estado by repositorio.estado.collectAsState()
    var recarga by remember { mutableIntStateOf(0) }
    var semilla by remember { mutableLongStateOf(1L) }
    LaunchedEffect(repositorio, recarga) { repositorio.cargar() }
    TemaMemoria {
        when (val actual = estado) {
            is EstadoCatalogoMemoria.Disponible -> {
                val sesion =
                    remember(
                        actual.catalogo,
                        modo,
                        semilla,
                    ) { iniciarJuegoCriticoMemoria(actual.catalogo, modo, semilla) }
                key(
                    sesion,
                ) { ContenidoJuegoCriticoMemoria(sesion, alVolver, alAbrirDetalle, { semilla++ }, actual.aviso) }
            }
            else ->
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VolverMemoria(alVolver, "Volver a Retos")
                    EncabezadoMemoria(modo.titulo, "Retos de Memoria")
                    when (actual) {
                        EstadoCatalogoMemoria.Cargando ->
                            AvisoMemoria(
                                EstadoVisualMemoria.CARGANDO,
                                "Consultando el catálogo local.",
                            )
                        is EstadoCatalogoMemoria.Error ->
                            AvisoMemoria(EstadoVisualMemoria.ERROR, actual.mensaje, textoAccion = "Reintentar", onAccion = {
                                recarga++
                            })
                        else -> Unit
                    }
                }
        }
    }
}

@Composable
fun ContenidoJuegoCriticoMemoria(
    juego: SesionJuegoII,
    alVolver: () -> Unit,
    alAbrirDetalle: (IdMemoria) -> Unit,
    nuevaSesion: () -> Unit,
    aviso: String? = null,
) {
    val contexto = LocalContext.current
    var enlacePendiente by remember { mutableStateOf<EnlaceBiblioteca?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    val sesion = juego.sesion
    val modo = juego.modo
    val tarjetas = remember(sesion) { sesion.tarjetas }
    var indice by remember(sesion) { mutableIntStateOf(0) }
    var pistas by remember(sesion) { mutableIntStateOf(0) }
    var contextoReto by remember(sesion) { mutableStateOf<ContextoRetoII?>(null) }
    var elegida by remember(sesion) { mutableStateOf<IdMemoria?>(null) }
    var resultado by remember(sesion) { mutableStateOf<RetroalimentacionEducativa?>(null) }

    fun reiniciar(i: Int) {
        indice = i
        pistas = 0
        resultado = null
        contextoReto = null
        elegida = null
        enlacePendiente =
            null
        mensaje = null
    }
    val tarjeta = tarjetas.getOrNull(indice)
    val r = resultado
    LazyColumn(
        Modifier.fillMaxSize().testTag("memoria_juego_ii_lista"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            VolverMemoria(alVolver, "Volver a Retos")
            EncabezadoMemoria(modo.titulo, "Retos de Memoria")
            Text("${modo.descripcion} Puedes repetir sin penalización.")
            aviso?.let { Text(it) }
            if (tarjeta ==
                null
            ) {
                AvisoMemoria(
                    EstadoVisualMemoria.VACIO,
                    "Todavía no hay fichas revisadas y autorizadas para este juego.",
                )
            }
        }
        if (tarjeta != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Sprite contextual vivo: respeta ciclo de vida y ajustes de movimiento del sistema.
                    ZorritoPixel(
                        estado =
                            when {
                                r != null && modo == JuegoMemoriaII.ANATOMIA -> ZorritoPixelEstado.REFLEXION
                                r?.correcta == true -> ZorritoPixelEstado.HALLAZGO
                                r != null -> ZorritoPixelEstado.REFLEXION
                                pistas > 0 -> ZorritoPixelEstado.PISTA
                                else -> ZorritoPixelEstado.ESPERA
                            },
                        visible = rememberPantallaVisible(),
                        movimientoReducido = false,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Ficha ${indice + 1} de ${tarjetas.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        BarraProgresoSesion(actual = indice + if (r != null) 1 else 0, total = tarjetas.size)
                        Text(tarjeta.enunciado)
                    }
                }
            }
            item {
                val haptica = androidx.compose.ui.platform.LocalHapticFeedback.current
                repeat(pistas) { i ->
                    sesion.pista(tarjeta.id, i)?.let { pistaTexto ->
                        androidx.compose.material3.Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Pista ${i + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(pistaTexto, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                if (sesion.pista(tarjeta.id, pistas) != null && r == null) {
                    BotonCampus(
                        texto = "Ver otra pista",
                        onClick = {
                            haptica.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            pistas++
                        },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("juego_ii_pista"),
                    )
                }
            }
            items(tarjeta.opciones.size, key = { tarjeta.opciones[it].id.valor }) { i ->
                val haptica = androidx.compose.ui.platform.LocalHapticFeedback.current
                val o = tarjeta.opciones[i]
                val estadoOpcion = when {
                    r == null -> EstadoOpcionJuego.NEUTRO
                    modo == JuegoMemoriaII.ANATOMIA ->
                        if (elegida == o.id) EstadoOpcionJuego.SELECCIONADA_CORRECTA else EstadoOpcionJuego.DESHABILITADA
                    elegida == o.id && o.id in r.correctas -> EstadoOpcionJuego.SELECCIONADA_CORRECTA
                    elegida == o.id && o.id !in r.correctas -> EstadoOpcionJuego.SELECCIONADA_REVISAR
                    o.id in r.correctas -> EstadoOpcionJuego.CORRECTA_REVELADA
                    else -> EstadoOpcionJuego.DESHABILITADA
                }
                OpcionInteractivaMemoria(
                    texto = o.texto,
                    estado = estadoOpcion,
                    habilitado = r == null,
                    onClick = {
                        elegida = o.id
                        val res = sesion.responder(tarjeta.id, o.id)
                        resultado = res
                        contextoReto = juego.contextoTrasRespuesta(tarjeta.id, o.id)
                        haptica.performHapticFeedback(
                            if (res?.correcta == true || modo == JuegoMemoriaII.ANATOMIA) {
                                androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress
                            } else {
                                androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove
                            },
                        )
                    },
                    modifier = Modifier.testTag("juego_ii_opcion_${o.id.valor}"),
                )
            }
            if (r != null) {
                item {
                    TarjetaMemoria {
                        Text(
                            if (modo ==
                                JuegoMemoriaII.ANATOMIA
                            ) {
                                "Lecturas documentadas"
                            } else if (r.correcta) {
                                "Respuesta respaldada"
                            } else {
                                "Consulta la evidencia y vuelve a intentarlo"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (modo !=
                            JuegoMemoriaII.ANATOMIA
                        ) {
                            Text(
                                "Respuestas documentadas: ${tarjeta.opciones.filter {
                                    it.id in r.correctas
                                }.joinToString { it.texto }}",
                            )
                        } else {
                            Text(
                                "Lectura elegida: ${tarjeta.opciones.firstOrNull {
                                    it.id == elegida
                                }?.texto.orEmpty()}",
                            )
                        }
                        Text(r.explicacion)
                        Text("${r.cita.referenciaApa} · ${r.cita.localizador}")
                        AccionMemoria(
                            "Consultar acontecimiento",
                            { alAbrirDetalle(r.cita.acontecimientoId) },
                            Modifier.fillMaxWidth(),
                        )
                        contextoReto?.let { ctx ->
                            ctx.referencias.forEach { ref ->
                                Text(ref.fuente.referenciaApa, style = MaterialTheme.typography.titleSmall)
                                Text(ref.fuente.autores.joinToString())
                                Text(
                                    "${when (ref.papel) {
                                        com.campusdigital.core.model.memoria.PapelEvidencia.RESPALDA -> "Respalda"
                                        com.campusdigital.core.model.memoria.PapelEvidencia.CONTRADICE -> "Contradice"
                                        com.campusdigital.core.model.memoria.PapelEvidencia.CONTEXTUALIZA -> "Contextualiza"
                                    }} · ${ref.localizador}",
                                )
                                Text("Síntesis editorial: ${ref.sintesis}")
                                enlaceBiblioteca(ref.fuente)?.let { enlace ->
                                    BotonCampus(
                                        texto = "Abrir fuente original",
                                        onClick = { enlacePendiente = enlace },
                                        tipo = TipoBoton.TEXTO,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                            ctx.lecturas.forEach { lectura ->
                                Text(lectura.concepto.titulo, style = MaterialTheme.typography.titleSmall)
                                Text(lectura.concepto.definicion)
                                Text(
                                    lectura.fundamento
                                        ?: "No hay un vínculo revisado para esta escena; eso no invalida otras lecturas.",
                                )
                                Text(lectura.fuente.referenciaApa)
                                enlaceBiblioteca(lectura.fuente)?.let { enlace ->
                                    BotonCampus(
                                        texto = "Abrir fuente del concepto",
                                        onClick = { enlacePendiente = enlace },
                                        tipo = TipoBoton.TEXTO,
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                        mensaje?.let { Text(it) }
                    }
                    BotonCampus(
                        texto = "Repetir ficha",
                        onClick = { reiniciar(indice) },
                        tipo = TipoBoton.TEXTO,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("juego_ii_repetir"),
                    )
                    if (indice < tarjetas.lastIndex) {
                        BotonCampus(
                            texto = "Siguiente ficha",
                            onClick = { reiniciar(indice + 1) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        )
                    }
                }
            }
            item {
                BotonCampus(
                    texto = "Reiniciar sesión",
                    onClick = { reiniciar(0) },
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
                BotonCampus(
                    texto = "Otra sesión",
                    onClick = nuevaSesion,
                    tipo = TipoBoton.TEXTO,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                )
            }
        }
    }
    enlacePendiente?.let { enlace ->
        AlertDialog(
            onDismissRequest = { enlacePendiente = null },
            title = { Text("Abrir fuente externa") },
            text = { Text("Se abrirá ${enlace.dominio} mediante una aplicación externa. Puede requerir conexión.") },
            confirmButton = {
                BotonCampus(
                    texto = "Abrir",
                    onClick = {
                        enlacePendiente = null
                        try {
                            contexto.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(enlace.url),
                                ).addCategory(Intent.CATEGORY_BROWSABLE),
                            )
                        } catch (
                            _: ActivityNotFoundException,
                        ) {
                            mensaje = "No hay una aplicación disponible para abrir el enlace."
                        } catch (
                            _: SecurityException,
                        ) {
                            mensaje = "No se pudo abrir el enlace."
                        }
                    },
                    tipo = TipoBoton.TEXTO,
                )
            },
            dismissButton = {
                BotonCampus(
                    texto = "Cancelar",
                    onClick = { enlacePendiente = null },
                    tipo = TipoBoton.TEXTO,
                )
            },
        )
    }
}
