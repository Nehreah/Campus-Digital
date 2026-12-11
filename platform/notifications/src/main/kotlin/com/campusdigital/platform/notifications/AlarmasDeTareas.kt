package com.campusdigital.platform.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.campusdigital.core.model.academico.tareas.RecordatorioPendiente

/** Programa un solo aviso por tarea, sin permisos de alarmas exactas. */
class AlarmasDeTareas(
    private val contexto: Context,
    private val receptor: Class<out BroadcastReceiver>,
) {
    private val alarmas = requireNotNull(contexto.getSystemService(AlarmManager::class.java))
    private val notificaciones = requireNotNull(contexto.getSystemService(NotificationManager::class.java))

    /** Devuelve si había un aviso futuro para programar. */
    fun programar(recordatorio: RecordatorioPendiente): Boolean {
        val horas = calcularHoras(recordatorio)
        if (horas == null || horas.aviso <= System.currentTimeMillis()) {
            cancelar(recordatorio.tareaId)
            return false
        }
        val intencion = intencionDe(recordatorio.tareaId).putExtra(EXTRA_AVISO, horas.aviso)
        val pendiente = PendingIntent.getBroadcast(contexto, 0, intencion, FLAGS_ACTUALIZAR)
        alarmas.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, horas.aviso, pendiente)
        return true
    }

    /** Elimina tanto una alarma pendiente como un aviso que siga en la bandeja. */
    fun cancelar(tareaId: String) {
        PendingIntent
            .getBroadcast(
                contexto,
                0,
                intencionDe(tareaId),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
            )?.let(alarmas::cancel)
        notificaciones.cancel(tareaId, ID_NOTIFICACION)
    }

    /** Comprueba el aviso contra la fecha vigente y no publica si la entrega ya venció. */
    fun entregar(
        recordatorio: RecordatorioPendiente,
        avisoRecibido: Long,
        abrirApp: Intent,
    ) {
        val horas = calcularHoras(recordatorio)
        val ahora = System.currentTimeMillis()
        if (horas == null || avisoRecibido != horas.aviso || ahora < horas.aviso) {
            programar(recordatorio)
            return
        }
        if (ahora >= horas.entrega || !notificaciones.areNotificationsEnabled()) return
        if (Build.VERSION.SDK_INT >= 33 &&
            contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val canal = NotificationChannel(CANAL, "Recordatorios de tareas", NotificationManager.IMPORTANCE_DEFAULT)
        notificaciones.createNotificationChannel(canal)
        val abrir = PendingIntent.getActivity(contexto, 0, abrirApp, FLAGS_ACTUALIZAR)
        val notificacion =
            Notification
                .Builder(contexto, CANAL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Recordatorio de tarea")
                .setContentText("Tienes una entrega pendiente.")
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(abrir)
                .setAutoCancel(true)
                .build()
        notificaciones.notify(recordatorio.tareaId, ID_NOTIFICACION, notificacion)
    }

    private fun intencionDe(tareaId: String): Intent =
        Intent(contexto, receptor)
            .setAction(ACCION_AVISO)
            .setData(
                Uri
                    .Builder()
                    .scheme("campusdigital")
                    .authority("recordatorio")
                    .appendPath(tareaId)
                    .build(),
            )

    companion object {
        const val ACCION_AVISO = "com.campusdigital.RECORDATORIO_DE_TAREA"
        const val EXTRA_AVISO = "fecha_aviso"
        private const val CANAL = "recordatorios_de_tareas"
        private const val ID_NOTIFICACION = 1
        private const val FLAGS_ACTUALIZAR = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    }
}
