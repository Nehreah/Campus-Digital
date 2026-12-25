package com.campusdigital.feature.asuntos

import android.os.SystemClock
import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.campusdigital.core.designsystem.componentes.BotonCampus
import com.campusdigital.core.designsystem.componentes.TarjetaCampus
import com.campusdigital.core.designsystem.componentes.TipoBoton
import kotlinx.coroutines.delay

private val saverModeracion: Saver<EstadoModeracion, Any> = listSaver(
    save = { e ->
        val ahora = SystemClock.elapsedRealtime()
        listOf(e.perfilMinutos, e.restante(ahora), e.venceEnMs ?: -1L, e.turno,
            e.cola.joinToString(","), e.proximoId, ahora)
    },
    restore = { v ->
        val ahora = SystemClock.elapsedRealtime()
        val vence = (v[2] as Long).takeIf { it >= 0L && ahora >= (v[6] as Long) }
        EstadoModeracion(
            perfilMinutos = v[0] as Int,
            pausaMs = v[1] as Long,
            venceEnMs = vence,
            turno = v[3] as Int,
            cola = (v[4] as String).split(',').filter { it.isNotEmpty() }.map { it.toInt() },
            proximoId = v[5] as Int,
        ).actualizar(ahora)
    },
)

/** Reloj local y aviso de fondo suministrado por la aplicación. */
@Composable
internal fun TemporizadorModeracion(avisos: AvisosModeracion? = null) {
    var estado by rememberSaveable(stateSaver = saverModeracion) { mutableStateOf(EstadoModeracion()) }
    var ahora by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val vista = LocalView.current
    val contexto = LocalContext.current
    val actividad = remember(contexto) {
        var c = contexto
        while (c is ContextWrapper && c !is Activity && c.baseContext !== c) c = c.baseContext
        c as? Activity
    }
    var mensaje by remember { mutableStateOf(avisos?.estado().orEmpty()) }
    var mantenerPantalla by rememberSaveable { mutableStateOf(true) }
    DisposableEffect(avisos, actividad) {
        onDispose { if (actividad?.isChangingConfigurations != true) avisos?.cancelar() }
    }
    LaunchedEffect(Unit) {
        val fin = estado.venceEnMs
        if (fin != null && avisos != null && !avisos.vigente(fin)) estado = estado.pausar(SystemClock.elapsedRealtime())
    }
    val vence = estado.venceEnMs
    LaunchedEffect(vence) {
        ahora = SystemClock.elapsedRealtime()
        if (vence != null) {
            while (ahora < vence) {
                delay(minOf(200L, vence - ahora))
                ahora = SystemClock.elapsedRealtime()
            }
            avisos?.vencer(vence)
            estado = estado.actualizar(ahora)
        }
    }
    fun aplicar(accion: (EstadoModeracion, Long) -> EstadoModeracion) {
        val instante = SystemClock.elapsedRealtime()
        val anterior = estado.venceEnMs
        if (anterior != null && instante >= anterior) avisos?.vencer(anterior)
        val nuevo = accion(estado, instante)
        if (anterior != nuevo.venceEnMs) {
            mensaje = if (nuevo.venceEnMs != null) avisos?.programar(nuevo.venceEnMs).orEmpty()
            else { avisos?.cancelar(); avisos?.estado().orEmpty() }
        }
        estado = nuevo
        ahora = instante
    }
    val restante = estado.restante(ahora)
    val corriendo = estado.corriendo(ahora)
    DisposableEffect(vista, corriendo, mantenerPantalla) {
        val anterior = vista.keepScreenOn
        if (corriendo && mantenerPantalla) vista.keepScreenOn = true
        onDispose { vista.keepScreenOn = anterior }
    }
    TarjetaCampus(modifier = Modifier.fillMaxWidth().testTag("moderacion_temporizador")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Temporizador de moderación", style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() })
            Text("Perfiles orientativos. Elegir uno reinicia el reloj del turno, sin cambiar la cola.")
            val coloresChip = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            for (fila in EstadoModeracion.PERFILES.chunked(2)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (minutos in fila) {
                        FilterChip(
                            selected = estado.perfilMinutos == minutos,
                            onClick = { aplicar { e, t -> e.elegirPerfil(minutos, t) } },
                            enabled = !corriendo,
                            label = { Text("$minutos min") },
                            colors = coloresChip,
                            modifier = Modifier.weight(1f).testTag("moderacion_perfil_$minutos"),
                        )
                    }
                }
            }
            Text("Turno ${estado.turno}", style = MaterialTheme.typography.titleMedium)
            Text(formatoModeracion(restante),
                style = MaterialTheme.typography.displayLarge,
                color = if (restante == 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally).testTag("moderacion_reloj"))
            Text(when { restante == 0L -> "Tiempo agotado"; corriendo -> "En curso"; else -> "En pausa / listo" },
                modifier = Modifier.align(Alignment.CenterHorizontally))
            BotonCampus(
                texto = if (corriendo) "Pausar" else "Iniciar / continuar",
                onClick = { aplicar { e, t -> if (e.corriendo(t)) e.pausar(t) else e.iniciar(t) } },
                habilitado = restante > 0L,
                modifier = Modifier.fillMaxWidth().testTag("moderacion_iniciar_pausar"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonCampus(
                    texto = "+30 s",
                    tipo = TipoBoton.SECUNDARIO,
                    onClick = { aplicar { e, t -> e.extender(t) } },
                    habilitado = restante < EstadoModeracion.MAX_MS,
                    modifier = Modifier.weight(1f).testTag("moderacion_extender"),
                )
                BotonCampus(
                    texto = "Reiniciar",
                    tipo = TipoBoton.SECUNDARIO,
                    onClick = { aplicar { e, _ -> e.reiniciar() } },
                    modifier = Modifier.weight(1f).testTag("moderacion_reiniciar"),
                )
            }
            if (avisos != null) {
                Text("Aviso de finalización", style = MaterialTheme.typography.titleMedium)
                Text(mensaje, style = MaterialTheme.typography.bodySmall)
                BotonCampus(
                    texto = "Permitir / configurar notificaciones",
                    tipo = TipoBoton.TEXTO,
                    onClick = { avisos.solicitarNotificaciones(); mensaje = avisos.estado() },
                )
                BotonCampus(
                    texto = "Configurar alarmas exactas",
                    tipo = TipoBoton.TEXTO,
                    onClick = { avisos.configurarExactitud(); mensaje = avisos.estado() },
                )
                BotonCampus(
                    texto = "Actualizar aviso después de configurar",
                    tipo = TipoBoton.TEXTO,
                    onClick = {
                        val fin = estado.venceEnMs
                        mensaje = if (fin != null && fin > SystemClock.elapsedRealtime()) avisos.programar(fin) else avisos.estado()
                    },
                )
                FilterChip(
                    selected = mantenerPantalla,
                    onClick = { mantenerPantalla = !mantenerPantalla },
                    label = { Text("Mantener pantalla encendida") },
                    colors = coloresChip,
                )
                Text("El aviso respeta el silencio, No molestar y los ajustes del sistema. Puede retrasarse sin permiso exacto.", style = MaterialTheme.typography.bodySmall)
            }
            Text("Cola de oradores (${estado.cola.size})", style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() })
            Text("Turnos numerados, sin nombres ni datos personales.")
            BotonCampus(
                texto = "Agregar turno",
                tipo = TipoBoton.SECUNDARIO,
                onClick = { aplicar { e, _ -> e.agregar() } },
                habilitado = estado.cola.size < EstadoModeracion.MAX_COLA,
                modifier = Modifier.fillMaxWidth().testTag("moderacion_agregar"),
            )
            if (estado.cola.isEmpty()) Text("No hay turnos pendientes.")
            for (id in estado.cola) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Turno $id", modifier = Modifier.weight(1f))
                    BotonCampus(
                        texto = "Quitar $id",
                        tipo = TipoBoton.TEXTO,
                        onClick = { aplicar { e, _ -> e.quitar(id) } },
                        modifier = Modifier.testTag("moderacion_quitar_$id"),
                    )
                }
            }
            BotonCampus(
                texto = "Pasar al siguiente turno",
                onClick = { aplicar { e, t -> if (e.corriendo(t)) e else e.siguiente() } },
                habilitado = estado.cola.isNotEmpty() && !corriendo,
                modifier = Modifier.fillMaxWidth().testTag("moderacion_siguiente"),
            )
            Text("El tiempo no avanza la cola automáticamente. Pausa antes de pasar al siguiente turno. " +
                "Al salir de La Asamblea se descarta la sesión. El aviso no se conserva tras reiniciar el dispositivo.",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
