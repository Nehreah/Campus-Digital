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
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import java.util.UUID

/** Una única alarma local. No guarda la cola, nombres ni contenido de la reunión. */
class AlarmaModeracion(context: Context) {
    private val ctx = context.applicationContext
    private val alarmas = ctx.getSystemService(AlarmManager::class.java)
    private val avisos = ctx.getSystemService(NotificationManager::class.java)
    private val prefs = ctx.getSharedPreferences("moderacion_alarma", Context.MODE_PRIVATE)
    private fun arranque() = Settings.Global.getInt(ctx.contentResolver, Settings.Global.BOOT_COUNT, -1)
    fun exactaDisponible() = Build.VERSION.SDK_INT < 31 || alarmas.canScheduleExactAlarms()
    fun notificacionesDisponibles(): Boolean = avisos.areNotificationsEnabled() &&
        (Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
        avisos.getNotificationChannel(CANAL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun estado(): String = when {
        !notificacionesDisponibles() -> "Avisos desactivados en Android. El reloj visual sigue disponible."
        !exactaDisponible() -> "Sin permiso de alarmas exactas: el aviso de fondo puede retrasarse."
        else -> "Alarmas exactas disponibles. Sonido y vibración según los ajustes de Android."
    }

    private fun leer(): RegistroAlarmaModeracion? = prefs.getString("token", null)?.let {
        RegistroAlarmaModeracion(it, prefs.getLong("vence", -1), prefs.getInt("arranque", -1))
    }
    fun vigente(vence: Long): Boolean = leer()?.let { it.vence == vence && it.arranque == arranque() } == true
    private fun intencion(token: String) = Intent(ctx, ReceptorAlarmaModeracion::class.java)
        .setAction(ACCION).setData(Uri.parse("campusdigital://moderacion/$token"))
    private fun pendiente(token: String, flags: Int) = PendingIntent.getBroadcast(ctx, 0, intencion(token), flags or PendingIntent.FLAG_IMMUTABLE)
    private fun abrir(): PendingIntent? = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let {
        PendingIntent.getActivity(ctx, 144, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
    fun cancelar() {
        val anterior = leer()
        prefs.edit().clear().commit()
        anterior?.let { pendiente(it.token, PendingIntent.FLAG_NO_CREATE)?.let { p -> alarmas.cancel(p); p.cancel() } }
        avisos.cancel(ETIQUETA, ID)
    }
    fun programar(vence: Long): String {
        cancelar()
        crearCanal()
        val ahora = SystemClock.elapsedRealtime()
        val boot = arranque()
        if (vence <= ahora || vence - ahora > 3_600_000L || boot < 0) return "No se pudo programar el aviso; reloj visual disponible."
        val registro = RegistroAlarmaModeracion(UUID.randomUUID().toString(), vence, boot)
        if (!prefs.edit().putString("token", registro.token).putLong("vence", vence).putInt("arranque", boot).commit()) {
            return "No se pudo guardar el aviso; reloj visual disponible."
        }
        return instalar(registro)
    }
    private fun instalar(registro: RegistroAlarmaModeracion): String {
        val p = pendiente(registro.token, PendingIntent.FLAG_UPDATE_CURRENT) ?: return "No se pudo crear el aviso."
        val restante = (registro.vence - SystemClock.elapsedRealtime()).coerceAtLeast(0)
        if (exactaDisponible()) {
            try {
                val mostrar = abrir()
                if (mostrar != null) {
                    alarmas.setAlarmClock(AlarmManager.AlarmClockInfo(System.currentTimeMillis() + restante, mostrar), p)
                    return estado()
                }
            } catch (_: RuntimeException) { /* permiso revocado o servicio no disponible */ }
        }
        return try {
            alarmas.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, registro.vence, p)
            "Aviso aproximado: puede retrasarse. " + estado()
        } catch (_: RuntimeException) {
            cancelar()
            "No se pudo programar el aviso; reloj visual disponible."
        }
    }
    /** También llamado al vencer el reloj visible; consume el mismo token que el receptor. */
    fun vencer(vence: Long) {
        leer()?.takeIf { it.vence == vence }?.let { recibir(it.token) }
    }
    internal fun recibir(token: String?) {
        val r = leer()
        when (decidirAlarmaModeracion(r, token, SystemClock.elapsedRealtime(), arranque())) {
            DecisionAlarmaModeracion.IGNORAR -> Unit
            DecisionAlarmaModeracion.REPROGRAMAR -> instalar(requireNotNull(r))
            DecisionAlarmaModeracion.ENTREGAR -> {
                // Todas las entradas se ejecutan en el hilo principal. Consumir antes de publicar evita duplicados.
                if (!prefs.edit().clear().commit()) return
                pendiente(requireNotNull(r).token, PendingIntent.FLAG_NO_CREATE)?.let { alarmas.cancel(it); it.cancel() }
                crearCanal()
                if (!notificacionesDisponibles()) return
                val n = Notification.Builder(ctx, CANAL).setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Tiempo de intervención agotado")
                    .setContentText("El temporizador de moderación terminó.")
                    .setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PRIVATE)
                    .setAutoCancel(true)
                abrir()?.let { n.setContentIntent(it) }
                try { avisos.notify(ETIQUETA, ID, n.build()) } catch (_: SecurityException) { }
            }
        }
    }
    private fun crearCanal() {
        val canal = NotificationChannel(CANAL, "Temporizador de moderación", NotificationManager.IMPORTANCE_HIGH)
        canal.description = "Avisos al finalizar una intervención."
        canal.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
        canal.enableVibration(true)
        canal.vibrationPattern = longArrayOf(0, 250, 150, 250)
        avisos.createNotificationChannel(canal)
    }
    companion object {
        const val CANAL = "moderacion_v1"
        internal const val ACCION = "com.campusdigital.MODERACION_VENCE"
        private const val ETIQUETA = "moderacion"
        private const val ID = 144
    }
}

class ReceptorAlarmaModeracion : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == AlarmaModeracion.ACCION) AlarmaModeracion(context).recibir(intent.data?.lastPathSegment)
    }
}
