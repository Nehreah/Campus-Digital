package com.campusdigital.notificaciones

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.campusdigital.AplicacionCampusDigital
import com.campusdigital.MainActivity
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.common.resultado.map
import com.campusdigital.core.domain.academico.carrera.SemestreActual
import com.campusdigital.di.ComponenteApp
import com.campusdigital.platform.notifications.AlarmasDeTareas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Reconstruye las alarmas al arrancar y verifica cada aviso antes de publicarlo. */
class ReceptorDeRecordatorios : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val accion = intent.action
        if (accion !in acciones) return
        val resultado = goAsync()
        val aplicacion = context.applicationContext as AplicacionCampusDigital
        CoroutineScope(Dispatchers.IO).launch {
            try {
                procesar(aplicacion, intent)
            } finally {
                resultado.finish()
            }
        }
    }

    private suspend fun procesar(
        aplicacion: AplicacionCampusDigital,
        intencion: Intent,
    ) {
        val componente = aplicacion.componente
        val resultado = componente.recordatoriosVigentes()
        if (resultado !is Resultado.Exito) return
        val alarmas = componente.alarmasDeTareas
        if (intencion.action != AlarmasDeTareas.ACCION_AVISO) {
            resultado.valor.forEach { alarmas.programar(it) }
            return
        }

        val tareaId = intencion.data?.lastPathSegment ?: return
        val recordatorio = resultado.valor.firstOrNull { it.tareaId == tareaId }
        if (recordatorio == null) {
            alarmas.cancelar(tareaId)
        } else {
            alarmas.entregar(
                recordatorio,
                intencion.getLongExtra(AlarmasDeTareas.EXTRA_AVISO, Long.MIN_VALUE),
                Intent(aplicacion, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }
    }

    private companion object {
        val acciones =
            setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, AlarmasDeTareas.ACCION_AVISO)
    }
}

/** Sustituye la alarma de la tarea guardada, o la cancela si dejó de admitir avisos. */
internal suspend fun ComponenteApp.reprogramarRecordatorio(tareaId: String): Boolean {
    val resultado = recordatoriosVigentes()
    if (resultado !is Resultado.Exito) return false
    val recordatorio = resultado.valor.firstOrNull { it.tareaId == tareaId }
    if (recordatorio == null) {
        alarmasDeTareas.cancelar(tareaId)
        return false
    }
    return alarmasDeTareas.programar(recordatorio)
}

internal suspend fun ComponenteApp.recordatoriosVigentes() =
    repositorioDeTareas.recordatoriosPendientes().map { pendientes ->
        val ahora = reloj.ahora()
        val semestre = SemestreActual.claveEn(ahora.anio, ahora.mes)
        pendientes.filter { it.periodoClave == semestre }
    }
